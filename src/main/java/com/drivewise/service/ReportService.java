package com.drivewise.service;

import com.drivewise.domain.TestAttempt;
import com.drivewise.util.Formats;
import org.springframework.stereotype.Service;

import java.util.List;

/** CSV exports. */
@Service
public class ReportService {

    public String resultsCsv(List<TestAttempt> attempts) {
        StringBuilder sb = new StringBuilder("Student,Username,Test,Submitted,Score,Total,Percentage,Result\n");
        for (TestAttempt a : attempts) {
            sb.append(escape(a.getStudent().getFullName())).append(',')
                    .append(escape(a.getStudent().getUsername())).append(',')
                    .append(escape(a.getTest().getTitle())).append(',')
                    .append(escape(Formats.dateTime(a.getSubmittedAt()))).append(',')
                    .append(a.getScore()).append(',')
                    .append(a.getTotal()).append(',')
                    .append(a.getPercentage()).append(',')
                    .append(Boolean.TRUE.equals(a.getPassed()) ? "Pass" : "Fail").append('\n');
        }
        return sb.toString();
    }

    /**
     * Quotes a CSV value. Values starting with = + - @ are prefixed with an apostrophe so spreadsheet programs
     * don't run them as formulas (CSV injection).
     */
    static String escape(String value) {
        if (value == null) {
            return "";
        }
        String v = value;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            v = "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }
}
