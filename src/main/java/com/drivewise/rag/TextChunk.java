package com.drivewise.rag;

/** A piece of a document's text. A chunk never spans two pages, so its page number is always exact. */
public record TextChunk(int page, int index, String text) {
}
