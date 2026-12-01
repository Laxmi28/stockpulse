# StockPulse Slice 4 and 5 manual test guide

## What changed

### Slice 4: human approval workflow
- `POST /suggestions/pricing/{id}/accept` applies the recommended price only when the product still has the suggestion's captured `currentPrice`.
- A stale price returns `409`; no price or suggestion state is changed.
- Pricing rejection leaves the price unchanged and returns the product from `PRICE_REVIEW_PENDING` to `ACTIVE`.
- Reorder accept/reject records the business decision (`ACCEPTED` or `REJECTED`). It does not create a purchase order.
- Decisions are pending-only, so duplicate decisions return `409`.
- Accepting a price writes an inventory snapshot with cause `PRICE_CHANGE`.
12. `POST /products/{productId}/suggestions` provides a manual recommendation endpoint and returns `202`; a duplicate pending request returns `409`.

### Slice 5: merchandising console
- React/Vite now polls products and pending pricing/reorder suggestions every three seconds.
- Cards show product, trigger, origin, confidence, reasoning, strategy/fallback metadata, and the proposed change.
- Accept and Reject buttons call the Slice 4 endpoints and refresh the dashboard.

## Start

Terminal 1: `mvn spring-boot:run` (backend at `http://localhost:8080`)

Terminal 2: `cd frontend && npm run dev` (console at `http://localhost:5173`)

No LLM key is required: the default rule-based strategy is deterministic.

## API scenarios

1. `GET http://localhost:8080/products` and select an id.
2. Create a trigger: `POST /products/{id}/orders` with JSON `{"quantity":1}`. Use a seeded product whose stock is near its threshold. Wait for the async generator, then run `GET /suggestions/pricing` and `GET /suggestions/reorder`.
3. Copy a pricing suggestion `id`; accept it with `POST /suggestions/pricing/{id}/accept`. Verify status `ACCEPTED`, product price changed, and `GET /products/{id}/snapshots` contains `PRICE_CHANGE`.
4. Generate another suggestion (or use a pending one), then change inventory/order state before accepting. Accepting a suggestion whose captured price differs must return `409` with a stale-price message.
5. Reject a pending pricing suggestion. Verify `REJECTED`, unchanged product price, and product status `ACTIVE`.
6. Accept and reject reorder ids using `/suggestions/reorder/{id}/accept` and `/reject`. Verify their status via `GET /suggestions/reorder?status=ACCEPTED` or `REJECTED`.
7. Call `POST /products/{id}/suggestions` once. It returns `202`; calling it again while either recommendation is pending returns `409`.
8. Repeat accept/reject on an already decided id. Verify `409`.

PowerShell examples:

```powershell
$products = Invoke-RestMethod http://localhost:8080/products
$id = $products[0].id
Invoke-RestMethod "http://localhost:8080/products/$id/suggestions" -Method Post
Invoke-RestMethod http://localhost:8080/suggestions/pricing
```

## UI scenarios

- Open `http://localhost:5173`; verify product/review counts and two review columns.
- Verify cards display reasoning and `RULE_BASED` (or `AI` / `AI fallback` when configured).
- Click Accept on pricing and verify the card disappears after refresh; check the product price through the API.
- Click Reject on either card and verify it disappears without an unexpected price change.
- Stop the backend and click Refresh; verify a visible error message rather than a blank page.