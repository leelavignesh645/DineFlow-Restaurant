import { useEffect, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api, rupees } from '../api';
import { payForOrder } from '../payment';
import { useAuth } from '../context/AuthContext';
import { useShop } from '../context/ShopContext';

export default function Cart() {
  const { user } = useAuth();
  const { items, setQty, remove, refresh } = useShop();
  const nav = useNavigate();
  const [orderType, setOrderType] = useState('DELIVERY');
  const [payment, setPayment] = useState('COD');
  const [address, setAddress] = useState('');
  const [couponInput, setCouponInput] = useState('');
  const [coupon, setCoupon] = useState('');
  const [available, setAvailable] = useState([]);
  const [quote, setQuote] = useState(null);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  useEffect(() => { api('/coupons/available').then(setAvailable).catch(() => {}); }, []);

  // Ask the backend for the real totals whenever the cart, order type or coupon changes.
  useEffect(() => {
    if (items.length === 0) return setQuote(null);
    api('/orders/quote', { method: 'POST', body: { orderType, couponCode: coupon || null } })
      .then(setQuote)
      .catch(() => {});
  }, [items, orderType, coupon]);

  const guard = (fn) => async () => { try { await fn(); } catch (e) { setError(e.message); } };

  const place = async () => {
    setBusy(true);
    setError('');
    try {
      const order = await api('/orders', { method: 'POST', body: { orderType, paymentMethod: payment, address, couponCode: coupon || null } });
      await refresh();
      if (payment === 'RAZORPAY') {
        try {
          await payForOrder(order.id, user);
          nav('/orders', { state: { notice: `Payment received. Order #${order.id} is confirmed!` } });
        } catch (e) {
          nav('/orders', { state: { notice: e.message } });
        }
      } else {
        nav('/orders', { state: { notice: `Order #${order.id} placed!` } });
      }
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  };

  if (items.length === 0) {
    return <div className="empty">Your cart is empty. <Link to="/menu" style={{ color: 'var(--accent)' }}>Browse the menu</Link></div>;
  }

  return (
    <>
      <h1>Your Cart</h1>
      <div className="two-col">
        <div className="card">
          {items.map((i) => (
            <div className="row" key={i.id}>
              {i.imageUrl && <img className="thumb" src={i.imageUrl} alt="" />}
              <div style={{ flex: 1 }}>
                <b><span className={`veg-mark ${i.veg ? '' : 'non'}`} />{i.name}</b>
                <div className="muted">{rupees(i.price)} each</div>
              </div>
              <div className="qty">
                <button onClick={guard(() => (i.quantity > 1 ? setQty(i.id, i.quantity - 1) : remove(i.id)))}>−</button>
                <span>{i.quantity}</span>
                <button onClick={guard(() => setQty(i.id, Math.min(20, i.quantity + 1)))}>+</button>
              </div>
              <b>{rupees(i.price * i.quantity)}</b>
              <button className="icon-btn" onClick={guard(() => remove(i.id))} aria-label="Remove">🗑</button>
            </div>
          ))}
        </div>

        <div className="card">
          <div className="seg">
            <button className={`btn ${orderType === 'DELIVERY' ? '' : 'ghost'}`} onClick={() => setOrderType('DELIVERY')}>🛵 Delivery</button>
            <button className={`btn ${orderType === 'TAKEAWAY' ? '' : 'ghost'}`} onClick={() => setOrderType('TAKEAWAY')}>🥡 Takeaway</button>
          </div>
          {orderType === 'DELIVERY' && (
            <div className="field"><label>Delivery address</label><textarea rows={2} value={address} onChange={(e) => setAddress(e.target.value)} placeholder="House no, street, area, city" /></div>
          )}

          <div className="field">
            <label>Coupon code</label>
            <div style={{ display: 'flex', gap: 8 }}>
              <input value={couponInput} onChange={(e) => setCouponInput(e.target.value.toUpperCase())} placeholder="e.g. WELCOME50" />
              <button className="btn ghost" onClick={() => setCoupon(couponInput.trim())}>Apply</button>
            </div>
            {quote?.couponMessage && <div className={quote.couponCode ? 'success' : 'error'}>{quote.couponMessage}</div>}
            <div className="chips">
              {available.map((c) => (
                <span key={c.id} className="chip" title={c.description} onClick={() => { setCouponInput(c.code); setCoupon(c.code); }}>{c.code}</span>
              ))}
            </div>
          </div>

          {quote && (
            <>
              <div className="sum"><span>Subtotal</span><span>{rupees(quote.subtotal)}</span></div>
              {quote.discount > 0 && <div className="sum success"><span>Discount ({quote.couponCode})</span><span>−{rupees(quote.discount)}</span></div>}
              <div className="sum"><span>Tax (5%)</span><span>{rupees(quote.tax)}</span></div>
              <div className="sum"><span>Delivery</span><span>{quote.deliveryFee > 0 ? rupees(quote.deliveryFee) : 'Free'}</span></div>
              <div className="sum total"><span>Total</span><span>{rupees(quote.total)}</span></div>
            </>
          )}

          <div className="field" style={{ marginTop: 12 }}>
            <label>Payment method</label>
            <select value={payment} onChange={(e) => setPayment(e.target.value)}>
              <option value="COD">Cash on delivery / pickup</option>
              <option value="RAZORPAY">Pay online – TEST MODE (no real money)</option>
            </select>
          </div>
          {error && <div className="error">{error}</div>}
          <button className="btn" style={{ width: '100%' }} onClick={place} disabled={busy}>
            {busy ? 'Please wait…' : payment === 'RAZORPAY' ? 'Place order & pay' : 'Place order'}
          </button>
        </div>
      </div>
    </>
  );
}
