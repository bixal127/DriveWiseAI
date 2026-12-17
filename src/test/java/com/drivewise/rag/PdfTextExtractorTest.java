package com.drivewise.rag;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PdfTextExtractorTest {

    @Test
    void removesRunningHeadersAndPageNumbers() {
        List<PageText> pages = List.of(
                new PageText(1, "ROAD BOOK\nSigns\nA red triangle warns of danger.\nPage 1"),
                new PageText(2, "ROAD BOOK\nSignals\nRed means stop.\nPage 2"),
                new PageText(3, "ROAD BOOK\nFirst aid\nCall 102 for an ambulance.\nPage 3"),
                new PageText(4, "ROAD BOOK\nHorn\nThe horn is banned in the valley.\nPage 4"));

        List<PageText> cleaned = PdfTextExtractor.removeRunningHeaders(pages);

        assertThat(cleaned).extracting(PageText::page).containsExactly(1, 2, 3, 4);
        assertThat(cleaned.get(2).text()).isEqualTo("First aid\nCall 102 for an ambulance.\n");
        assertThat(cleaned).allSatisfy(p -> assertThat(p.text()).doesNotContain("ROAD BOOK").doesNotContain("Page"));
    }

    @Test
    void keepsShortDocumentsUnchanged() {
        List<PageText> pages = List.of(new PageText(1, "Title\nText"), new PageText(2, "Title\nMore"));
        assertThat(PdfTextExtractor.removeRunningHeaders(pages)).isEqualTo(pages);
    }
}
