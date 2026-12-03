package com.fraud.detection.service;

import com.fraud.detection.dto.analysis.AnalysisSummaryDto;
import com.fraud.detection.dto.flask.FlaskShapFactor;
import com.fraud.detection.dto.geographic.GeographicMetadataDto;
import com.fraud.detection.dto.geographic.StateRowDto;
import com.fraud.detection.dto.provider.ProviderResultDto;
import com.fraud.detection.dto.report.ReportDto;
import com.fraud.detection.entity.AnalysisRun;
import com.fraud.detection.entity.ProviderRiskResult;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVPrinter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final AnalysisService analysisService;
    private final ProviderService providerService;
    private final GeographicService geographicService;

    public ReportService(AnalysisService analysisService,
                         ProviderService providerService,
                         GeographicService geographicService) {
        this.analysisService = analysisService;
        this.providerService = providerService;
        this.geographicService = geographicService;
    }

    @Transactional(readOnly = true)
    public ReportDto buildReport(String analysisId) {
        AnalysisRun run = analysisService.requireCompletedAnalysis(analysisId);
        List<ProviderRiskResult> results = providerService.allResultsForCompletedRun(analysisId);
        var geographic = geographicService.getGeographic(analysisId);

        List<ProviderResultDto> highRisk = results.stream()
                .filter(r -> "HIGH".equalsIgnoreCase(r.getRiskLevel()))
                .map(ProviderResultDto::from)
                .toList();

        GeographicMetadataDto meta = geographic.metadata();

        long totalClaims = meta != null && meta.totalClaims() != null ? meta.totalClaims() : 0L;
        long totalReimbursement = geographic.states().stream()
                .mapToLong(s -> s.totalReimbursement() == null ? 0L : s.totalReimbursement().longValue())
                .sum();
        double avgReimbursement = totalClaims > 0 ? (double) totalReimbursement / totalClaims : 0.0;

        ProviderResultDto topRisk = null;
        List<FlaskShapFactor> explanation = List.of();
        if (run.getTopRiskProviderId() != null) {
            topRisk = results.stream()
                    .filter(r -> r.getProviderId().equals(run.getTopRiskProviderId()))
                    .findFirst().map(ProviderResultDto::from).orElse(null);
            explanation = analysisService.getAnalysis(analysisId).topRiskExplanation();
        }

        return new ReportDto(
                AnalysisSummaryDto.from(run),
                AnalysisSummaryDto.predictionSummary(run),
                AnalysisSummaryDto.riskSummary(run),
                topRisk,
                explanation,
                highRisk,
                totalReimbursement,
                totalClaims,
                avgReimbursement,
                meta != null ? meta.statesFound() : 0,
                meta != null ? meta.countiesFound() : 0,
                geographic.states().stream().limit(12).toList(),
                Instant.now().toString()
        );
    }

    public byte[] generatePdf(String analysisId) {
        ReportDto report = buildReport(analysisId);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 36, 36, 36, 36);
            PdfWriter.getInstance(document, out);
            document.open();

            addTitle(document, "Provider Risk Investigation Report");
            addParagraph(document, "Analysis ID: " + report.analysis().analysisId());
            addParagraph(document, "Generated: " + report.generatedAt());
            addParagraph(document, "Mode: " + report.analysis().mode());
            addParagraph(document, "Status: " + report.analysis().status());
            addParagraph(document, "Initiated by: " + report.analysis().initiatedBy());
            addParagraph(document, " ");

            addHeading(document, "1. Risk Summary");
            addTable(document, new String[]{"Risk Level", "Providers"},
                    List.of(
                            row("HIGH", String.valueOf(report.riskSummary().getOrDefault("HIGH", 0))),
                            row("MEDIUM", String.valueOf(report.riskSummary().getOrDefault("MEDIUM", 0))),
                            row("LOW", String.valueOf(report.riskSummary().getOrDefault("LOW", 0))),
                            row("Fraud Predictions", String.valueOf(
                                    report.predictionSummary().getOrDefault("Fraud", 0))),
                            row("Not Fraud Predictions", String.valueOf(
                                    report.predictionSummary().getOrDefault("Not Fraud", 0)))
                    ));

            addHeading(document, "2. Top-Risk Provider");
            if (report.topRiskProvider() != null) {
                addTable(document, new String[]{"Field", "Value"},
                        List.of(
                                row("Provider ID", report.topRiskProvider().providerId()),
                                row("Fraud Probability", String.valueOf(
                                        report.topRiskProvider().fraudProbability())),
                                row("Risk Score", String.valueOf(report.topRiskProvider().riskScore())),
                                row("Prediction", report.topRiskProvider().prediction()),
                                row("Risk Level", report.topRiskProvider().riskLevel())
                        ));

                addHeading(document, "2a. Explainable AI - Top Contributing Factors");
                List<String[]> rows = report.topRiskExplanation().stream()
                        .map(f -> row(f.feature(), String.valueOf(f.featureValue()),
                                String.valueOf(f.shapValue()), f.impact()))
                        .toList();
                if (rows.isEmpty()) {
                    addParagraph(document, "No SHAP factors available.");
                } else {
                    addTable(document, new String[]{"Feature", "Feature Value", "SHAP Value", "Impact"},
                            rows);
                }
            } else {
                addParagraph(document, "No top-risk provider recorded.");
            }

            addHeading(document, "3. High-Risk Provider List");
            List<String[]> hrRows = report.highRiskProviders().stream()
                    .map(p -> row(p.providerId(), String.valueOf(p.riskScore()), p.riskLevel()))
                    .toList();
            if (hrRows.isEmpty()) {
                addParagraph(document, "No HIGH risk providers in this analysis.");
            } else {
                addTable(document, new String[]{"Provider ID", "Risk Score", "Risk Level"}, hrRows);
            }

            addHeading(document, "4. Claims & Reimbursement Summary");
            addTable(document, new String[]{"Metric", "Value"},
                    List.of(
                            row("Total Claims", String.valueOf(report.totalClaims())),
                            row("Total Reimbursement", String.format("%.2f",
                                    report.totalReimbursement().doubleValue())),
                            row("Average Reimbursement / Claim", String.format("%.2f",
                                    report.averageReimbursementPerClaim()))
                    ));

            addHeading(document, "5. Geographic Distribution of Claims");
            addParagraph(document,
                    "Geographic analysis is based on beneficiary location associated with provider "
                            + "claims. Provider location is not directly available in the dataset.");
            addTable(document, new String[]{"Metric", "Value"},
                    List.of(
                            row("States Found", String.valueOf(report.geographicStatesFound())),
                            row("State/County Combinations", String.valueOf(report.geographicCountiesFound()))
                    ));
            if (!report.geographicDistribution().isEmpty()) {
                List<String[]> geoRows = report.geographicDistribution().stream()
                        .map(s -> row(s.state(), String.valueOf(s.claimCount()),
                                s.totalReimbursement() == null ? "0" : String.format("%.2f",
                                        s.totalReimbursement())))
                        .toList();
                addTable(document, new String[]{"State", "Claim Count", "Reimbursement"}, geoRows);
            }

            document.close();
            return out.toByteArray();
        } catch (DocumentException | IOException ex) {
            throw new IllegalStateException("Failed to generate PDF report", ex);
        }
    }

    public byte[] generateCsv(String analysisId) {
        List<ProviderRiskResult> results = providerService.allResultsForCompletedRun(analysisId);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (CSVPrinter printer = new CSVPrinter(
                new OutputStreamWriter(out, StandardCharsets.UTF_8), CSVFormat.DEFAULT.builder()
                        .setHeader("Provider", "Fraud_Probability", "Risk_Score",
                                "Prediction", "Risk_Level")
                        .build())) {
            for (ProviderRiskResult r : results) {
                printer.printRecord(r.getProviderId(), r.getFraudProbability(), r.getRiskScore(),
                        r.getPrediction(), r.getRiskLevel());
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to generate CSV report", ex);
        }
        return out.toByteArray();
    }

    private void addTitle(Document document, String text) throws DocumentException {
        Font font = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
        Paragraph paragraph = new Paragraph(text, font);
        paragraph.setAlignment(Element.ALIGN_CENTER);
        document.add(paragraph);
    }

    private void addHeading(Document document, String text) throws DocumentException {
        Font font = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13);
        document.add(new Paragraph(text, font));
        document.add(new Paragraph(" "));
    }

    private void addParagraph(Document document, String text) throws DocumentException {
        document.add(new Paragraph(text));
    }

    private void addTable(Document document, String[] headers, List<String[]> rows)
            throws DocumentException {
        PdfPTable table = new PdfPTable(headers.length);
        table.setWidthPercentage(100);
        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header,
                    FontFactory.getFont(FontFactory.HELVETICA_BOLD)));
            cell.setPadding(4);
            table.addCell(cell);
        }
        for (String[] row : rows) {
            for (String value : row) {
                PdfPCell cell = new PdfPCell(new Phrase(value));
                cell.setPadding(4);
                table.addCell(cell);
            }
        }
        document.add(table);
        document.add(new Paragraph(" "));
    }

    private static String[] row(String... values) {
        return values;
    }
}
