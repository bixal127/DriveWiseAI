package com.drivewise.dto;

import com.drivewise.domain.Topic;

/** Correct answers out of answered questions for one topic. */
public record TopicScore(Topic topic, long correct, long total) {

    public int percent() {
        return total == 0 ? 0 : (int) Math.round(100.0 * correct / total);
    }
}
