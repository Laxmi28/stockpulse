# StockPulse Architecture

StockPulse is a Spring Boot and React application that turns inventory and demand
signals into explainable pricing and replenishment suggestions. Suggestions remain
pending until a human accepts or rejects them.

## System overview

```mermaid
flowchart LR
    UI[React/Vite console\nlocalhost:5173]
    API[Spring Boot REST API\nlocalhost:8080]
    DB[(H2 database)]
    EVENT[InventoryChangedEvent]
    TRIGGER[TriggerEvaluator]
    HOLDER[StrategyHolder]
    RULE[RuleBasedStrategy]
    AI[AiStrategy]
    LLM[LLM provider]
    SUGGESTIONS[(Pricing and reorder suggestions)]

    UI -->|HTTP / JSON| API
    API --> DB
    API --> EVENT
    EVENT --> TRIGGER
    TRIGGER --> HOLDER
    HOLDER --> RULE
    HOLDER --> AI
    AI --> LLM
    RULE --> SUGGESTIONS
    AI --> SUGGESTIONS
    SUGGESTIONS --> DB
    DB --> API
```

## Backend structure

The backend uses feature-oriented packages under
`src/main/java/com/stockpulse`:

- `product` — products, orders, product state, and inventory snapshots.
- `inventory` — snapshot models, repositories, and inventory events.
- `suggestion` — pricing/reorder suggestions, generation, decisions, and queries.
- `engine` — trigger evaluation, recommendation strategies, and runtime strategy mode.
- `ai` — LLM gateway, prompt construction, response parsing, and validation.
- `common` — API errors, exception handling, and shared domain exceptions.
- `config` — application bootstrap and seed data.

The normal dependency direction is:

```text
controller -> service -> repository -> entity
```

Controllers expose DTOs and do not contain domain logic. Services use constructor
injection. Money is represented with `BigDecimal`, and state values are enums with
explicit transition rules.

## Core business flow

1. `POST /products/{id}/orders` validates and applies an order.
2. Stock decreases and demand velocity increases.
3. An `InventoryChangedEvent` is published after the order transaction.
4. An asynchronous `@TransactionalEventListener` handles the event after commit.
5. `TriggerEvaluator` checks low-stock and demand-spike conditions.
6. `StrategyHolder` selects `RULE_BASED` or `AI` recommendation generation.
7. One recommendation produces both pricing and reorder suggestions.
8. Suggestions are persisted as `PENDING`.
9. A human accepts or rejects each suggestion.
10. Accepting a pricing suggestion updates the product only when its captured price
    still matches the current product price. Otherwise the API returns `409`.

Automatic generation is asynchronous and uses a new transaction so a slow or failed
recommendation does not block the order request.

## Recommendation strategies

`RecommendationStrategy` returns:

- recommended price;
- price confidence;
- reorder quantity;
- reorder confidence;
- reasoning;
- strategy and fallback metadata.

`RuleBasedStrategy` is deterministic and is always available. Its baseline rules are:

- demand spike: raise price by approximately 10%;
- low stock with velocity at least 5: raise price by approximately 5%;
- low stock with lower velocity: hold the price;
- reorder quantity: the greater of `2 * threshold - stock` and `3 * velocity`,
  rounded up to a multiple of five.

`AiStrategy` calls the configured LLM gateway. Its JSON output is parsed and checked
for valid price, quantity, confidence, and reasoning ranges. Missing credentials,
timeouts, malformed output, or unsafe values use the rule-based result and set
`fallbackUsed=true`.

The active mode is held in memory by `StrategyHolder` and can be changed without a
restart:

```text
GET /settings/strategy
PUT /settings/strategy  {"mode":"RULE_BASED"|"AI"}
```

## State and idempotency

Suggestion lifecycle:

```text
PENDING -> ACCEPTED
PENDING -> REJECTED
```

Accepted and rejected suggestions are terminal. Attempts to decide them again return
`409 Conflict`.

Product lifecycle includes:

