package com.drivewise.rag;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Splits page text into chunks of about {@code maxWords} words. Chunks follow sentence boundaries where possible,
 * and each new chunk repeats roughly the last {@code overlapWords} words of the previous one so that an answer
 * sitting on a chunk boundary is not lost.
 */
public class TextChunker {

    private static final Pattern SENTENCE_END = Pattern.compile("(?<=[.!?])\\s+");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private final int maxWords;
    private final int overlapWords;

    public TextChunker(int maxWords, int overlapWords) {
        if (maxWords < 10 || overlapWords < 0 || overlapWords >= maxWords) {
            throw new IllegalArgumentException("Need maxWords >= 10 and 0 <= overlapWords < maxWords");
        }
        this.maxWords = maxWords;
        this.overlapWords = overlapWords;
    }

    public List<TextChunk> chunk(List<PageText> pages) {
        List<TextChunk> chunks = new ArrayList<>();
        for (PageText page : pages) {
            String clean = WHITESPACE.matcher(page.text() == null ? "" : page.text()).replaceAll(" ").trim();
            if (clean.isEmpty()) {
                continue;
            }
            for (String text : chunkPage(clean)) {
                chunks.add(new TextChunk(page.page(), chunks.size(), text));
            }
        }
        return chunks;
    }

    private List<String> chunkPage(String text) {
        // Sentences, with any sentence longer than maxWords cut into maxWords-sized pieces.
        List<String[]> sentences = new ArrayList<>();
        for (String sentence : SENTENCE_END.split(text)) {
            String[] words = sentence.trim().split(" ");
            for (int i = 0; i < words.length; i += maxWords) {
                sentences.add(Arrays.copyOfRange(words, i, Math.min(words.length, i + maxWords)));
            }
        }

        List<String> result = new ArrayList<>();
        List<String[]> current = new ArrayList<>();
        int currentWords = 0;
        int newWords = 0; // words added since the last chunk was emitted (excludes the overlap)
        for (String[] sentence : sentences) {
            if (currentWords + sentence.length > maxWords && newWords > 0) {
                result.add(join(current));
                // Start the next chunk with the trailing sentences that fit in the overlap budget.
                List<String[]> carry = new ArrayList<>();
                int carried = 0;
                for (int i = current.size() - 1; i >= 0; i--) {
                    int len = current.get(i).length;
                    if (carried + len > overlapWords || carried + len + sentence.length > maxWords) {
                        break;
                    }
                    carry.addFirst(current.get(i));
                    carried += len;
                }
                current = carry;
                currentWords = carried;
                newWords = 0;
            }
            current.add(sentence);
            currentWords += sentence.length;
            newWords += sentence.length;
        }
        if (newWords > 0) {
            result.add(join(current));
        }
        return result;
    }

    private static String join(List<String[]> sentences) {
        StringBuilder sb = new StringBuilder();
        for (String[] sentence : sentences) {
            for (String word : sentence) {
                if (!sb.isEmpty()) {
                    sb.append(' ');
                }
                sb.append(word);
            }
        }
        return sb.toString();
    }
}
