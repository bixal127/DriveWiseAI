package com.drivewise.rag;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory index of chunk embeddings, grouped by document. The database is the source of truth; this copy makes
 * search fast (a few thousand dot products take well under a millisecond).
 */
public class VectorIndex {

    private final Map<Long, List<IndexedChunk>> byDocument = new ConcurrentHashMap<>();

    public void replaceAll(Collection<IndexedChunk> chunks) {
        Map<Long, List<IndexedChunk>> grouped = new ConcurrentHashMap<>();
        for (IndexedChunk c : chunks) {
            grouped.computeIfAbsent(c.documentId(), id -> new ArrayList<>()).add(c);
        }
        byDocument.clear();
        byDocument.putAll(grouped);
    }

    public void putDocument(long documentId, List<IndexedChunk> chunks) {
        byDocument.put(documentId, List.copyOf(chunks));
    }

    public void removeDocument(long documentId) {
        byDocument.remove(documentId);
    }

    public int size() {
        return byDocument.values().stream().mapToInt(List::size).sum();
    }

    /**
     * Steps 2-4 of the algorithm: score every chunk with cosine similarity, sort from highest to lowest and keep
     * the top k.
     */
    public List<ScoredChunk> topK(float[] query, int k) {
        PriorityQueue<ScoredChunk> best = new PriorityQueue<>(Comparator.comparingDouble(ScoredChunk::score));
        for (List<IndexedChunk> chunks : byDocument.values()) {
            for (IndexedChunk c : chunks) {
                best.add(new ScoredChunk(c, VectorMath.cosine(query, c.vector())));
                if (best.size() > k) {
                    best.poll(); // drop the lowest
                }
            }
        }
        List<ScoredChunk> result = new ArrayList<>(best);
        result.sort(Comparator.comparingDouble(ScoredChunk::score).reversed());
        return result;
    }
}
