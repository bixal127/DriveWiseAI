package com.drivewise.rag;

import com.drivewise.domain.AnswerMode;
import com.drivewise.exception.BusinessException;
import com.drivewise.repository.AssistantQueryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AssistantServiceTest {

    private LlmClient llm;
    private AssistantService service;

    private static final ScoredChunk SIGN = new ScoredChunk(
            new IndexedChunk(1, 10, "Handbook", 2, "A blue circle is a mandatory sign: you must obey it.", new float[]{1}), 0.72);
    private static final ScoredChunk SIGNAL = new ScoredChunk(
            new IndexedChunk(2, 10, "Handbook", 3, "A red light means stop behind the line.", new float[]{1}), 0.51);

    private static RetrievalResult found(String question) {
        return new RetrievalResult(question, List.of(SIGN, SIGNAL), List.of(SIGN, SIGNAL), 3);
    }

    @BeforeEach
    void setUp() {
        llm = mock(LlmClient.class);
        service = new AssistantService(mock(SemanticRetriever.class), llm, mock(AssistantQueryRepository.class),
                Clock.systemDefaultZone());
    }

    @Test
    void notFoundWhenNothingPassesTheThreshold() {
        RetrievalResult none = new RetrievalResult("Who won the football match?", List.of(SIGN), List.of(), 2);

        AssistantAnswer answer = service.answer(none);

        assertThat(answer.mode()).isEqualTo(AnswerMode.NOT_FOUND);
        assertThat(answer.answer()).isEqualTo(AssistantService.NOT_FOUND_MESSAGE);
        assertThat(answer.sources()).isEmpty();
        assertThat(answer.topScore()).isEqualTo(0.72);
        verify(llm, never()).chat(anyString(), anyString());
    }

    @Test
    void extractiveAnswerWithoutLanguageModel() {
        when(llm.isEnabled()).thenReturn(false);

        AssistantAnswer answer = service.answer(found("What does a blue circle mean?"));

        assertThat(answer.mode()).isEqualTo(AnswerMode.EXTRACTIVE);
        assertThat(answer.answer()).startsWith("A blue circle is a mandatory sign").endsWith("[1]");
        assertThat(answer.sources()).hasSize(2);
        assertThat(answer.sources().getFirst().page()).isEqualTo(2);
        assertThat(answer.sources().getFirst().number()).isEqualTo(1);
        assertThat(answer.notice()).isNull();
    }

    @Test
    void languageModelAnswerIsGroundedInPassages() {
        when(llm.isEnabled()).thenReturn(true);
        when(llm.chat(eq(AssistantService.SYSTEM_PROMPT), contains("[1] (Handbook, page 2)")))
                .thenReturn("It is a mandatory sign, so you must obey it [1].");

        AssistantAnswer answer = service.answer(found("What does a blue circle mean?"));

        assertThat(answer.mode()).isEqualTo(AnswerMode.LLM);
        assertThat(answer.answer()).isEqualTo("It is a mandatory sign, so you must obey it [1].");
        assertThat(answer.sources()).extracting(SourceRef::page).containsExactly(2, 3);
    }

    @Test
    void languageModelCanRefuse() {
        when(llm.isEnabled()).thenReturn(true);
        when(llm.chat(anyString(), anyString())).thenReturn("NOT_FOUND");

        AssistantAnswer answer = service.answer(found("What is the fine for parking?"));

        assertThat(answer.mode()).isEqualTo(AnswerMode.NOT_FOUND);
        assertThat(answer.answer()).isEqualTo(AssistantService.NOT_FOUND_MESSAGE);
    }

    @Test
    void fallsBackToPassageWhenModelIsUnreachable() {
        when(llm.isEnabled()).thenReturn(true);
        when(llm.chat(anyString(), anyString())).thenThrow(new LlmClient.LlmUnavailableException("timeout"));

        AssistantAnswer answer = service.answer(found("What does a blue circle mean?"));

        assertThat(answer.mode()).isEqualTo(AnswerMode.EXTRACTIVE);
        assertThat(answer.notice()).contains("could not be reached");
    }

    @Test
    void promptNumbersPassagesWithTheirPages() {
        String prompt = AssistantService.userPrompt("Q?", List.of(SIGN, SIGNAL));
        assertThat(prompt).contains("[1] (Handbook, page 2)").contains("[2] (Handbook, page 3)").endsWith("Question: Q?");
    }

    @Test
    void rejectsEmptyOrTooLongQuestions() {
        assertThatThrownBy(() -> service.ask(null, "  ")).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.ask(null, "x".repeat(501))).isInstanceOf(BusinessException.class);
    }

    @Test
    void sourcesSurviveStorage() {
        List<SourceRef> sources = List.of(new SourceRef(1, 10, "Hand|book", 2, 0.7, "s"), new SourceRef(2, 11, "Rules", 5, 0.5, "t"));
        List<SourceRef> parsed = SourceRef.parse(SourceRef.serialize(sources));
        assertThat(parsed).extracting(SourceRef::documentId).containsExactly(10L, 11L);
        assertThat(parsed).extracting(SourceRef::page).containsExactly(2, 5);
        assertThat(parsed.getFirst().title()).isEqualTo("Hand/book");
        assertThat(SourceRef.parse(null)).isEmpty();
    }
}
