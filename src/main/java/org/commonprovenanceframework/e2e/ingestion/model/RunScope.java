package org.commonprovenanceframework.e2e.ingestion.model;

import java.util.HexFormat;
import java.util.random.RandomGenerator;

public record RunScope(String runId) {

    private static final int RUN_ID_BYTES = 4;

    public static RunScope create() {
        byte[] bytes = new byte[RUN_ID_BYTES];
        RandomGenerator.getDefault().nextBytes(bytes);
        return new RunScope(HexFormat.of().formatHex(bytes));
    }

    public String scoped(String declared) {
        return String.format("%s-%s", declared, runId);
    }
}
