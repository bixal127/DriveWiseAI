package com.drivewise.rag;

import java.util.List;

/**
 * @param topK the k most similar chunks, before the threshold is applied
 * @param kept the chunks whose similarity is at least the threshold (empty = "not found")
 */
public record RetrievalResult(String question, List<ScoredChunk> topK, List<ScoredChunk> kept, long millis) {

    public boolean found() {
        return !kept.isEmpty();
    }

    public Double topScore() {
        return topK.isEmpty() ? null : topK.getFirst().score();
    }
}
