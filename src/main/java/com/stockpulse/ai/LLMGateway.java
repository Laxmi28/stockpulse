package com.stockpulse.ai;

/** Gateway abstraction for an OpenAI-compatible language-model endpoint. */
public interface LLMGateway {
    /**
     * Sends a prompt and returns the model's message content.
     *
     * @param prompt JSON-only recommendation prompt
     * @return raw model message content
     */
    String complete(String prompt);
}