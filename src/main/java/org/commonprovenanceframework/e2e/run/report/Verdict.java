package org.commonprovenanceframework.e2e.run.report;

import java.util.Collection;

public enum Verdict {
    PASSED,
    FAILED,
    SKIPPED;

    public static Verdict aggregate(Collection<Verdict> verdicts) {
        if (verdicts.contains(FAILED)) {
            return FAILED;
        }
        return verdicts.contains(PASSED) ? PASSED : SKIPPED;
    }
}
