package com.drivewise.rag;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Semantic retrieval with cosine similarity (proposal section 4.3.3).
 * <ol>
 *   <li>Embed the question with the same model used for the chunks.</li>
 *   <li>Score every chunk with cosine similarity, sort, keep the top k.</li>
 *   <li>Reject chunks below the relevance threshold T. If none remain the answer is "not found".</li>
 * </ol>
 */
@Service
public class SemanticRetriever {

    private final TextEmbedder embedder;
    private final VectorIndex index;
    private final int topK;
    private final double threshold;

    public SemanticRetriever(TextEmbedder embedder, VectorIndex index,
                             @Value("${app.rag.top-k:3}") int topK,
                             @Value("${app.rag.threshold:0.25}") double threshold) {
        this.embedder = embedder;
        this.index = index;
        this.topK = topK;
        this.threshold = threshold;
    }

    public RetrievalResult retrieve(String question) {
        long start = System.nanoTime();
        float[] query = embedder.embed(question);
        List<ScoredChunk> top = index.topK(query, topK);
        List<ScoredChunk> kept = top.stream().filter(s -> s.score() >= threshold).toList();
        return new RetrievalResult(question, top, kept, (System.nanoTime() - start) / 1_000_000);
    }

    public int getTopK() { return topK; }
    public double getThreshold() { return threshold; }
}
