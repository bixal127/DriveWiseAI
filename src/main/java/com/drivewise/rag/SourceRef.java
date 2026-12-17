package com.drivewise.rag;

import java.util.ArrayList;
import java.util.List;

/** Where part of an answer came from: document, page, similarity and a short snippet. */
public record SourceRef(int number, long documentId, String title, int page, Double score, String snippet) {

    /** Stored form: one source per line, "documentId|page|title". */
    public static String serialize(List<SourceRef> sources) {
        StringBuilder sb = new StringBuilder();
        for (SourceRef s : sources) {
            if (!sb.isEmpty()) {
                sb.append('\n');
            }
            sb.append(s.documentId()).append('|').append(s.page()).append('|')
                    .append(s.title().replace('\n', ' ').replace('|', '/'));
        }
        String result = sb.toString();
        return result.length() > 2000 ? result.substring(0, 2000) : result;
    }

    public static List<SourceRef> parse(String stored) {
        List<SourceRef> sources = new ArrayList<>();
        if (stored == null || stored.isBlank()) {
            return sources;
        }
        for (String line : stored.split("\n")) {
            String[] parts = line.split("\\|", 3);
            if (parts.length == 3) {
                try {
                    sources.add(new SourceRef(sources.size() + 1, Long.parseLong(parts[0]), parts[2],
                            Integer.parseInt(parts[1]), null, null));
                } catch (NumberFormatException ignored) {
                    // skip a damaged line
                }
            }
        }
        return sources;
    }
}
