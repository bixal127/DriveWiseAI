package com.drivewise.rag;

/** A chunk held in memory for searching. */
public record IndexedChunk(long chunkId, long documentId, String documentTitle, int page, String content, float[] vector) {
}
