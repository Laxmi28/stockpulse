package com.stockpulse.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Calls the configured OpenAI-compatible endpoint with a bounded one-retry policy. */
@Component
public class RestClientLLMGateway implements LLMGateway {
    private final RestClient client;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String productHeader;
    private final String model;

    /** Creates a gateway using environment-backed endpoint, model, key, and timeout settings. */
    public RestClientLLMGateway(ObjectMapper objectMapper,
                                @Value("${llm.base-url:https://litellm-qc.zycus.net/v1/chat/completions}") String baseUrl,
                                @Value("${llm.api-key:}") String apiKey,
                                @Value("${llm.model:gpt-5.6-luna-azure-payg-global}") String model,
                                @Value("${llm.product:PC1}") String productHeader,
                                @Value("${llm.timeout-seconds:10}") int timeoutSeconds) {
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.productHeader = productHeader;
        this.model = model;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(timeoutSeconds));
        factory.setReadTimeout(Duration.ofSeconds(timeoutSeconds));
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    /** Throws on missing credentials or failed requests so the AI strategy can fall back. */
    @Override
    public String complete(String prompt) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("LLM API key is not configured");
        }
        RuntimeException failure = null;
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                String body = objectMapper.createObjectNode()
                        .put("model", model)
                        .set("messages", objectMapper.createArrayNode()
                                .add(objectMapper.createObjectNode().put("role", "user").put("content", prompt)))
                        .toString();
                String response = client.post().contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + apiKey)
                        .header("product", productHeader)
                        .body(body).retrieve().body(String.class);
                JsonNode root = objectMapper.readTree(response);
                JsonNode content = root.path("choices").path(0).path("message").path("content");
                if (!content.isTextual()) throw new IllegalStateException("LLM response has no message content");
                return content.asText();
            } catch (Exception ex) {
                failure = ex instanceof RuntimeException runtime ? runtime : new IllegalStateException(ex);
            }
        }
        throw new IllegalStateException("LLM request failed after one retry", failure);
    }
}