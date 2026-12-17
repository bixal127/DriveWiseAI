package com.drivewise.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Minimal client for any OpenAI-compatible chat-completions API (Groq, Google Gemini, OpenRouter, Ollama, ...).
 * It is "enabled" when an API key is configured or the base URL points at a local server such as Ollama.
 */
@Component
public class LlmClient {

    private static final Logger log = LoggerFactory.getLogger(LlmClient.class);

    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final RestClient http;

    public LlmClient(@Value("${app.llm.base-url:}") String baseUrl,
                     @Value("${app.llm.api-key:}") String apiKey,
                     @Value("${app.llm.model:}") String model,
                     @Value("${app.llm.timeout:PT60S}") Duration timeout) {
        this.baseUrl = baseUrl == null ? "" : baseUrl.replaceAll("/+$", "");
        this.apiKey = apiKey;
        this.model = model;
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build());
        factory.setReadTimeout(timeout);
        this.http = RestClient.builder().requestFactory(factory).build();
    }

    public boolean isEnabled() {
        return StringUtils.hasText(baseUrl) && StringUtils.hasText(model)
                && (StringUtils.hasText(apiKey) || isLocal());
    }

    private boolean isLocal() {
        try {
            String host = URI.create(baseUrl).getHost();
            return "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public String getModel() { return model; }

    public String getProvider() {
        try {
            return URI.create(baseUrl).getHost();
        } catch (IllegalArgumentException e) {
            return baseUrl;
        }
    }

    /** Sends one system + user message and returns the model's reply. */
    @SuppressWarnings("unchecked")
    public String chat(String system, String user) {
        if (!isEnabled()) {
            throw new LlmUnavailableException("No language model is configured");
        }
        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0.1,
                "max_tokens", 600,
                "messages", List.of(
                        Map.of("role", "system", "content", system),
                        Map.of("role", "user", "content", user)));
        try {
            Map<String, Object> response = http.post()
                    .uri(baseUrl + "/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .headers(h -> {
                        if (StringUtils.hasText(apiKey)) {
                            h.setBearerAuth(apiKey);
                        }
                    })
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            List<Map<String, Object>> choices = response == null ? null : (List<Map<String, Object>>) response.get("choices");
            if (choices == null || choices.isEmpty()) {
                throw new LlmUnavailableException("The language model returned no answer");
            }
            Map<String, Object> message = (Map<String, Object>) choices.getFirst().get("message");
            Object content = message == null ? null : message.get("content");
            if (content == null) {
                throw new LlmUnavailableException("The language model returned an empty answer");
            }
            return content.toString().trim();
        } catch (RestClientException e) {
            log.warn("Language model call failed: {}", e.getMessage());
            throw new LlmUnavailableException("The language model could not be reached", e);
        }
    }

    public static class LlmUnavailableException extends RuntimeException {
        public LlmUnavailableException(String message) {
            super(message);
        }

        public LlmUnavailableException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
