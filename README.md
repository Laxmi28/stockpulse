# StockPulse

StockPulse is a reactive commerce advisor for ShopStream. The sprint-1 goal is
to turn inventory signals into explainable pricing and replenishment suggestions
for human approval.

## Repository layout

- `src/main/java/com/stockpulse` — Spring Boot backend
- `product` and `inventory` feature packages use `controller`, `service`,
  `repository`, `model`, and `dto` layers
- `src/main/resources` — backend configuration
- `frontend` — React/Vite merchandising console
- `docs` — problem statement, specification, and architecture notes

## Run the backend

Requirements: Java 21+ and Maven.

```bash
mvn spring-boot:run
```

The backend runs on `http://localhost:8080`. Swagger UI will be available at
`http://localhost:8080/swagger-ui.html` once API slices are implemented.

## Run the frontend

Requirements: Node.js and npm.

```bash
cd frontend
npm install
npm run dev
```

The console runs on `http://localhost:5173`.

Copy `.env.example` to `.env` when configuring the LLM integration. Never
commit API keys.

## Current status

Slices 1-5 are implemented: seeded products, inventory snapshots, product/order
APIs, asynchronous recommendations, AI fallback, runtime strategy switching,
human approval with stale-price protection, and the React merchandising console.
See `TEST.md` for API and UI manual test scenarios.