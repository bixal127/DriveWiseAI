package com.drivewise.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ReportServiceTest {

    @Test
    void plainValuesAreUnchanged() {
        assertThat(ReportService.escape("Aarav Sharma")).isEqualTo("Aarav Sharma");
        assertThat(ReportService.escape(null)).isEmpty();
    }

    @Test
    void commasAndQuotesAreQuoted() {
        assertThat(ReportService.escape("Signs, rules")).isEqualTo("\"Signs, rules\"");
        assertThat(ReportService.escape("The \"best\" test")).isEqualTo("\"The \"\"best\"\" test\"");
    }

    @Test
    void formulasAreNeutralised() {
        assertThat(ReportService.escape("=HYPERLINK(\"x\")")).startsWith("\"'=");
        assertThat(ReportService.escape("+1")).isEqualTo("'+1");
        assertThat(ReportService.escape("@SUM(A1)")).isEqualTo("'@SUM(A1)");
    }
}