```text
ACTIVE -> PRICE_REVIEW_PENDING
PRICE_REVIEW_PENDING -> ACTIVE
any state -> OUT_OF_STOCK when stock reaches zero
```

At most one pending pricing suggestion and one pending reorder suggestion may exist
for a product. Manual requests use `MANUAL` origin and trigger metadata, and obey the
same duplicate-pending rule as automatic requests.

## REST API

| Method | Endpoint | Purpose |
|---|---|---|
| `GET` | `/products` | List products |
| `GET` | `/products/{id}` | Get product details |
| `GET` | `/products/{id}/snapshots` | Get inventory history |
| `POST` | `/products/{id}/orders` | Simulate an order |
| `POST` | `/products/{id}/suggestions` | Request a manual recommendation |
| `GET` | `/suggestions/pricing?status=PENDING` | List pricing suggestions |
| `GET` | `/suggestions/reorder?status=PENDING` | List reorder suggestions |
| `POST` | `/suggestions/pricing/{id}/accept` | Accept a price |
| `POST` | `/suggestions/pricing/{id}/reject` | Reject a price |
| `POST` | `/suggestions/reorder/{id}/accept` | Accept a reorder recommendation |
| `POST` | `/suggestions/reorder/{id}/reject` | Reject a reorder recommendation |
| `GET/PUT` | `/settings/strategy` | Read or change the active strategy |

Errors use a consistent JSON shape containing `timestamp`, `status`, `message`, and
`path`. Validation failures return `400`; missing resources return `404`; invalid
state transitions and stale prices return `409`.

## Frontend architecture

The frontend is a small React/Vite console using plain `fetch` calls. It polls the
backend every three seconds and displays:

- product stock and demand velocity;
- current strategy mode;
- pending pricing and reorder suggestions;
- trigger and origin metadata;
- confidence, reasoning, and AI fallback status;
- Accept and Reject actions;
- simulated orders and manual suggestion requests.

The backend origin is configured with `VITE_API_URL` and defaults to
`http://localhost:8080`. Copy `frontend/.env.example` to `frontend/.env` when the
backend uses another origin. The backend allows the Vite origin through the
`FRONTEND_ORIGIN` setting, which defaults to `http://localhost:5173`.

## Runtime configuration

Configuration is in `src/main/resources/application.yml`:

- `SERVER_PORT` — backend port, default `8080`;
- `FRONTEND_ORIGIN` — permitted browser origin, default `http://localhost:5173`;
- `STRATEGY_DEFAULT` — initial strategy, default `RULE_BASED`;
- `VELOCITY_SPIKE` — demand-spike threshold, default `20`;
- `LLM_API_KEY` — optional AI provider key;
- `LLM_BASE_URL`, `LLM_MODEL`, `LLM_PRODUCT`, and `LLM_TIMEOUT_SECONDS` — AI settings.

No API keys are committed to the repository. The rule-based strategy supports local
development without an LLM key.

## Running and validating

Backend requirements are Java 21+ and Maven:

```powershell
mvn spring-boot:run
```

Frontend requirements are Node.js and npm:

```powershell
cd frontend
npm install
npm run dev
```

Useful validation commands from the repository root:

```powershell
mvn test
mvn javadoc:javadoc
cd frontend
npm run build
```

The application uses JUnit 5 and Mockito tests for parsing, strategies, trigger
evaluation, state behavior, product orders, suggestion decisions, and generation.

## Architectural trade-offs and future work

- In-process Spring events keep the demo simple and low latency, but events are not
  durable across an application crash. An outbox or message broker would be needed
  for production durability.
- Strategy mode is in memory and resets on restart. A database-backed setting would
  support persistence and multiple application instances.
- Demand velocity is an intentionally simple approximation. A time-windowed order
  history would be more accurate.
- H2 is used for local development. A production deployment should use a persistent
  PostgreSQL-compatible database.
- Authentication, roles, catalog CRUD, payments, competitor scraping, and real
  purchase-order creation are outside the current scope.