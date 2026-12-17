package com.drivewise.rag;

import com.drivewise.domain.EvalCase;
import com.drivewise.domain.StudyDocument;
import com.drivewise.exception.BusinessException;
import com.drivewise.exception.NotFoundException;
import com.drivewise.repository.EvalCaseRepository;
import com.drivewise.repository.StudyDocumentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Retrieval evaluation (proposal section 4.3.4). For each test question with a known supporting page it checks
 * whether that page is among the top-k retrieved chunks. Questions without an expected document are outside the
 * study material and should be refused ("not found").
 */
@Service
public class EvaluationService {

    private final EvalCaseRepository cases;
    private final StudyDocumentRepository documents;
    private final SemanticRetriever retriever;
    private final Clock clock;

    public EvaluationService(EvalCaseRepository cases, StudyDocumentRepository documents, SemanticRetriever retriever,
                             Clock clock) {
        this.cases = cases;
        this.documents = documents;
        this.retriever = retriever;
        this.clock = clock;
    }

    public List<EvalCase> listCases() {
        return cases.findAllDetailed();
    }

    @Transactional
    public EvalCase addCase(String question, Long documentId, Integer page) {
        if (!StringUtils.hasText(question)) {
            throw new BusinessException("Please enter a question.");
        }
        StudyDocument doc = null;
        if (documentId != null) {
            doc = documents.findById(documentId).orElseThrow(() -> new NotFoundException("Document not found"));
            if (page != null && (page < 1 || page > doc.getPageCount())) {
                throw new BusinessException("Page must be between 1 and " + doc.getPageCount() + ".");
            }
        }
        String q = question.strip();
        return cases.save(new EvalCase(q.length() > 500 ? q.substring(0, 500) : q, doc,
                doc == null ? null : page, LocalDateTime.now(clock)));
    }

    @Transactional
    public void deleteCase(Long id) {
        cases.deleteById(id);
    }

    public EvalReport run() {
        List<EvalRow> rows = new ArrayList<>();
        for (EvalCase c : cases.findAllDetailed()) {
            rows.add(evaluate(c, retriever.retrieve(c.getQuestion())));
        }
        return new EvalReport(rows, retriever.getTopK(), retriever.getThreshold());
    }

    static EvalRow evaluate(EvalCase c, RetrievalResult r) {
        if (!c.expectsAnswer()) {
            return new EvalRow(c, r, false, false, false, null);
        }
        long docId = c.getExpectedDocument().getId();
        Integer page = c.getExpectedPage();
        boolean docHit = false;
        Integer rank = null;
        List<ScoredChunk> top = r.topK();
        for (int i = 0; i < top.size(); i++) {
            IndexedChunk chunk = top.get(i).chunk();
            if (chunk.documentId() == docId) {
                docHit = true;
                if (rank == null && (page == null || chunk.page() == page)) {
                    rank = i + 1;
                }
            }
        }
        return new EvalRow(c, r, true, docHit, rank != null, rank);
    }

    /** One evaluated question. {@code rank} is the position (1..k) of the first chunk from the expected page. */
    public record EvalRow(EvalCase evalCase, RetrievalResult result, boolean positive, boolean documentHit,
                          boolean pageHit, Integer rank) {

        /** In-scope questions: right page retrieved and answered. Out-of-scope questions: correctly refused. */
        public boolean behavedCorrectly() {
            return positive ? pageHit && result.found() : !result.found();
        }
    }

    public record EvalReport(List<EvalRow> rows, int topK, double threshold) {

        private List<EvalRow> positives() {
            return rows.stream().filter(EvalRow::positive).toList();
        }

        private List<EvalRow> negatives() {
            return rows.stream().filter(r -> !r.positive()).toList();
        }

        public int positiveCount() { return positives().size(); }

        public int negativeCount() { return negatives().size(); }

        /** Top-k retrieval accuracy: a chunk from the expected page is in the top k. */
        public Double topKPageAccuracy() { return rate(positives(), EvalRow::pageHit); }

        /** A chunk from the expected document (any page) is in the top k. */
        public Double topKDocumentAccuracy() { return rate(positives(), EvalRow::documentHit); }

        /** The best-ranked chunk is from the expected page. */
        public Double top1PageAccuracy() { return rate(positives(), r -> r.rank() != null && r.rank() == 1); }

        /** In-scope questions that pass the threshold and would be answered. */
        public Double answeredRate() { return rate(positives(), r -> r.result().found()); }

        /** Out-of-scope questions correctly answered with "not found". */
        public Double refusalRate() { return rate(negatives(), r -> !r.result().found()); }

        public Double averageRetrievalMs() {
            return rows.isEmpty() ? null : rows.stream().mapToLong(r -> r.result().millis()).average().orElse(0);
        }

        /** Lowest top score among in-scope questions that found the right page (keep T below this). */
        public Double lowestCorrectScore() {
            return positives().stream().filter(EvalRow::pageHit).map(r -> r.result().topScore())
                    .filter(Objects::nonNull).min(Double::compare).orElse(null);
        }

        /** Highest top score among out-of-scope questions (keep T above this). */
        public Double highestOutOfScopeScore() {
            return negatives().stream().map(r -> r.result().topScore())
                    .filter(Objects::nonNull).max(Double::compare).orElse(null);
        }

        private static Double rate(List<EvalRow> rows, Predicate<EvalRow> test) {
            if (rows.isEmpty()) {
                return null;
            }
            return 100.0 * rows.stream().filter(test).count() / rows.size();
        }
    }
}
