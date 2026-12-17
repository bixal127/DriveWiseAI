package com.drivewise.web;

import com.drivewise.domain.AssistantQuery;
import com.drivewise.exception.BusinessException;
import com.drivewise.rag.AssistantAnswer;
import com.drivewise.rag.AssistantService;
import com.drivewise.rag.SourceRef;
import com.drivewise.rag.VectorIndex;
import com.drivewise.security.AppUserDetails;
import com.drivewise.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** The AI Study Assistant chat page and its JSON endpoint. */
@Controller
public class AssistantController {

    private final AssistantService assistant;
    private final UserService users;
    private final VectorIndex index;

    public AssistantController(AssistantService assistant, UserService users, VectorIndex index) {
        this.assistant = assistant;
        this.users = users;
        this.index = index;
    }

    @GetMapping("/assistant")
    public String page(@AuthenticationPrincipal AppUserDetails me, Model model) {
        List<AssistantQuery> history = new ArrayList<>(assistant.history(me.getId()));
        Collections.reverse(history); // oldest first, like a chat
        model.addAttribute("history", history.stream().map(q -> new HistoryItem(q, SourceRef.parse(q.getSources()))).toList());
        model.addAttribute("llm", assistant.llmDescription());
        model.addAttribute("indexedChunks", index.size());
        model.addAttribute("suggestions", List.of(
                "What does a blue circular sign mean?",
                "How far should I stay behind another car in the rain?",
                "What should I do first at an accident?",
                "What is the bluebook?"));
        return "assistant/chat";
    }

    @PostMapping("/api/assistant/ask")
    @ResponseBody
    public ResponseEntity<?> ask(@RequestBody Map<String, String> body, @AuthenticationPrincipal AppUserDetails me) {
        try {
            AssistantAnswer answer = assistant.ask(users.get(me.getId()), body.get("question"));
            return ResponseEntity.ok(answer);
        } catch (BusinessException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    public record HistoryItem(AssistantQuery query, List<SourceRef> sources) {
    }
}
