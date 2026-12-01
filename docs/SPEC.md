# SPEC: StockPulse, Reactive Commerce Advisor (Sprint 1)

> Verbatim problem statement, seed SQL and LLMGateway starter live in `docs/PROBLEM.md`.

## 1. Goal
When inventory crosses a threshold or demand velocity spikes, the system detects it
automatically, asks a strategy (rule-based or LLM) for a price adjustment and a
reorder quantity, and queues both as PENDING suggestions for merchandising to
accept or reject. Nothing is applied without human approval.

Core loop to nail:
`order -> stock/velocity change -> trigger -> async recommendation -> PENDING suggestions -> accept -> price updated`

## 2. Scope
**Must have**
- [ ] Domain model + state machines: Product, InventorySnapshot, PricingSuggestion, ReorderSuggestion
- [ ] Seed data + `POST /products/{id}/orders` simulating sales
- [ ] Auto triggers (low stock, demand spike) -> async suggestion generation
- [ ] `RecommendationStrategy` with RuleBased + AI implementations, runtime switch
- [ ] AI advisor via LLMGateway: JSON output, validation, fallback
- [ ] Accept/reject endpoints with state machine + stale-price guard
- [ ] React console: pending suggestions, reasoning, AUTO/MANUAL badges, accept/reject
- [ ] Tests on logic, README, ADR.md, DEMO.md

**Should have (only after Must is demo-ready)**
- [ ] Velocity decay scheduler
- [ ] History tab (decided suggestions)
- [ ] Manual "Request suggestion" button (needed for the MANUAL badge, so effectively must)

**Out of scope**: catalog CRUD, cart/payment, competitor scraping, automated POs, auth.

## 3. Extension points for sprint 2/3 (design now, build later)
- Product: nullable `costPrice`, `competitorPrice`, `supplierId`
- Suggestion tables: nullable `competitorPriceAtTime`; reorder status room for `ORDERED`
- Strategy interface lets a new strategy (e.g. competitor-aware) be added without touching triggers
- Domain events: sprint 3 PO creation subscribes to `ReorderSuggestionAccepted`

## 4. Demo scenarios (these become DEMO.md)
| # | Action | Expected |
|---|---|---|
| 1 | Spike: POST orders on PRD-008 (Hoodie) a few times | Velocity crosses 20 -> DEMAND_SPIKE, AUTO pricing + reorder suggestions appear in seconds |
| 2 | Accept the hoodie price suggestion | Price updates in table, status leaves PRICE_REVIEW_PENDING, snapshot written |
| 3 | Low stock: POST order on PRD-003 (T-Shirt, stock 8 < 15) | LOW_STOCK suggestions appear; reject the reorder, accept the price |
| 4 | Toggle strategy to RULE_BASED live, click "Request suggestion" on PRD-007 | MANUAL badge, strategy chip = RULE_BASED, no restart |
| 5 | Remove API key (or bad key) and trigger again | Suggestion still appears with fallback warning |

## 5. Domain model
**Product**: id (String, PRD-001), sku, name, category, currentPrice (BigDecimal), stockLevel,
reorderThreshold, demandVelocity (units/hour, assumption), status
(ACTIVE | PRICE_REVIEW_PENDING | OUT_OF_STOCK), version (optimistic lock).

**InventorySnapshot**: id, productId, stockLevel, demandVelocity, price, cause
(SEED | ORDER | PRICE_CHANGE | DECAY), capturedAt. Last 5 snapshots go into the LLM prompt.

**PricingSuggestion**: id (UUID), productId, triggerType (LOW_STOCK | DEMAND_SPIKE | MANUAL),
origin (AUTO | MANUAL), currentPrice, recommendedPrice, confidence (0..1), reasoning,
strategyUsed (RULE_BASED | AI), fallbackUsed, status, createdAt, decidedAt, decisionNote.

**ReorderSuggestion**: same shape, with currentStock and recommendedQty instead of prices.

**State machines**
```
Suggestion: PENDING -> ACCEPTED | REJECTED     (terminal states; anything else -> 409)
Product:    ACTIVE -> PRICE_REVIEW_PENDING (suggestion created)
            PRICE_REVIEW_PENDING -> ACTIVE (pricing accepted or rejected)
            any -> OUT_OF_STOCK (stock = 0);  OUT_OF_STOCK rejects orders with 409
```

## 6. Trigger rules (config-driven)
- LOW_STOCK: stock after order < reorderThreshold
- DEMAND_SPIKE: velocity after order >= `commerce.trigger.velocity-spike` (default 20)
- Each order adds its quantity to demandVelocity; optional scheduler decays it 10%/min
- If both fire, triggerType = DEMAND_SPIKE and both flags go into the AI context
- Dedupe: skip if a PENDING suggestion already exists for that product and kind
- Manual request: same pipeline with origin MANUAL, triggerType MANUAL; 409 if one is pending

