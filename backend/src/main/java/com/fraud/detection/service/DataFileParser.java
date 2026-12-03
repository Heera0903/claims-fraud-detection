package com.fraud.detection.service;

import com.fraud.detection.exception.BadRequestException;
import com.fraud.detection.util.DatasetType;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.apache.poi.openxml4j.opc.PackageAccess;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.util.XMLHelper;
import org.apache.poi.xssf.eventusermodel.ReadOnlySharedStringsTable;
import org.apache.poi.xssf.eventusermodel.XSSFReader;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler;
import org.apache.poi.xssf.eventusermodel.XSSFSheetXMLHandler.SheetContentsHandler;
import org.apache.poi.xssf.model.StylesTable;
import org.apache.poi.xssf.usermodel.XSSFComment;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.xml.sax.InputSource;
import org.xml.sax.XMLReader;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Normalizes uploaded analysis files (CSV, Excel or ZIP) into CSV bytes so the
 * rest of the pipeline and the Flask ML service always receive plain CSV.
 *
 * Supported input formats:
 *  - Full analysis: four CSV/Excel files, one ZIP containing the four
 *    CSV/Excel files, or one Excel workbook with four named sheets.
 *  - Quick analysis: one CSV/Excel file, or one ZIP containing a single
 *    CSV/Excel feature file.
 *
 * Large XLSX files are read with POI's streaming SAX reader against a
 * temporary file to avoid buffering whole sheets in memory.
 */
@Component
public class DataFileParser {

    private static final String[] SUPPORTED_TABULAR = {".csv", ".xlsx", ".xls"};
    private static final String[] SUPPORTED_ZIP = {".zip"};

    public boolean isTabular(String filename) {
        return extensionOf(filename, SUPPORTED_TABULAR) != null;
    }

    /**
     * Resolves the four datasets for a full analysis into CSV bytes.
     */
    public Map<DatasetType, byte[]> resolveFullAnalysis(MultipartFile provider,
                                                        MultipartFile beneficiary,
                                                        MultipartFile inpatient,
                                                        MultipartFile outpatient,
                                                        MultipartFile zip,
                                                        MultipartFile workbook) {
        if (zip != null && !zip.isEmpty()) {
            return fromZip(zip);
        }
        if (workbook != null && !workbook.isEmpty()) {
            return fromWorkbook(workbook);
        }
        Map<DatasetType, byte[]> datasets = new EnumMap<>(DatasetType.class);
        datasets.put(DatasetType.PROVIDER, toCsvBytes(provider, "Provider"));
        datasets.put(DatasetType.BENEFICIARY, toCsvBytes(beneficiary, "Beneficiary"));
        datasets.put(DatasetType.INPATIENT, toCsvBytes(inpatient, "Inpatient"));
        datasets.put(DatasetType.OUTPATIENT, toCsvBytes(outpatient, "Outpatient"));
        return datasets;
    }

