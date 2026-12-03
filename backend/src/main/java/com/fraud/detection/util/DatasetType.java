package com.fraud.detection.util;

import java.util.Optional;

/**
 * The four raw datasets accepted by Mode 1 (Full Analysis).
 * Classification is keyword-based so ZIP entries and Excel
 * sheet names are matched by their names.
 */
public enum DatasetType {

    PROVIDER("provider"),
    BENEFICIARY("beneficiary"),
    INPATIENT("inpatient"),
    OUTPATIENT("outpatient");

    private final String keyword;

    DatasetType(String keyword) {
        this.keyword = keyword;
    }

    public String keyword() {
        return keyword;
    }

    /**
     * Matches a filename or sheet name (case-insensitive) to a dataset.
     */
    public static Optional<DatasetType> fromName(String name) {
        String lower = (name == null ? "" : name).toLowerCase();
        for (DatasetType type : values()) {
            if (lower.contains(type.keyword)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
