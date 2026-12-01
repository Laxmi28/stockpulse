package com.stockpulse.engine.service;

import com.stockpulse.ai.LLMGateway;
import com.stockpulse.ai.RecommendationResponseParser;
import com.stockpulse.engine.model.Recommendation;
import com.stockpulse.engine.model.TriggerDecision;
import com.stockpulse.product.model.Product;
import com.stockpulse.suggestion.model.StrategyUsed;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** Uses the configured LLM and falls back to deterministic rules on any AI failure. */
@Component
public class AiStrategy implements RecommendationStrategy {
    private final LLMGateway gateway;
    private final RecommendationResponseParser parser;
    private final RuleBasedStrategy fallback;
    private final Executor llmExecutor;
    private final Semaphore concurrencyLimit;
    private final Duration executionTimeout;

    /** Creates the AI strategy with its gateway, validator, and fallback strategy. */
    public AiStrategy(LLMGateway gateway, RecommendationResponseParser parser, RuleBasedStrategy fallback) {
        this(gateway, parser, fallback, Runnable::run, 100, 15);
    }

    /** Creates the AI strategy with an isolated executor and bounded provider concurrency. */
    @Autowired
    public AiStrategy(LLMGateway gateway, RecommendationResponseParser parser, RuleBasedStrategy fallback,
                      @Qualifier("llmExecutor") Executor llmExecutor,
                      @Value("${llm.max-concurrent:32}") int maxConcurrent,
                      @Value("${llm.execution-timeout-seconds:15}") long timeoutSeconds) {
        this.gateway = gateway;
        this.parser = parser;
        this.fallback = fallback;
        this.llmExecutor = llmExecutor;
        this.concurrencyLimit = new Semaphore(Math.max(1, maxConcurrent));
        this.executionTimeout = Duration.ofSeconds(Math.max(1, timeoutSeconds));
    }

    /**
     * Requests one combined pricing/reorder recommendation and marks fallback results transparently.
     */
    @Override
    public Recommendation recommend(Product product, TriggerDecision trigger) {
        try {
            String response = callLlm(prompt(product, trigger));
            Recommendation parsed = parser.parse(response,
                    product.getCurrentPrice(), product.getReorderThreshold());
            return parsed;
        } catch (RuntimeException failure) {
            Recommendation rule = fallback.recommend(product, trigger);
            return new Recommendation(rule.recommendedPrice(), rule.priceConfidence(), rule.reorderQuantity(),
                    rule.reorderConfidence(), "AI unavailable; " + rule.reasoning(), StrategyUsed.RULE_BASED, true,
                    failure.getMessage() == null ? failure.getClass().getSimpleName() : failure.getMessage());
        }
    }

    private String callLlm(String prompt) {
        boolean acquired = false;
        Future<String> request = null;
        try {
            acquired = concurrencyLimit.tryAcquire(executionTimeout.toMillis(), TimeUnit.MILLISECONDS);
            if (!acquired) {
                throw new IllegalStateException("LLM concurrency limit reached");
            }
            request = java.util.concurrent.CompletableFuture.supplyAsync(() -> gateway.complete(prompt), llmExecutor);
            return request.get(executionTimeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("LLM request interrupted", ex);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            throw cause instanceof RuntimeException runtime ? runtime : new IllegalStateException(cause);
        } catch (TimeoutException ex) {
            if (request != null) request.cancel(true);
            throw new IllegalStateException("LLM request timed out", ex);
        } finally {
            if (acquired) concurrencyLimit.release();
        }
    }

    private String prompt(Product product, TriggerDecision trigger) {
        String triggerInstruction = switch (trigger.triggerType()) {
            case LOW_STOCK -> "Prioritize replenishment and protect availability; change price only modestly. ";
            case DEMAND_SPIKE -> "Prioritize preventing a stockout during the demand spike; recommend enough stock for the next selling period. ";
            case MANUAL -> "Explain the recommendation using the current inventory facts without assuming an automatic trigger. ";
        };
        return "Return JSON only with fields recommendedPrice, priceConfidence, reorderQuantity, "
                + "reorderConfidence, reasoning. Reasoning must be plain English and <=80 words. "
                + "Price must stay within +/-30% of current price; quantity must be 0..10x threshold. "
                + triggerInstruction + "Raise price to protect stock, discount only to clear slow movers. "
                + "Product=" + product.getName() + ", category=" + product.getCategory()
                + ", currentPrice=" + product.getCurrentPrice() + ", stock=" + product.getStockLevel()
                + ", threshold=" + product.getReorderThreshold() + ", velocity=" + product.getDemandVelocity()
                + ", trigger=" + trigger.triggerType() + ", lowStock=" + trigger.lowStock()
                + ", demandSpike=" + trigger.demandSpike() + ".";
    }
}