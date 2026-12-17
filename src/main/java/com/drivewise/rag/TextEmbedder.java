package com.drivewise.rag;

import java.util.List;

/** Turns text into a unit-length embedding vector that represents its meaning. */
public interface TextEmbedder {

    float[] embed(String text);

    List<float[]> embedAll(List<String> texts);
}
