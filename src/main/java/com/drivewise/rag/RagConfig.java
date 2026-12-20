package com.drivewise.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;

@Configuration
public class RagConfig {

    private static final Logger log = LoggerFactory.getLogger(RagConfig.class);

    @Bean
    public VectorIndex vectorIndex() {
        return new VectorIndex();
    }

    @Bean
    public TextChunker textChunker(@Value("${app.rag.chunk-words:110}") int words,
                                   @Value("${app.rag.overlap-words:25}") int overlap) {
        return new TextChunker(words, overlap);
    }

    /** Loads the search index from the database once the application (and the demo seeder) has started. */
    @Bean
    public IndexLoader indexLoader(DocumentService documents, TextEmbedder embedder) {
        return new IndexLoader(documents, embedder);
    }

    public static class IndexLoader {
        private final DocumentService documents;
        private final TextEmbedder embedder;

        IndexLoader(DocumentService documents, TextEmbedder embedder) {
            this.documents = documents;
            this.embedder = embedder;
        }

        @EventListener(ApplicationReadyEvent.class)
        public void load() {
            int copied = documents.storeMissingFiles();
            if (copied > 0) {
                log.info("Copied {} study PDF(s) from the upload folder into the database", copied);
            }
            int count = documents.reloadIndex();
            log.info("Search index ready: {} chunks", count);
            // Load the embedding model now so the first question is fast.
            Thread.ofVirtual().start(() -> embedder.embed("warm up"));
        }
    }
}
