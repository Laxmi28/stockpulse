# ADR.md: StockPulse Architecture Decisions

Status of each decision: Accepted (edit if reality changes during the build).
Format: Context, Decision, Alternatives considered, Consequences.

## ADR-1: Event-driven reactive loop with Spring events
**Context**: Suggestions must appear automatically when stock drops or demand spikes, without a button click.
**Decision**: The order service publishes `InventoryChangedEvent`. An `@Async` `@TransactionalEventListener(AFTER_COMMIT)` evaluates triggers and generates suggestions in a new transaction.
**Alternatives**: Scheduled polling job (adds latency, scans all products); message broker like Kafka (over-engineered for one process).
**Consequences**: Low latency and decoupled order path, so a slow LLM never blocks an order. In-process only: events are lost if the app crashes between commit and handling. Sprint 3 would add an outbox or broker if durability is needed.

## ADR-2: One RecommendationStrategy returning price and reorder together
**Context**: Pricing and reorder both need the same context, and the LLM can answer both in one call.
**Decision**: A single `RecommendationStrategy` interface with `RuleBasedStrategy` and `AiStrategy`. One call yields both suggestions.
**Alternatives**: Separate PricingStrategy and ReorderStrategy (two LLM calls, inconsistent reasoning).
**Consequences**: Half the LLM cost and latency, and consistent reasoning. Splitting them later is possible if reorder needs a different provider.

## ADR-3: Runtime strategy switch via an in-memory holder
**Context**: Merchandising must switch between rule-based and AI without a restart.
**Decision**: `StrategyHolder` wraps an `AtomicReference<Mode>`, exposed by `PUT /settings/strategy`; default comes from config.
**Alternatives**: Persist the setting in the database (survives restarts, more code); Spring profiles (requires restart).
**Consequences**: Instant, thread-safe switching. Not persisted and not shared across instances. A DB-backed setting is the sprint 2 upgrade.

## ADR-4: Treat LLM output as untrusted; always fall back to rules
**Context**: LLMs return malformed, out-of-range or no output, and providers time out.
**Decision**: Strip fences, parse JSON, validate ranges (price within +/-30%, bounded quantity, confidence in [0,1]); on any failure, timeout (10s, one retry) or missing key, use the rule-based result and flag `fallbackUsed=true`.
**Alternatives**: Fail the request (breaks the autonomous loop); trust the model (unsafe price changes).
**Consequences**: The loop is always available, and merchandising can see when AI was not used. Rule-based quality caps the fallback quality.

## ADR-5: Human approval, with a stale-price guard
**Context**: Price changes affect revenue and must not be applied autonomously.
**Decision**: Suggestions are PENDING until accepted. Accept applies the price only if the product price still equals the suggestion's `currentPrice`; otherwise 409.
**Alternatives**: Auto-apply high-confidence suggestions (risky); no staleness check (could overwrite a newer price).
**Consequences**: Safe and auditable. Slightly more friction: a stale suggestion must be regenerated.

## ADR-6: Demand velocity model
**Context**: The seed provides an integer `demand_velocity`, with no definition.
**Decision**: Units per hour. Each order adds its quantity; an optional scheduler decays it 10% per minute. Spike when velocity >= 20 (configurable).
**Alternatives**: Compute from a sliding window over order history (more accurate, needs an orders table that is out of scope).
**Consequences**: Simple and demo-friendly. An approximation: replace with windowed computation when real order data exists.

## ADR-7: Idempotent triggers
**Context**: Repeated orders would otherwise flood merchandising with duplicates.
**Decision**: At most one PENDING pricing and one PENDING reorder suggestion per product; later triggers are skipped while one is pending.
**Alternatives**: Supersede older suggestions with newer ones (fresher data, more state to manage).
**Consequences**: Quiet queue. A pending suggestion can become slightly outdated; supersede is a planned improvement.

## ADR-8: Extension points for sprint 2/3
Nullable `costPrice`, `competitorPrice`, `supplierId` on Product; nullable `competitorPriceAtTime` on suggestions; `ORDERED` reserved for reorder status; accepted-suggestion domain events so purchase orders can subscribe without changing triggers.

## What I would do next
Durable events (outbox), DB-backed settings, windowed velocity, suggestion supersede/expiry, competitor-aware strategy, audit trail of decisions, auth and roles for approvers, and evaluating AI vs rule-based outcomes over time.

## How AI was used in this build
Spec first, then slice-by-slice prompts with a repo-level CLAUDE.md for context. I reviewed every diff, ran tests after each slice, and rewrote parts I did not understand. (Edit this to reflect what actually happened.)

## Final implementation notes
The completed demo includes automatic order-driven recommendations, the manual
request endpoint, runtime strategy selection, safe AI fallback, pending-only
approval, stale-price protection, and the React polling console. Manual requests
use `MANUAL` for trigger and origin and follow the same pending deduplication rule
as automatic requests. The complete plain-English walkthrough is in `DEMO.md`.
