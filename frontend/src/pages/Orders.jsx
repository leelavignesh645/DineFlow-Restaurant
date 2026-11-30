import { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { api, download, rupees } from '../api';
import { payForOrder } from '../payment';
import { useAuth } from '../context/AuthContext';

const FLOW = {
  DELIVERY: ['PLACED', 'CONFIRMED', 'PREPARING', 'OUT_FOR_DELIVERY', 'DELIVERED'],
  TAKEAWAY: ['PLACED', 'CONFIRMED', 'PREPARING', 'READY_FOR_PICKUP', 'DELIVERED'],
};
const label = (s) => s.replaceAll('_', ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase());

export default function Orders() {
  const { user } = useAuth();
  const location = useLocation();
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState(location.state?.notice || '');

  const load = () => api('/orders').then(setOrders).catch((e) => setError(e.message)).finally(() => setLoading(false));

  useEffect(() => {
    load();
    const t = setInterval(load, 15000); // simple live tracking: refresh every 15s
    return () => clearInterval(t);
  }, []);

  const run = async (fn) => { setError(''); try { await fn(); await load(); } catch (e) { setError(e.message); } };
  const cancel = (id) => confirm('Cancel this order?') && run(() => api(`/orders/${id}/cancel`, { method: 'POST' }));
  const pay = (id) => run(async () => { await payForOrder(id, user); setNotice(`Payment received. Order #${id} is confirmed!`); });
  const invoice = (id) => run(() => download(`/orders/${id}/invoice`, `invoice-${id}.pdf`));

  if (loading) return <p className="muted">Loading…</p>;
  if (orders.length === 0) return <div className="empty">No orders yet. <Link to="/menu" style={{ color: 'var(--accent)' }}>Order something tasty</Link></div>;

  return (
    <>
      <h1>My Orders</h1>
      {notice && <div className="banner">{notice}</div>}
      {error && <div className="error">{error}</div>}
      {orders.map((o) => {
        const flow = FLOW[o.orderType];
        const idx = flow.indexOf(o.status);
        const waiting = o.awaitingPayment && o.status !== 'CANCELLED';
        return (
          <div className="card" key={o.id} style={{ marginBottom: 16 }}>
            <div className="row" style={{ borderBottom: 'none' }}>
              <div>
                <b>Order #{o.id}</b>{' '}
                {waiting ? <span className="status CANCELLED">Awaiting payment</span> : <span className={`status ${o.status}`}>{label(o.status)}</span>}
                <div className="muted">
                  {new Date(o.createdAt).toLocaleString()} · {o.orderType === 'DELIVERY' ? 'Delivery' : 'Takeaway'} ·{' '}
                  {o.paymentMethod === 'COD' ? 'Cash on delivery' : 'Online payment'} ({o.paymentStatus === 'PAID' ? 'paid' : 'unpaid'})
                </div>
              </div>
              <b>{rupees(o.total)}</b>
            </div>
            {o.status !== 'CANCELLED' && !waiting && (
              <div className="steps">
                {flow.map((s, i) => <div key={s} className={`step ${i <= idx ? 'done' : ''}`}><i />{label(s)}</div>)}
              </div>
            )}
            <div className="muted">{o.items.map((i) => `${i.quantity}× ${i.foodName}`).join(', ')}</div>
            {o.address && <div className="muted">📍 {o.address}</div>}
            <div style={{ marginTop: 10, display: 'flex', gap: 8, flexWrap: 'wrap' }}>
              {waiting && o.status === 'PLACED' && <button className="btn small" onClick={() => pay(o.id)}>💳 Pay now</button>}
              {!waiting && o.status !== 'CANCELLED' && <button className="btn ghost small" onClick={() => invoice(o.id)}>⬇ Invoice (PDF)</button>}
              {['PLACED', 'CONFIRMED'].includes(o.status) && !(o.paymentMethod === 'RAZORPAY' && o.paymentStatus === 'PAID') && (
                <button className="btn danger small" onClick={() => cancel(o.id)}>Cancel order</button>
              )}
            </div>
          </div>
        );
      })}
    </>
  );
}
