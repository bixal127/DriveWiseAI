package com.drivewise.rag;

/** A chunk with its cosine similarity to the question. */
public record ScoredChunk(IndexedChunk chunk, double score) {
}
