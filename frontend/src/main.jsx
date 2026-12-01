import { StrictMode, useEffect, useState } from 'react';
import { createRoot } from 'react-dom/client';
import './styles.css';

function App() {
  const [products, setProducts] = useState([]);
  const [pricing, setPricing] = useState([]);
  const [reorder, setReorder] = useState([]);
  const [error, setError] = useState('');
  const load = async () => {
    try {
      const [p, pr, r] = await Promise.all([
        fetch('http://localhost:8080/products'),
        fetch('http://localhost:8080/suggestions/pricing'),
        fetch('http://localhost:8080/suggestions/reorder'),
      ]);
      if (![p, pr, r].every((response) => response.ok)) throw new Error('Backend request failed');
      setProducts(await p.json()); setPricing(await pr.json()); setReorder(await r.json()); setError('');
    } catch (e) { setError(e.message); }
  };
  useEffect(() => { load(); const timer = setInterval(load, 3000); return () => clearInterval(timer); }, []);
  const decide = async (kind, id, action) => {
    const response = await fetch(`http://localhost:8080/suggestions/${kind}/${id}/${action}`, { method: 'POST' });
    if (!response.ok) { const body = await response.json(); setError(body.message || 'Decision failed'); }
    await load();
  };
  const productName = (id) => products.find((p) => p.id === id)?.name || id;
  return (
    <main className="app-shell">
      <header><div><span className="eyebrow">MERCHANDISING CONSOLE</span><h1>StockPulse</h1><p>Review explainable inventory recommendations before they reach the catalog.</p></div><button onClick={load}>Refresh</button></header>
      {error && <div className="error">{error}</div>}
      <section className="metrics"><div><b>{products.length}</b><span>Products</span></div><div><b>{pricing.length}</b><span>Pricing reviews</span></div><div><b>{reorder.length}</b><span>Reorder reviews</span></div></section>
      <section className="columns"><Review title="Pricing recommendations" items={pricing} name={productName} kind="pricing" decide={decide} price /><Review title="Reorder recommendations" items={reorder} name={productName} kind="reorder" decide={decide} /></section>
    </main>
  );
}

function Review({ title, items, name, kind, decide, price }) {
  return <section className="panel"><div className="panel-heading"><h2>{title}</h2><span>{items.length} pending</span></div>{items.length === 0 ? <p className="empty">No pending recommendations.</p> : items.map((item) => <article className="card" key={item.id}><div className="card-top"><div><strong>{name(item.productId)}</strong><small>{item.triggerType} · {item.origin}</small></div><span className="confidence">{Math.round(item.confidence * 100)}% confidence</span></div><div className="recommendation">{price ? <><span>${item.currentPrice} → <b>${item.recommendedPrice}</b></span></> : <span>{item.currentStock} in stock → <b>order {item.recommendedQty}</b></span>}</div><p>{item.reasoning}</p><small>Strategy: {item.strategyUsed}{item.fallbackUsed ? ' · AI fallback' : ''}</small><div className="actions"><button className="accept" onClick={() => decide(kind, item.id, 'accept')}>Accept</button><button className="reject" onClick={() => decide(kind, item.id, 'reject')}>Reject</button></div></article>)}</section>;
}

createRoot(document.getElementById('root')).render(
  <StrictMode>
    <App />
  </StrictMode>,
);