package com.drivewise.rag;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/** Vector math, the in-memory index and the threshold rule of the semantic retriever. */
class RetrievalTest {

    private static IndexedChunk chunk(long id, long doc, int page, float... vector) {
        return new IndexedChunk(id, doc, "Doc " + doc, page, "text " + id, VectorMath.normalize(vector));
    }

    /** Embedder that maps known questions to fixed vectors. */
    private static TextEmbedder fixed(float... vector) {
        return new TextEmbedder() {
            public float[] embed(String text) { return VectorMath.normalize(vector); }
            public List<float[]> embedAll(List<String> texts) { return texts.stream().map(this::embed).toList(); }
        };
    }

    @Test
    void cosineOfNormalizedVectors() {
        float[] a = VectorMath.normalize(new float[]{3, 4});
        assertThat(VectorMath.cosine(a, a)).isCloseTo(1.0, within(1e-6));
        assertThat(VectorMath.cosine(a, VectorMath.normalize(new float[]{-4, 3}))).isCloseTo(0.0, within(1e-6));
        assertThat(VectorMath.cosine(a, VectorMath.normalize(new float[]{-3, -4}))).isCloseTo(-1.0, within(1e-6));
    }

    @Test
    void bytesRoundTrip() {
        float[] v = {0.25f, -1.5f, 3.0e-7f, 42f};
        assertThat(VectorMath.fromBytes(VectorMath.toBytes(v))).containsExactly(v);
        assertThat(VectorMath.toBytes(v)).hasSize(16);
    }

    @Test
    void topKIsSortedAndLimited() {
        VectorIndex index = new VectorIndex();
        index.replaceAll(List.of(
                chunk(1, 1, 1, 1, 0, 0),
                chunk(2, 1, 2, 0.9f, 0.1f, 0),
                chunk(3, 2, 1, 0, 1, 0),
                chunk(4, 2, 2, 0.5f, 0.5f, 0)));

        List<ScoredChunk> top = index.topK(VectorMath.normalize(new float[]{1, 0, 0}), 3);

        assertThat(top).extracting(s -> s.chunk().chunkId()).containsExactly(1L, 2L, 4L);
        assertThat(top.get(0).score()).isGreaterThanOrEqualTo(top.get(1).score());
        assertThat(top.get(1).score()).isGreaterThanOrEqualTo(top.get(2).score());
    }

    @Test
    void documentsCanBeAddedAndRemoved() {
        VectorIndex index = new VectorIndex();
        index.putDocument(7, List.of(chunk(1, 7, 1, 1, 0), chunk(2, 7, 2, 0, 1)));
        index.putDocument(8, List.of(chunk(3, 8, 1, 1, 1)));
        assertThat(index.size()).isEqualTo(3);

        index.removeDocument(7);
        assertThat(index.size()).isEqualTo(1);
        assertThat(index.topK(new float[]{1, 0}, 3)).extracting(s -> s.chunk().documentId()).containsOnly(8L);
    }

    @Test
    void chunksBelowThresholdAreRejected() {
        VectorIndex index = new VectorIndex();
        index.replaceAll(List.of(chunk(1, 1, 1, 1, 0), chunk(2, 1, 2, 0.6f, 0.8f), chunk(3, 1, 3, 0, 1)));
        SemanticRetriever retriever = new SemanticRetriever(fixed(1, 0), index, 3, 0.5);

        RetrievalResult result = retriever.retrieve("question");

        assertThat(result.topK()).hasSize(3);
        assertThat(result.kept()).extracting(s -> s.chunk().chunkId()).containsExactly(1L, 2L); // 1.0 and 0.6
        assertThat(result.found()).isTrue();
        assertThat(result.topScore()).isCloseTo(1.0, within(1e-6));
    }

    @Test
    void nothingAboveThresholdMeansNotFound() {
        VectorIndex index = new VectorIndex();
        index.replaceAll(List.of(chunk(1, 1, 1, 0, 1)));
        RetrievalResult result = new SemanticRetriever(fixed(1, 0.1f), index, 3, 0.4).retrieve("unrelated");

        assertThat(result.found()).isFalse();
        assertThat(result.topK()).hasSize(1);
        assertThat(result.topScore()).isLessThan(0.4);
    }

    @Test
    void emptyIndexMeansNotFound() {
        RetrievalResult result = new SemanticRetriever(fixed(1, 0), new VectorIndex(), 3, 0.4).retrieve("anything");
        assertThat(result.found()).isFalse();
        assertThat(result.topScore()).isNull();
    }
}
