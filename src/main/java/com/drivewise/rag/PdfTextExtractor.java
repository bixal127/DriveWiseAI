package com.drivewise.rag;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Reads a PDF page by page with Apache PDFBox so every piece of text keeps its page number. Running headers and
 * footers (lines repeated on most pages, such as the book title or "page 7") are removed so they do not dilute
 * every chunk's meaning.
 */
@Component
public class PdfTextExtractor {

    public List<PageText> extract(Path pdf) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf.toFile())) {
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            List<PageText> pages = new ArrayList<>();
            for (int page = 1; page <= document.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                pages.add(new PageText(page, stripper.getText(document)));
            }
            return removeRunningHeaders(pages);
        }
    }

    /**
     * Drops lines that appear on at least half of the pages (comparing them with digits ignored, so "page 3" and
     * "page 4" count as the same line). Needs at least 3 pages to tell a header from real content.
     */
    static List<PageText> removeRunningHeaders(List<PageText> pages) {
        if (pages.size() < 3) {
            return pages;
        }
        Map<String, Integer> pagesWithLine = new HashMap<>();
        for (PageText page : pages) {
            Set<String> seen = new HashSet<>();
            for (String line : lines(page)) {
                String key = key(line);
                if (!key.isEmpty() && seen.add(key)) {
                    pagesWithLine.merge(key, 1, Integer::sum);
                }
            }
        }
        int limit = (pages.size() + 1) / 2;
        List<PageText> cleaned = new ArrayList<>(pages.size());
        for (PageText page : pages) {
            StringBuilder sb = new StringBuilder();
            for (String line : lines(page)) {
                if (pagesWithLine.getOrDefault(key(line), 0) < limit) {
                    sb.append(line).append('\n');
                }
            }
            cleaned.add(new PageText(page.page(), sb.toString()));
        }
        return cleaned;
    }

    private static String[] lines(PageText page) {
        return page.text() == null ? new String[0] : page.text().split("\\R");
    }

    private static String key(String line) {
        return line.strip().toLowerCase(Locale.ROOT).replaceAll("\\d+", "#").replaceAll("\\s+", " ");
    }
}
