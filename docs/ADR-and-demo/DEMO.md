# StockPulse: complete demo in plain English

## What this product does

StockPulse watches stock and sales speed. When stock is low or demand rises quickly,
it prepares a possible price and a possible reorder quantity. It never changes a
price by itself: a person must choose Accept or Reject.

## How decisions are made

1. An order reduces stock and increases demand velocity.
2. Low stock means stock is below the product's reorder threshold.
3. A demand spike means velocity reaches 20 units per hour by default.
4. The selected strategy is either `RULE_BASED` or `AI`.
5. Invalid, unavailable, or unsafe AI output uses the safe rule-based fallback.
6. Suggestions are saved as `PENDING` until a person decides.
7. A price acceptance only works if the product price still matches the price shown
   in the suggestion. If it changed, the request returns `409` instead of replacing
   a newer price.

Rule-based pricing raises a demand-spike price by about 10%, raises low-stock price
by 5% when velocity is at least 5, and otherwise holds the price. Reorder quantity
uses the larger of `2 x threshold - stock` and `3 x velocity`, rounded to a multiple
of 5.

## Complete test walkthrough

Start the backend with `mvn spring-boot:run`, then start the console in another
terminal with `cd frontend` followed by `npm run dev`. Open `http://localhost:5173`.

Useful seeded products:

| ID | Product | Stock | Threshold | Velocity | Use |
|---|---|---:|---:|---:|---|
| PRD-003 | T-Shirt | 8 | 15 | 3 | Already low stock |
| PRD-008 | Hoodie | 40 | 12 | 15 | Demand-spike demonstration |

### Put recommendation buttons on the board

```powershell
Invoke-WebRequest http://localhost:8080/products/PRD-003/suggestions -Method POST
```

This returns `202 Accepted`. Wait three seconds or click Refresh. The board now
shows pricing and reorder cards with Accept and Reject buttons. Manual cards show
`MANUAL` as their origin.

### Inspect the recommendation IDs

```powershell
Invoke-RestMethod "http://localhost:8080/suggestions/pricing?status=PENDING"
Invoke-RestMethod "http://localhost:8080/suggestions/reorder?status=PENDING"
```

Copy one pricing `id` and one reorder `id` from these responses.

### Accept a price

```powershell
$id = "COPY-PRICING-ID-HERE"
Invoke-RestMethod "http://localhost:8080/suggestions/pricing/$id/accept" -Method POST
```

The suggestion becomes `ACCEPTED`, the price is applied, the product leaves
`PRICE_REVIEW_PENDING`, and a `PRICE_CHANGE` snapshot is written. The card leaves
the pending board.

Verify with:

```powershell
Invoke-RestMethod http://localhost:8080/products/PRD-003
Invoke-RestMethod http://localhost:8080/products/PRD-003/snapshots
```

### Reject a reorder

```powershell
$id = "COPY-REORDER-ID-HERE"
Invoke-RestMethod "http://localhost:8080/suggestions/reorder/$id/reject" -Method POST
```

It becomes `REJECTED`; no purchase order is created.

### Create an automatic demand-spike recommendation

Place an order on the hoodie. Its velocity starts at 15, so a quantity of 5 reaches
the default threshold of 20:

```powershell
$body = @{ quantity = 5 } | ConvertTo-Json
Invoke-RestMethod http://localhost:8080/products/PRD-008/orders -Method POST `
  -ContentType "application/json" -Body $body
```

After the asynchronous listener finishes, the board shows `AUTO`, trigger
`DEMAND_SPIKE`, and pending pricing/reorder cards.

### Switch strategies without restarting

```powershell
Invoke-RestMethod http://localhost:8080/settings/strategy
$body = @{ mode = "RULE_BASED" } | ConvertTo-Json
Invoke-RestMethod http://localhost:8080/settings/strategy -Method PUT -ContentType "application/json" -Body $body
```

To test AI mode, send the same request with `AI`. The mode is memory-only and resets
when the application restarts.

### Test fallback

Select `AI` without configuring `LLM_API_KEY`, then request a product with no pending
recommendation:

```powershell
Invoke-WebRequest http://localhost:8080/products/PRD-007/suggestions -Method POST
```

Cards still appear. Their API metadata shows `fallbackUsed: true` and the safe
rule-based result.

### Test duplicate decisions

Call an accept or reject endpoint twice for the same ID. The second call returns
`409 Conflict`, because `ACCEPTED` and `REJECTED` are final states.

## Endpoint checklist

| Purpose | Method | Endpoint |
|---|---|---|
| Products | GET | `/products` |
| Product detail | GET | `/products/{id}` |
| Inventory history | GET | `/products/{id}/snapshots` |
| Simulate sale | POST | `/products/{id}/orders` |
| Manual recommendation | POST | `/products/{id}/suggestions` |
| Pending pricing | GET | `/suggestions/pricing?status=PENDING` |
| Pending reorder | GET | `/suggestions/reorder?status=PENDING` |
| Price decision | POST | `/suggestions/pricing/{id}/accept` or `/reject` |
| Reorder decision | POST | `/suggestions/reorder/{id}/accept` or `/reject` |
| Strategy | GET/PUT | `/settings/strategy` |

The application does not create real purchase orders, does not auto-apply prices,
does not require an AI key for the demo, and has no authentication because it is a
local demonstration application.