## 7. Rule-based baseline
| Condition | Price | Confidence |
|---|---|---|
| DEMAND_SPIKE | +10%, rounded to .99 | 0.7 |
| LOW_STOCK and velocity >= 5 | +5% | 0.6 |
| LOW_STOCK and velocity < 5 | hold price | 0.4 |
| MANUAL | hold price | 0.3 |

Reorder qty = `max(2 * reorderThreshold - stock, velocity * 3)`, rounded up to a multiple of 5.

## 8. AI advisor contract
Prompt includes: product, category, price, stock, threshold, velocity, last snapshots,
trigger type and flags, rules ("raise to protect stock, discount only to clear
slow movers, stay within +/-30%"), and the JSON schema below.
```json
{ "recommendedPrice": 0.0, "priceConfidence": 0.0,
  "reorderQuantity": 0, "reorderConfidence": 0.0, "reasoning": "plain English, max 80 words" }
```
Validation: parse, price > 0 and within +/-30%, qty 0..10x threshold, confidences in [0,1],
reasoning non-empty. Otherwise fall back to RuleBased and set `fallbackUsed=true`.
Timeout 10s, one retry. No API key = fallback path (demo never hard-fails).
The pricing and reorder suggestions from one recommendation share a single LLM call.

## 9. REST API (paths as in the problem statement)
| Method | Path | Notes |
|---|---|---|
| GET | /products, /products/{id} | list/detail with status |
| GET | /products/{id}/snapshots | history |
| POST | /products/{id}/orders `{quantity}` | 201; 409 if out of stock or qty > stock |
| POST | /products/{id}/suggestions | manual request, 202; 409 if pending exists |
| GET | /suggestions/pricing?status= | default PENDING |
| GET | /suggestions/reorder?status= | default PENDING |
| POST | /suggestions/pricing/{id}/accept, /reject | 409 invalid transition or stale price |
| POST | /suggestions/reorder/{id}/accept, /reject | 409 invalid transition |
| GET/PUT | /settings/strategy `{mode: RULE_BASED|AI}` | runtime switch |

## 10. UI (React + Vite, polling 3s)
Header: strategy toggle + current mode. Left: products table with stock bar, velocity,
status chip, Simulate order, Request suggestion. Right: pending suggestion cards
(pricing + reorder paired per product) with AUTO/MANUAL badge, trigger chip, strategy
chip, fallback warning, confidence, reasoning, Accept/Reject. Tab: History.

## 11. Package layout
`com.stockpulse.{product, inventory, suggestion, engine, ai, common, config}`
engine = RecommendationStrategy, RuleBasedStrategy, AiStrategy, StrategyHolder, TriggerEvaluator.

## 12. Three-hour plan
| Slice | Window | Deliverable | Checkpoint |
|---|---|---|---|
| 0 Setup | 0:00-0:15 | Repo, docs/PROBLEM.md, CLAUDE.md, SPEC.md, kickoff prompt, plan review | Plan approved, scope cut |
| 1 Foundation | 0:15-0:45 | Spring Boot scaffold, entities, enums + state machines, seed, GET products, POST orders, snapshots, error handler | Order reduces stock via curl; tests pass |
| 2 Reactive loop | 0:45-1:20 | InventoryChangedEvent, async listener, TriggerEvaluator, RuleBasedStrategy, suggestion entities, list endpoints, dedupe | Order on PRD-003 creates 2 PENDING suggestions without any click |
| 3 AI advisor | 1:20-1:55 | LLMGateway implemented, prompt builder, parser/validator, AiStrategy, fallback, StrategyHolder + settings endpoint | Real AI suggestion with reasoning; bad key -> fallback |
| 4 Approval flow | 1:55-2:10 | Accept/reject, price application, stale guard, manual request endpoint | Accept updates product price |
| 5 Console | 2:10-2:40 | React UI per section 10 | Full demo scenarios 1-4 run in the browser |
| 6 Wrap-up | 2:40-3:00 | Remaining tests, ADR.md finalized, README, DEMO.md, record video | Repo pushed, video recorded |

Rules: tests are written inside each slice, not at the end. Commit after every slice.
Freeze new features at 2:30. If behind, cut in this order: history tab, velocity decay,
Postgres, UI polish. Never cut: state machines, fallback, ADR.

## 13. Assumptions and open questions
- Velocity unit is units/hour; spike threshold 20 is configurable (hoodie starts at 15, so a few orders cross it)
- Product status moves to PRICE_REVIEW_PENDING when a pricing suggestion is created
- Reorder acceptance only records approval in sprint 1 (no PO created)
- Strategy mode is held in memory (resets on restart); default from config
- Open: do the 3 hours include the demo video and ADR? (plan assumes yes)

## 14. Acceptance checklist
- [ ] Scenarios 1-5 in section 4 pass in the browser
- [ ] No suggestion is applied without accept; illegal transitions return 409
- [ ] Switching strategy takes effect without restart
- [ ] LLM failure never breaks the flow
- [ ] Tests pass; no secrets in repo; README, ADR.md, DEMO.md complete
