package com.drivewise.rag;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * BERT "uncased" WordPiece tokenizer written in plain Java (no native library), compatible with the
 * Hugging Face {@code tokenizer.json} that ships with all-MiniLM-L6-v2.
 * <ol>
 *   <li>Normalise: drop control characters, lower-case, strip accents, put spaces around CJK characters.</li>
 *   <li>Pre-tokenise: split on whitespace and make every punctuation mark its own token.</li>
 *   <li>WordPiece: split each word into the longest pieces found in the vocabulary ("driving" stays whole,
 *       "overtaking" becomes "over", "##taking"); a word that cannot be split becomes [UNK].</li>
 *   <li>Wrap as [CLS] ... [SEP] and cut to the model's maximum length.</li>
 * </ol>
 */
public class WordPieceTokenizer {

    private static final int MAX_CHARS_PER_WORD = 100;

    private final Map<String, Integer> vocab;
    private final int unkId;
    private final int clsId;
    private final int sepId;
    private final int maxTokens;

    public WordPieceTokenizer(Map<String, Integer> vocab, int maxTokens) {
        this.vocab = Map.copyOf(vocab);
        this.unkId = require("[UNK]");
        this.clsId = require("[CLS]");
        this.sepId = require("[SEP]");
        this.maxTokens = maxTokens;
    }

    /** Reads the vocabulary from a Hugging Face {@code tokenizer.json} ({@code model.vocab}). */
    public static WordPieceTokenizer fromHuggingFaceJson(InputStream json, int maxTokens) throws IOException {
        JsonNode vocabNode = new ObjectMapper().readTree(json).path("model").path("vocab");
        Map<String, Integer> vocab = new HashMap<>();
        for (Map.Entry<String, JsonNode> e : vocabNode.properties()) {
            vocab.put(e.getKey(), e.getValue().asInt());
        }
        if (vocab.isEmpty()) {
            throw new IOException("tokenizer.json has no model.vocab");
        }
        return new WordPieceTokenizer(vocab, maxTokens);
    }

    private int require(String token) {
        Integer id = vocab.get(token);
        if (id == null) {
            throw new IllegalArgumentException("Vocabulary has no " + token + " token");
        }
        return id;
    }

    /** Token ids for one text, including [CLS] and [SEP], at most {@code maxTokens} long. */
    public long[] encode(String text) {
        List<Integer> ids = new ArrayList<>();
        ids.add(clsId);
        for (String word : preTokenize(normalize(text))) {
            if (ids.size() >= maxTokens - 1) {
                break;
            }
            for (int id : wordPiece(word)) {
                if (ids.size() >= maxTokens - 1) {
                    break;
                }
                ids.add(id);
            }
        }
        ids.add(sepId);
        long[] result = new long[ids.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = ids.get(i);
        }
        return result;
    }

    /** The word pieces of a text, without [CLS]/[SEP] (handy for tests and debugging). */
    public List<String> tokenize(String text) {
        Map<Integer, String> reverse = new HashMap<>();
        vocab.forEach((token, id) -> reverse.put(id, token));
        List<String> pieces = new ArrayList<>();
        for (String word : preTokenize(normalize(text))) {
            for (int id : wordPiece(word)) {
                pieces.add(reverse.get(id));
            }
        }
        return pieces;
    }

    static String normalize(String text) {
        if (text == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(text.length());
        text.codePoints().forEach(cp -> {
            if (cp == 0 || cp == 0xFFFD || isControl(cp)) {
                return;
            }
            if (isWhitespace(cp)) {
                sb.append(' ');
            } else if (isCjk(cp)) {
                sb.append(' ').appendCodePoint(cp).append(' ');
            } else {
                sb.appendCodePoint(cp);
            }
        });
        // lower-case, then strip accents (BERT uncased does both)
        String decomposed = Normalizer.normalize(sb.toString().toLowerCase(java.util.Locale.ROOT), Normalizer.Form.NFD);
        StringBuilder out = new StringBuilder(decomposed.length());
        decomposed.codePoints().forEach(cp -> {
            if (Character.getType(cp) != Character.NON_SPACING_MARK) {
                out.appendCodePoint(cp);
            }
        });
        return out.toString();
    }

    static List<String> preTokenize(String text) {
        List<String> words = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        text.codePoints().forEach(cp -> {
            if (cp == ' ') {
                flush(current, words);
            } else if (isPunctuation(cp)) {
                flush(current, words);
                words.add(new String(Character.toChars(cp)));
            } else {
                current.appendCodePoint(cp);
            }
        });
        flush(current, words);
        return words;
    }

    private static void flush(StringBuilder current, List<String> words) {
        if (!current.isEmpty()) {
            words.add(current.toString());
            current.setLength(0);
        }
    }

    private List<Integer> wordPiece(String word) {
        if (word.codePointCount(0, word.length()) > MAX_CHARS_PER_WORD) {
            return List.of(unkId);
        }
        List<Integer> pieces = new ArrayList<>();
        int start = 0;
        while (start < word.length()) {
            int end = word.length();
            Integer found = null;
            while (start < end) {
                String piece = (start > 0 ? "##" : "") + word.substring(start, end);
                found = vocab.get(piece);
                if (found != null) {
                    break;
                }
                end = word.offsetByCodePoints(end, -1);
            }
            if (found == null) {
                return List.of(unkId); // the whole word is unknown
            }
            pieces.add(found);
            start = end;
        }
        return pieces;
    }

    private static boolean isWhitespace(int cp) {
        return cp == ' ' || cp == '\t' || cp == '\n' || cp == '\r' || Character.getType(cp) == Character.SPACE_SEPARATOR;
    }

    private static boolean isControl(int cp) {
        if (cp == '\t' || cp == '\n' || cp == '\r') {
            return false;
        }
        int type = Character.getType(cp);
        return type == Character.CONTROL || type == Character.FORMAT
                || type == Character.PRIVATE_USE || type == Character.SURROGATE || type == Character.UNASSIGNED;
    }

    private static boolean isPunctuation(int cp) {
        if ((cp >= 33 && cp <= 47) || (cp >= 58 && cp <= 64) || (cp >= 91 && cp <= 96) || (cp >= 123 && cp <= 126)) {
            return true;
        }
        int type = Character.getType(cp);
        return type == Character.CONNECTOR_PUNCTUATION || type == Character.DASH_PUNCTUATION
                || type == Character.START_PUNCTUATION || type == Character.END_PUNCTUATION
                || type == Character.INITIAL_QUOTE_PUNCTUATION || type == Character.FINAL_QUOTE_PUNCTUATION
                || type == Character.OTHER_PUNCTUATION;
    }

    private static boolean isCjk(int cp) {
        return (cp >= 0x4E00 && cp <= 0x9FFF) || (cp >= 0x3400 && cp <= 0x4DBF) || (cp >= 0x20000 && cp <= 0x2A6DF)
                || (cp >= 0x2A700 && cp <= 0x2B73F) || (cp >= 0x2B740 && cp <= 0x2B81F) || (cp >= 0x2B820 && cp <= 0x2CEAF)
                || (cp >= 0xF900 && cp <= 0xFAFF) || (cp >= 0x2F800 && cp <= 0x2FA1F);
    }
}