    /**
     * Resolves a quick-analysis upload (CSV, Excel or ZIP) into CSV bytes.
     */
    public byte[] resolveQuickFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Feature file is required.");
        }
        String name = file.getOriginalFilename();
        if (name != null && name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            return firstDataFileFromZip(file);
        }
        return toCsvBytes(file, "Feature");
    }

    private Map<DatasetType, byte[]> fromZip(MultipartFile zip) {
        Map<DatasetType, byte[]> datasets = new EnumMap<>(DatasetType.class);
        List<MatchedEntry> unmatched = new ArrayList<>();
        try (ZipInputStream zis = new ZipInputStream(zip.getInputStream())) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory() || !isTabular(entry.getName())) {
                    continue;
                }
                byte[] raw = zis.readAllBytes();
                Optional<DatasetType> type = DatasetType.fromName(entry.getName());
                if (type.isPresent()) {
                    datasets.put(type.get(), toCsvBytes(raw, entry.getName()));
                } else {
                    unmatched.add(new MatchedEntry(entry.getName(), raw));
                }
            }
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read ZIP file: " + ex.getMessage());
        }
        assignUnmatched(datasets, unmatched);
        requireAll(datasets, "ZIP must contain provider, beneficiary, inpatient and outpatient files (CSV or Excel).");
        return datasets;
    }

    /**
     * If a ZIP entry has no recognizable keyword but exactly one dataset type is
     * still missing, assign that entry to the missing type. This keeps archives
     * working when the provider file follows the CMS naming style (e.g. "Train").
     */
    private void assignUnmatched(Map<DatasetType, byte[]> datasets, List<MatchedEntry> unmatched) {
        if (unmatched.size() != 1) {
            return;
        }
        Set<DatasetType> missing = EnumSet.complementOf(EnumSet.copyOf(datasets.keySet()));
        if (missing.size() != 1) {
            return;
        }
        DatasetType fallback = missing.iterator().next();
        MatchedEntry entry = unmatched.get(0);
        datasets.put(fallback, toCsvBytes(entry.bytes(), entry.name()));
    }

    private record MatchedEntry(String name, byte[] bytes) {
    }

    private byte[] firstDataFileFromZip(MultipartFile zip) {
        try (ZipInputStream zis = new ZipInputStream(zip.getInputStream())) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory() || !isTabular(entry.getName())) {
                    continue;
                }
                byte[] raw = zis.readAllBytes();
                return toCsvBytes(raw, entry.getName());
            }
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read ZIP file: " + ex.getMessage());
        }
        throw new BadRequestException(
                "ZIP must contain one CSV or Excel feature file for quick analysis.");
    }

    private Map<DatasetType, byte[]> fromWorkbook(MultipartFile workbook) {
        String filename = workbook.getOriginalFilename();
        if (filename != null && filename.toLowerCase(Locale.ROOT).endsWith(".xls")) {
            return fromLegacyWorkbook(workbook);
        }
        Map<DatasetType, byte[]> datasets = new EnumMap<>(DatasetType.class);
        File temp = writeToTemp(workbook, "workbook");
        try (OPCPackage pkg = OPCPackage.open(temp, PackageAccess.READ)) {
            XSSFReader reader = new XSSFReader(pkg);
            ReadOnlySharedStringsTable shared = new ReadOnlySharedStringsTable(pkg);
            XSSFReader.SheetIterator sheets = (XSSFReader.SheetIterator) reader.getSheetsData();
            while (sheets.hasNext()) {
                try (InputStream sheet = sheets.next()) {
                    Optional<DatasetType> type = DatasetType.fromName(sheets.getSheetName());
                    if (type.isPresent()) {
                        datasets.put(type.get(), streamSheetToCsv(
                                sheet, reader.getStylesTable(), shared));
                    }
                }
            }
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadRequestException("Failed to read Excel workbook: " + ex.getMessage());
        } finally {
            temp.delete();
        }
        requireAll(datasets,
                "Excel workbook must contain sheets named Provider, Beneficiary, Inpatient and Outpatient.");
        return datasets;
    }

    private Map<DatasetType, byte[]> fromLegacyWorkbook(MultipartFile workbook) {
        Map<DatasetType, byte[]> datasets = new EnumMap<>(DatasetType.class);
        try (Workbook wb = WorkbookFactory.create(workbook.getInputStream())) {
            for (DatasetType type : DatasetType.values()) {
                Sheet sheet = findSheet(wb, type.keyword());
                if (sheet != null) {
                    datasets.put(type, sheetToCsvLegacy(sheet));
                }
            }
        } catch (Exception ex) {
            throw new BadRequestException("Failed to read Excel workbook: " + ex.getMessage());
        }
        requireAll(datasets,
                "Excel workbook must contain sheets named Provider, Beneficiary, Inpatient and Outpatient.");
        return datasets;
    }

    private byte[] toCsvBytes(MultipartFile file, String label) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException(label + " file is required.");
        }
        String filename = file.getOriginalFilename();
        try {
            return toCsvBytes(file.getBytes(), filename);
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read " + label + " file: " + ex.getMessage());
        }
    }

    private byte[] toCsvBytes(byte[] raw, String filename) {
        String extension = extensionOf(filename, SUPPORTED_TABULAR);
        if (extension == null) {
            extension = extensionOf(filename, SUPPORTED_ZIP);
            if (extension == null) {
                throw new BadRequestException(
                        "Unsupported file format: " + (filename == null ? "<unknown>" : filename)
                                + ". Supported formats: CSV, XLSX, XLS (and ZIP archives).");
            }
            return zipFirstTabular(raw, filename);
        }
        if (extension.equals(".csv")) {
            return raw;
        }
        if (extension.equals(".xls")) {
            return legacyFirstSheetToCsv(raw);
        }
        return xlsxFirstSheetToCsv(raw);
    }

    /**
     * Extracts the first CSV/Excel entry from a ZIP uploaded into a single
     * dataset slot. The entry itself is converted recursively.
     */
    private byte[] zipFirstTabular(byte[] raw, String zipName) {
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(raw))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory() || !isTabular(entry.getName())) {
                    continue;
                }
                byte[] inner = zis.readAllBytes();
                return toCsvBytes(inner, entry.getName());
            }
        } catch (IOException ex) {
            throw new BadRequestException("Failed to read ZIP file: " + ex.getMessage());
        }
        throw new BadRequestException(
                "ZIP does not contain a CSV or Excel file: " + (zipName == null ? "<unknown>" : zipName));
    }

    private byte[] xlsxFirstSheetToCsv(byte[] raw) {
        File temp = null;
        try {
            temp = File.createTempFile("sheet", ".xlsx");
            Files.write(temp.toPath(), raw);
            try (OPCPackage pkg = OPCPackage.open(temp, PackageAccess.READ)) {
                XSSFReader reader = new XSSFReader(pkg);
                ReadOnlySharedStringsTable shared = new ReadOnlySharedStringsTable(pkg);
                Iterator<InputStream> sheets = reader.getSheetsData();
                if (!sheets.hasNext()) {
                    throw new BadRequestException("Excel file contains no sheets.");
                }
                try (InputStream first = sheets.next()) {
                    return streamSheetToCsv(first, reader.getStylesTable(), shared);
                }
            }
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadRequestException("Failed to read Excel file: " + ex.getMessage());
        } finally {
            if (temp != null) {
                temp.delete();
            }
        }
    }

    private byte[] legacyFirstSheetToCsv(byte[] raw) {
        try (Workbook wb = WorkbookFactory.create(new java.io.ByteArrayInputStream(raw))) {
            return sheetToCsvLegacy(wb.getSheetAt(0));
        } catch (Exception ex) {
            throw new BadRequestException("Failed to read Excel file: " + ex.getMessage());
        }
    }

    /**
     * Streams one XLSX sheet through SAX and writes it as CSV.
     */
    private static byte[] streamSheetToCsv(InputStream sheetStream, StylesTable styles,
                                           ReadOnlySharedStringsTable strings) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT)) {
            XSSFSheetXMLHandler handler = new XSSFSheetXMLHandler(
                    styles,
                    strings,
                    new SheetContentsHandler() {
                        private final TreeMap<Integer, String> cells = new TreeMap<>();

                        @Override
                        public void startRow(int rowNum) {
                            cells.clear();
                        }

                        @Override
                        public void cell(String cellReference, String formattedValue,
                                         XSSFComment comment) {
                            cells.put(columnIndex(cellReference),
                                    formattedValue == null ? "" : formattedValue);
                        }

                        @Override
                        public void endRow(int rowNum) {
                            if (cells.isEmpty()) {
                                return;
                            }
                            int last = cells.lastKey();
                            try {
                                for (int i = 0; i <= last; i++) {
                                    printer.print(cells.getOrDefault(i, ""));
                                }
                                printer.println();
                            } catch (IOException ex) {
                                throw new UncheckedIOException(ex);
                            }
                        }

                        @Override
                        public void headerFooter(String text, boolean isHeader, String tagName) {
                        }
                    },
                    new DataFormatter(),
                    false);
            XMLReader parser = XMLHelper.newXMLReader();
            parser.setContentHandler(handler);
            parser.parse(new InputSource(sheetStream));
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadRequestException("Failed to convert Excel sheet to CSV: " + ex.getMessage());
        }
        return out.toByteArray();
    }

    private static int columnIndex(String cellReference) {
        int index = 0;
        for (int i = 0; i < cellReference.length(); i++) {
            char c = cellReference.charAt(i);
            if (Character.isLetter(c)) {
                index = index * 26 + (c - 'A' + 1);
            } else {
                break;
            }
        }
        return index - 1;
    }

    private static byte[] sheetToCsvLegacy(Sheet sheet) {
        DataFormatter formatter = new DataFormatter();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8);
             CSVPrinter printer = new CSVPrinter(writer, CSVFormat.DEFAULT)) {
            for (org.apache.poi.ss.usermodel.Row row : sheet) {
                int last = row.getLastCellNum();
                for (int i = 0; i < last; i++) {
                    org.apache.poi.ss.usermodel.Cell cell = row.getCell(i);
                    printer.print(cell == null ? "" : formatter.formatCellValue(cell));
                }
                printer.println();
            }
        } catch (IOException ex) {
            throw new BadRequestException("Failed to convert Excel data to CSV: " + ex.getMessage());
        }
        return out.toByteArray();
    }

    private static Sheet findSheet(Workbook wb, String keyword) {
        for (int i = 0; i < wb.getNumberOfSheets(); i++) {
            String name = wb.getSheetName(i).toLowerCase(Locale.ROOT);
            if (name.contains(keyword)) {
                return wb.getSheetAt(i);
            }
        }
        return null;
    }

    private static void requireAll(Map<DatasetType, byte[]> datasets, String message) {
        if (datasets.size() < DatasetType.values().length) {
            throw new BadRequestException(message);
        }
    }

    private static File writeToTemp(MultipartFile file, String prefix) {
        try {
            File temp = File.createTempFile(prefix, ".tmp");
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            return temp;
        } catch (IOException ex) {
            throw new BadRequestException("Failed to process uploaded file: " + ex.getMessage());
        }
    }

    private static String extensionOf(String filename, String[] allowed) {
        if (filename == null) {
            return null;
        }
        String lower = filename.toLowerCase(Locale.ROOT);
        int dot = lower.lastIndexOf('.');
        if (dot < 0) {
            return null;
        }
        String extension = lower.substring(dot);
        for (String candidate : allowed) {
            if (candidate.equals(extension)) {
                return extension;
            }
        }
        return null;
    }
}
