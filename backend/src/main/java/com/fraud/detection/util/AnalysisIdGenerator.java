package com.fraud.detection.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

public final class AnalysisIdGenerator {

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private AnalysisIdGenerator() {
    }

    public static String next() {
        int random = ThreadLocalRandom.current().nextInt(0, 10000);
        return "AN-" + LocalDateTime.now().format(FORMAT) + "-" + String.format("%04d", random);
    }
}
