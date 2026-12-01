import { StrictMode, useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import './styles.css';

const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080';

function App() {
  const [products, setProducts] = useState([]);
  const [pricing, setPricing] = useState([]);
  const [reorder, setReorder] = useState([]);
  const [strategy, setStrategy] = useState('RULE_BASED');
  const [error, setError] = useState('');
  const load = async () => {
    try {
      const [p, pr, r, s] = await Promise.all([
        fetch(`${API_URL}/products`),
        fetch(`${API_URL}/suggestions/pricing`),
        fetch(`${API_URL}/suggestions/reorder`),
        fetch(`${API_URL}/settings/strategy`),
      ]);
      if (![p, pr, r, s].every((response) => response.ok)) throw new Error('Backend request failed');
      setProducts(await p.json()); setPricing(await pr.json()); setReorder(await r.json());
      setStrategy((await s.json()).mode);
      setError('');
    } catch (e) { setError(e.message); }
  };
  useEffect(() => { load(); const timer = setInterval(load, 3000); return () => clearInterval(timer); }, []);
  const decide = async (kind, id, action) => {
    try {
      const response = await fetch(`${API_URL}/suggestions/${kind}/${id}/${action}`, { method: 'POST' });
      if (!response.ok) {
        const body = await response.json().catch(() => ({}));
        throw new Error(body.message || 'Decision failed');
      }
      await load();
    } catch (e) {
      setError(e.message);
    }
  };
  const requestSuggestion = async (id) => {
    const response = await fetch(`${API_URL}/products/${id}/suggestions`, { method: 'POST' });
    if (!response.ok) { const body = await response.json(); setError(body.message || 'Suggestion request failed'); }
    await load();
  };
  const simulateOrder = async (id) => {
    const quantity = Number(window.prompt('Order quantity', '1'));
    if (!Number.isInteger(quantity) || quantity < 1) return;
    const response = await fetch(`${API_URL}/products/${id}/orders`, {
      method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ quantity }),
    });
    if (!response.ok) { const body = await response.json(); setError(body.message || 'Order failed'); }
    await load();
  };
  const changeStrategy = async (mode) => {
    const response = await fetch(`${API_URL}/settings/strategy`, { method: 'PUT', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ mode }) });
    if (response.ok) setStrategy(mode); else setError('Strategy change failed');
  };
  const productName = (id) => products.find((p) => p.id === id)?.name || id;
  return (
    <main className="app-shell">
      <header><div><span className="eyebrow">MERCHANDISING CONSOLE</span><h1>StockPulse</h1><p>Review explainable inventory recommendations before they reach the catalog.</p></div><div className="actions"><select value={strategy} onChange={(event) => changeStrategy(event.target.value)}><option>RULE_BASED</option><option>AI</option></select><button onClick={load}>Refresh</button></div></header>
      {error && <div className="error">{error}</div>}
      <section className="metrics"><div><b>{products.length}</b><span>Products</span></div><div><b>{pricing.length}</b><span>Pricing reviews</span></div><div><b>{reorder.length}</b><span>Reorder reviews</span></div></section>
      <section className="panel product-list"><div className="panel-heading"><h2>Products</h2><span>Order or request review</span></div>{products.map((product) => <div className="product-row" key={product.id}><span><strong>{product.name}</strong><small>{product.id} · stock {product.stockLevel} · velocity {product.demandVelocity}</small><small className="product-price">Current price: <b>${Number(product.currentPrice).toFixed(2)}</b></small></span><div className="actions"><button onClick={() => simulateOrder(product.id)} disabled={product.stockLevel === 0}>Simulate order</button><button onClick={() => requestSuggestion(product.id)}>Request suggestion</button></div></div>)}</section>
      <section className="columns"><Review title="Pricing recommendations" items={pricing} name={productName} kind="pricing" decide={decide} price /><Review title="Reorder recommendations" items={reorder} name={productName} kind="reorder" decide={decide} /></section>
    </main>
  );
}

function Review({ title, items, name, kind, decide, price }) {
  return <section className="panel"><div className="panel-heading"><h2>{title}</h2><span>{items.length} pending</span></div>{items.length === 0 ? <p className="empty">No pending recommendations.</p> : items.map((item) => <article className="card" key={item.id}><div className="card-top"><div><strong>{name(item.productId)}</strong><small><span className="badge">{item.triggerType}</span> · {item.origin}</small></div><span className="confidence">{Math.round(item.confidence * 100)}% confidence</span></div><div className="recommendation">{price ? <><span>${item.currentPrice} → <b>${item.recommendedPrice}</b></span></> : <span>{item.currentStock} in stock → <b>order {item.recommendedQty}</b></span>}</div><p>{item.reasoning}</p><small>Strategy: {item.strategyUsed}{item.fallbackUsed ? ` · AI fallback: ${item.fallbackReason || 'unspecified'}` : ''}</small><div className="actions"><button className="accept" onClick={() => decide(kind, item.id, 'accept')}>Accept</button><button className="reject" onClick={() => decide(kind, item.id, 'reject')}>Reject</button></div></article>)}</section>;
}

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>,
);