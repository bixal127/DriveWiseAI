package com.drivewise.rag;

import com.drivewise.domain.AnswerMode;
import com.drivewise.domain.AssistantQuery;
import com.drivewise.domain.User;
import com.drivewise.exception.BusinessException;
import com.drivewise.repository.AssistantQueryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The AI Study Assistant: retrieve the most relevant passages, then let a language model answer only from them.
 * Without a language model it falls back to showing the best passage, so it always works offline.
 */
@Service
public class AssistantService {

    public static final String NOT_FOUND_MESSAGE = "Not found in the available study material.";
    public static final int MAX_QUESTION_LENGTH = 500;

    static final String SYSTEM_PROMPT = """
            You are DriveWise AI, a study assistant for students preparing for the Nepal driving licence theory exam.
            Answer ONLY with information found in the numbered study-material passages you are given.
            Cite the passages you used like [1] or [2].
            If the passages do not contain the answer, reply with exactly: NOT_FOUND
            Do not use outside knowledge. Keep the answer short (2 to 5 sentences) and in plain language.""";

    private final SemanticRetriever retriever;
    private final LlmClient llm;
    private final AssistantQueryRepository queries;
    private final Clock clock;

    public AssistantService(SemanticRetriever retriever, LlmClient llm, AssistantQueryRepository queries, Clock clock) {
        this.retriever = retriever;
        this.llm = llm;
        this.queries = queries;
        this.clock = clock;
    }

    @Transactional
    public AssistantAnswer ask(User user, String rawQuestion) {
        String question = rawQuestion == null ? "" : rawQuestion.strip();
        if (question.length() < 3) {
            throw new BusinessException("Please type a question.");
        }
        if (question.length() > MAX_QUESTION_LENGTH) {
            throw new BusinessException("Please keep your question under " + MAX_QUESTION_LENGTH + " characters.");
        }

        long start = System.nanoTime();
        AssistantAnswer answer = answer(retriever.retrieve(question));
        long millis = (System.nanoTime() - start) / 1_000_000;
        answer = answer.withResponseMs(millis);

        queries.save(new AssistantQuery(user, question, answer.answer(), answer.mode(), answer.topScore(),
                SourceRef.serialize(answer.sources()), (int) Math.min(Integer.MAX_VALUE, millis),
                LocalDateTime.now(clock)));
        return answer;
    }

    /** Turns a retrieval result into an answer. Package-private for tests. */
    AssistantAnswer answer(RetrievalResult retrieval) {
        String question = retrieval.question();
        if (!retrieval.found()) {
            return notFound(retrieval);
        }

        List<SourceRef> sources = new ArrayList<>();
        for (ScoredChunk s : retrieval.kept()) {
            IndexedChunk c = s.chunk();
            sources.add(new SourceRef(sources.size() + 1, c.documentId(), c.documentTitle(), c.page(), s.score(),
                    snippet(c.content())));
        }

        String notice = null;
        if (llm.isEnabled()) {
            try {
                String reply = llm.chat(SYSTEM_PROMPT, userPrompt(question, retrieval.kept()));
                if (reply.toUpperCase(Locale.ROOT).contains("NOT_FOUND")) {
                    return notFound(retrieval);
                }
                return new AssistantAnswer(question, reply, AnswerMode.LLM, sources, retrieval.topScore(), 0, null);
            } catch (LlmClient.LlmUnavailableException e) {
                notice = "The AI model could not be reached, so the most relevant passage is shown instead.";
            }
        }
        String passage = retrieval.kept().getFirst().chunk().content();
        return new AssistantAnswer(question, passage + " [1]", AnswerMode.EXTRACTIVE, sources,
                retrieval.topScore(), 0, notice);
    }

    private static AssistantAnswer notFound(RetrievalResult retrieval) {
        return new AssistantAnswer(retrieval.question(), NOT_FOUND_MESSAGE, AnswerMode.NOT_FOUND, List.of(),
                retrieval.topScore(), 0, null);
    }

    static String userPrompt(String question, List<ScoredChunk> passages) {
        StringBuilder sb = new StringBuilder("Study-material passages:\n\n");
        int n = 1;
        for (ScoredChunk s : passages) {
            IndexedChunk c = s.chunk();
            sb.append('[').append(n++).append("] (").append(c.documentTitle()).append(", page ").append(c.page())
                    .append(")\n").append(c.content()).append("\n\n");
        }
        sb.append("Question: ").append(question);
        return sb.toString();
    }

    private static String snippet(String text) {
        return text.length() <= 220 ? text : text.substring(0, 220).replaceAll("\\s+\\S*$", "") + "...";
    }

    public List<AssistantQuery> history(Long userId) {
        return queries.findTop15ByUserIdOrderByCreatedAtDesc(userId);
    }

    public boolean isLlmEnabled() {
        return llm.isEnabled();
    }

    public String llmDescription() {
        return llm.isEnabled() ? llm.getModel() + " via " + llm.getProvider() : null;
    }
}
