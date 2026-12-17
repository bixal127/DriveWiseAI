package com.drivewise.rag;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TextChunkerTest {

    /** n sentences of 10 words each: "s1w1 s1w2 ... s1w10." */
    private static String sentences(int n) {
        return IntStream.rangeClosed(1, n)
                .mapToObj(s -> IntStream.rangeClosed(1, 10).mapToObj(w -> "s" + s + "w" + w)
                        .collect(Collectors.joining(" ")) + ".")
                .collect(Collectors.joining(" "));
    }

    private static int words(String text) {
        return text.split(" ").length;
    }

    @Test
    void shortPageBecomesOneChunk() {
        List<TextChunk> chunks = new TextChunker(50, 10).chunk(List.of(new PageText(1, "Keep left.  Use   the horn rarely.")));
        assertThat(chunks).hasSize(1);
        assertThat(chunks.getFirst().text()).isEqualTo("Keep left. Use the horn rarely.");
        assertThat(chunks.getFirst().page()).isEqualTo(1);
    }

    @Test
    void chunksStayWithinSizeAndFollowSentences() {
        List<TextChunk> chunks = new TextChunker(30, 10).chunk(List.of(new PageText(1, sentences(10))));
        assertThat(chunks).hasSizeGreaterThan(3);
        for (TextChunk c : chunks) {
            assertThat(words(c.text())).isLessThanOrEqualTo(30);
            assertThat(c.text()).endsWith(".");          // ends on a sentence boundary
            assertThat(c.text()).matches("s\\d+w1 .*");  // starts at the beginning of a sentence
        }
    }

    @Test
    void consecutiveChunksOverlap() {
        List<TextChunk> chunks = new TextChunker(30, 10).chunk(List.of(new PageText(1, sentences(10))));
        for (int i = 1; i < chunks.size(); i++) {
            String previous = chunks.get(i - 1).text();
            String firstSentence = chunks.get(i).text().substring(0, chunks.get(i).text().indexOf('.') + 1);
            assertThat(previous).endsWith(firstSentence);
        }
    }

    @Test
    void everySentenceIsCovered() {
        String text = sentences(12);
        List<TextChunk> chunks = new TextChunker(30, 10).chunk(List.of(new PageText(1, text)));
        String all = chunks.stream().map(TextChunk::text).collect(Collectors.joining(" "));
        for (int s = 1; s <= 12; s++) {
            assertThat(all).contains("s" + s + "w10.");
        }
    }

    @Test
    void chunksNeverSpanPagesAndKeepPageNumbers() {
        List<TextChunk> chunks = new TextChunker(30, 5).chunk(List.of(
                new PageText(1, "Page one text."),
                new PageText(2, "   "),
                new PageText(3, "Page three text.")));
        assertThat(chunks).extracting(TextChunk::page).containsExactly(1, 3);
        assertThat(chunks).extracting(TextChunk::index).containsExactly(0, 1);
    }

    @Test
    void veryLongSentenceIsSplit() {
        String longSentence = IntStream.range(0, 95).mapToObj(i -> "w" + i).collect(Collectors.joining(" "));
        List<TextChunk> chunks = new TextChunker(40, 0).chunk(List.of(new PageText(1, longSentence)));
        assertThat(chunks).hasSize(3);
        assertThat(chunks).allSatisfy(c -> assertThat(words(c.text())).isLessThanOrEqualTo(40));
    }

    @Test
    void rejectsInvalidSettings() {
        assertThatThrownBy(() -> new TextChunker(5, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TextChunker(50, 50)).isInstanceOf(IllegalArgumentException.class);
    }
}
