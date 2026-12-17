package com.drivewise.rag;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** The pure-Java tokenizer and the real all-MiniLM-L6-v2 model (runs offline, takes a couple of seconds). */
class LocalEmbedderTest {

    private static WordPieceTokenizer tokenizer;
    private static final LocalMiniLmEmbedder EMBEDDER = new LocalMiniLmEmbedder();

    @BeforeAll
    static void loadVocabulary() throws Exception {
        try (InputStream json = LocalEmbedderTest.class.getResourceAsStream("/all-minilm-l6-v2-q-tokenizer.json")) {
            tokenizer = WordPieceTokenizer.fromHuggingFaceJson(json, 256);
        }
    }

    @Test
    void tokenizesLikeBertUncased() {
        assertThat(tokenizer.tokenize("Don't OVERTAKE near a zebra-crossing!"))
                .containsExactly("don", "'", "t", "over", "##take", "near", "a", "zebra", "-", "crossing", "!");
        assertThat(tokenizer.tokenize("Café")).containsExactly("cafe");           // accents stripped
        // An unknown word is split into vocabulary pieces; continuation pieces start with ## and rebuild the word.
        List<String> pieces = tokenizer.tokenize("unaffable");
        assertThat(pieces).hasSizeGreaterThan(1);
        assertThat(pieces.getFirst()).doesNotStartWith("##");
        assertThat(pieces.subList(1, pieces.size())).allSatisfy(p -> assertThat(p).startsWith("##"));
        assertThat(String.join("", pieces).replace("##", "")).isEqualTo("unaffable");
    }

    @Test
    void encodeAddsSpecialTokensAndTruncates() {
        long[] ids = tokenizer.encode("Keep left");
        assertThat(ids[0]).isEqualTo(101);                 // [CLS]
        assertThat(ids[ids.length - 1]).isEqualTo(102);    // [SEP]
        assertThat(tokenizer.encode("word ".repeat(1000))).hasSize(256);
    }

    @Test
    void embeddingsAreUnitLengthAnd384Dimensional() {
        float[] v = EMBEDDER.embed("Always wear a helmet on a motorcycle.");
        assertThat(v).hasSize(384);
        assertThat(VectorMath.cosine(v, v)).isCloseTo(1.0, within(1e-4));
    }

    @Test
    void similarMeaningScoresHigherThanUnrelatedText() {
        List<float[]> v = EMBEDDER.embedAll(List.of(
                "What should a rider wear on their head?",
                "Motorcycle riders and passengers must wear a helmet.",
                "The pollution sticker must be renewed every year.",
                "Football is a popular sport in Nepal."));
        double related = VectorMath.cosine(v.get(0), v.get(1));
        assertThat(related).isGreaterThan(VectorMath.cosine(v.get(0), v.get(2)));
        assertThat(related).isGreaterThan(VectorMath.cosine(v.get(0), v.get(3)));
        assertThat(related).isGreaterThan(0.4);
    }

    @Test
    void batchAndSingleEmbeddingsMatch() {
        String text = "Stop at a red light.";
        float[] single = EMBEDDER.embed(text);
        float[] batched = EMBEDDER.embedAll(List.of("A much longer sentence that forces padding in the batch.", text)).get(1);
        assertThat(VectorMath.cosine(single, batched)).isCloseTo(1.0, within(1e-4));
    }
}
