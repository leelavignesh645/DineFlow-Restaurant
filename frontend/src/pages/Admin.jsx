import { useEffect, useState } from 'react';
import { api, download, rupees, upload } from '../api';
import { useAuth } from '../context/AuthContext';

const label = (s) => s.replaceAll('_', ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase());
const ALL_STATUS = ['PLACED', 'CONFIRMED', 'PREPARING', 'READY_FOR_PICKUP', 'OUT_FOR_DELIVERY', 'DELIVERED', 'CANCELLED'];

export default function Admin() {
  const { user } = useAuth();
  const [tab, setTab] = useState('dashboard');
  const tabs = ['dashboard', 'orders', 'foods', 'inventory', 'coupons', 'customers', 'reports', ...(user.role === 'SUPER_ADMIN' ? ['admins'] : [])];
  return (
    <>
      <h1>{user.role === 'SUPER_ADMIN' ? 'Super Admin' : 'Admin'} Panel</h1>
      <div className="tabs">
        {tabs.map((t) => (
          <button key={t} className={`btn ${tab === t ? '' : 'ghost'} small`} onClick={() => setTab(t)}>{label(t)}</button>
        ))}
      </div>
      {tab === 'dashboard' && <Dashboard />}
      {tab === 'orders' && <OrdersTab />}
      {tab === 'foods' && <FoodsTab />}
      {tab === 'inventory' && <InventoryTab />}
      {tab === 'coupons' && <CouponsTab />}
      {tab === 'reports' && <ReportsTab />}
      {tab === 'customers' && <CustomersTab />}
      {tab === 'admins' && <AdminsTab />}
    </>
  );
}

function Dashboard() {
  const [d, setD] = useState(null);
  useEffect(() => { api('/admin/dashboard').then(setD).catch(() => {}); }, []);
  if (!d) return <p className="muted">Loading…</p>;
  const max = Math.max(1, ...d.last7.map((x) => Number(x.total)));
  const stats = [
    ['Revenue (delivered)', rupees(d.revenue)], ["Today's sales", rupees(d.todaySales)], ['Total orders', d.totalOrders],
    ['Pending', d.pending], ['Completed', d.completed], ['Cancelled', d.cancelled], ['Customers', d.customers],
  ];
  return (
    <>
      <div className="stats">
        {stats.map(([k, v]) => <div key={k} className="card stat"><span className="muted">{k}</span><b>{v}</b></div>)}
      </div>
      <div className="two-col">
        <div className="card">
          <h3>Last 7 days sales</h3>
          <div className="bars">
            {d.last7.map((x) => (
              <div key={x.date} className="bar" title={rupees(x.total)}>
                <div style={{ height: `${(Number(x.total) / max) * 100}%` }} />
                {x.date.slice(5)}
              </div>
            ))}
          </div>
        </div>
        <div className="card">
          <h3>Popular dishes</h3>
          {d.popular.length === 0 && <p className="muted">No orders yet.</p>}
          {d.popular.map((p) => <div className="sum" key={p.name}><span>{p.name}</span><b>{p.qty}</b></div>)}
        </div>
      </div>
    </>
  );
}

function OrdersTab() {
  const [orders, setOrders] = useState([]);
  const [status, setStatus] = useState('');
  const [error, setError] = useState('');
  const load = () => api('/admin/orders' + (status ? `?status=${status}` : '')).then(setOrders).catch((e) => setError(e.message));
  useEffect(() => { load(); }, [status]);

  const change = async (id, s) => {
    setError('');
    try { await api(`/admin/orders/${id}/status`, { method: 'PUT', body: { status: s } }); load(); } catch (e) { setError(e.message); }
  };

  return (
    <>
      <div style={{ maxWidth: 240, marginBottom: 12 }}>
        <select value={status} onChange={(e) => setStatus(e.target.value)}>
          <option value="">All statuses</option>
          {ALL_STATUS.map((s) => <option key={s} value={s}>{label(s)}</option>)}
        </select>
      </div>
      {error && <div className="error">{error}</div>}
      {orders.length === 0 && <div className="empty">No orders.</div>}
      {orders.map((o) => (
        <div className="card" key={o.id} style={{ marginBottom: 12 }}>
          <div className="row" style={{ borderBottom: 'none' }}>
            <div>
              <b>#{o.id} · {o.customerName}</b> <span className={`status ${o.status}`}>{label(o.status)}</span>
              <div className="muted">{new Date(o.createdAt).toLocaleString()} · {o.orderType} · {rupees(o.total)} · {o.paymentMethod} ({o.paymentStatus === 'PAID' ? 'paid' : 'unpaid'})</div>
              <div className="muted">{o.items.map((i) => `${i.quantity}× ${i.foodName}`).join(', ')}</div>
              {o.address && <div className="muted">📍 {o.address}</div>}
            </div>
            <select style={{ width: 190 }} value={o.status} onChange={(e) => change(o.id, e.target.value)}>
              {ALL_STATUS.map((s) => <option key={s} value={s}>{label(s)}</option>)}
            </select>
          </div>
        </div>
      ))}
    </>
  );
}

const EMPTY_FOOD = { name: '', description: '', price: '', imageUrl: '', veg: true, available: true, prepTimeMinutes: 15, categoryId: '' };

function FoodsTab() {
  const [foods, setFoods] = useState([]);
  const [cats, setCats] = useState([]);
  const [form, setForm] = useState(EMPTY_FOOD);
  const [editId, setEditId] = useState(null);
  const [newCat, setNewCat] = useState('');
  const [error, setError] = useState('');

  const load = () => {
    api('/admin/foods').then(setFoods).catch(() => {});
    api('/categories').then(setCats).catch(() => {});
  };
  useEffect(load, []);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value });
  const [uploading, setUploading] = useState(false);
  const onFile = async (e) => {
    const file = e.target.files[0];
    if (!file) return;
    setUploading(true);
    setError('');
    try {
      const r = await upload(file);
      setForm((f) => ({ ...f, imageUrl: r.url }));
    } catch (err) { setError(err.message); } finally { setUploading(false); e.target.value = ''; }
  };

  const save = async (e) => {
    e.preventDefault();
    setError('');
    const body = { ...form, price: Number(form.price), prepTimeMinutes: Number(form.prepTimeMinutes), categoryId: Number(form.categoryId) };
    try {
      await api(editId ? `/admin/foods/${editId}` : '/admin/foods', { method: editId ? 'PUT' : 'POST', body });
      setForm(EMPTY_FOOD);
      setEditId(null);
      load();
    } catch (err) { setError(err.message); }
  };

  const edit = (f) => {
    setEditId(f.id);
    setForm({ name: f.name, description: f.description || '', price: f.price, imageUrl: f.imageUrl || '', veg: f.veg, available: f.available, prepTimeMinutes: f.prepTimeMinutes, categoryId: f.category.id });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };
  const remove = async (id) => { if (confirm('Delete this dish?')) { await api(`/admin/foods/${id}`, { method: 'DELETE' }); load(); } };
  const addCat = async () => {
    if (!newCat.trim()) return;
    try { await api('/admin/categories', { method: 'POST', body: { name: newCat } }); setNewCat(''); load(); } catch (e) { setError(e.message); }
  };

  return (
    <>
      <form className="card" onSubmit={save} style={{ marginBottom: 18 }}>
        <h3>{editId ? 'Edit dish' : 'Add a dish'}</h3>
        <div className="form-grid">
          <input required placeholder="Name" value={form.name} onChange={set('name')} />
          <input required type="number" min="0" step="0.01" placeholder="Price (₹)" value={form.price} onChange={set('price')} />
          <select required value={form.categoryId} onChange={set('categoryId')}>
            <option value="">Category…</option>
            {cats.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
          <input type="number" min="1" placeholder="Prep time (min)" value={form.prepTimeMinutes} onChange={set('prepTimeMinutes')} />
          <div>
            <input type="file" accept="image/png,image/jpeg,image/webp,image/gif" onChange={onFile} />
            <small className="muted">{uploading ? 'Uploading…' : 'Upload a photo (max 5 MB) or paste a link below'}</small>
          </div>
          <input placeholder="Image URL (optional)" value={form.imageUrl} onChange={set('imageUrl')} />
          {form.imageUrl && <img className="thumb" style={{ width: 80, height: 80 }} src={form.imageUrl} alt="preview" />}
          <input placeholder="Description" value={form.description} onChange={set('description')} />
        </div>
        <label style={{ marginRight: 16 }}><input type="checkbox" style={{ width: 'auto' }} checked={form.veg} onChange={set('veg')} /> Vegetarian</label>
        <label><input type="checkbox" style={{ width: 'auto' }} checked={form.available} onChange={set('available')} /> Available</label>
        {error && <div className="error">{error}</div>}
        <div style={{ marginTop: 12, display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <button className="btn">{editId ? 'Update' : 'Add dish'}</button>
          {editId && <button type="button" className="btn ghost" onClick={() => { setEditId(null); setForm(EMPTY_FOOD); }}>Cancel</button>}
          <span style={{ flex: 1 }} />
          <input style={{ width: 180 }} placeholder="New category" value={newCat} onChange={(e) => setNewCat(e.target.value)} />
          <button type="button" className="btn ghost" onClick={addCat}>Add category</button>
        </div>
      </form>

      <div className="card" style={{ overflowX: 'auto' }}>
        <table>
          <thead><tr><th>Photo</th><th>Name</th><th>Category</th><th>Price</th><th>Type</th><th>Status</th><th /></tr></thead>
          <tbody>
            {foods.map((f) => (
              <tr key={f.id}>
                <td>{f.imageUrl ? <img className="thumb" src={f.imageUrl} alt="" /> : '🍽️'}</td>
                <td>{f.name}</td><td>{f.category.name}</td><td>{rupees(f.price)}</td>
                <td>{f.veg ? 'Veg' : 'Non-veg'}</td><td>{f.available ? 'Available' : 'Unavailable'}</td>
                <td style={{ whiteSpace: 'nowrap' }}>
                  <button className="btn ghost small" onClick={() => edit(f)}>Edit</button>{' '}
                  <button className="btn danger small" onClick={() => remove(f.id)}>Delete</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}

const EMPTY_COUPON = { code: '', description: '', discountType: 'PERCENT', discountValue: '', minOrder: '', maxDiscount: '', expiresAt: '', usageLimit: '', firstOrderOnly: false };

function CouponsTab() {
  const [coupons, setCoupons] = useState([]);
  const [form, setForm] = useState(EMPTY_COUPON);
  const [error, setError] = useState('');
  const load = () => api('/admin/coupons').then(setCoupons).catch(() => {});
  useEffect(() => { load(); }, []);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value });

  const save = async (e) => {
    e.preventDefault();
    setError('');
    const num = (v) => (v === '' ? null : Number(v));
    try {
      await api('/admin/coupons', { method: 'POST', body: { ...form, discountValue: Number(form.discountValue), minOrder: num(form.minOrder), maxDiscount: num(form.maxDiscount), usageLimit: num(form.usageLimit), expiresAt: form.expiresAt || null } });
      setForm(EMPTY_COUPON);
      load();
    } catch (err) { setError(err.message); }
  };
  const toggle = async (id) => { await api(`/admin/coupons/${id}/toggle`, { method: 'PUT' }); load(); };

  return (
    <>
      <form className="card" onSubmit={save} style={{ marginBottom: 18 }}>
        <h3>Create coupon</h3>
        <div className="form-grid">
          <input required placeholder="CODE" value={form.code} onChange={set('code')} />
          <input placeholder="Description" value={form.description} onChange={set('description')} />
          <select value={form.discountType} onChange={set('discountType')}><option value="PERCENT">Percentage</option><option value="FIXED">Fixed amount</option></select>
          <input required type="number" min="0" step="0.01" placeholder="Discount value" value={form.discountValue} onChange={set('discountValue')} />
          <input type="number" min="0" placeholder="Min order (₹)" value={form.minOrder} onChange={set('minOrder')} />
          <input type="number" min="0" placeholder="Max discount (₹)" value={form.maxDiscount} onChange={set('maxDiscount')} />
          <input type="date" value={form.expiresAt} onChange={set('expiresAt')} />
          <input type="number" min="1" placeholder="Usage limit" value={form.usageLimit} onChange={set('usageLimit')} />
        </div>
        <label><input type="checkbox" style={{ width: 'auto' }} checked={form.firstOrderOnly} onChange={set('firstOrderOnly')} /> First order only</label>
        {error && <div className="error">{error}</div>}
        <div style={{ marginTop: 12 }}><button className="btn">Create coupon</button></div>
      </form>
      <div className="card" style={{ overflowX: 'auto' }}>
        <table>
          <thead><tr><th>Code</th><th>Discount</th><th>Min</th><th>Expires</th><th>Used</th><th>Status</th><th /></tr></thead>
          <tbody>
            {coupons.map((c) => (
              <tr key={c.id}>
                <td><b>{c.code}</b></td>
                <td>{c.discountType === 'PERCENT' ? `${c.discountValue}%` : rupees(c.discountValue)}</td>
                <td>{rupees(c.minOrder)}</td><td>{c.expiresAt || '—'}</td>
                <td>{c.usedCount}{c.usageLimit ? ` / ${c.usageLimit}` : ''}</td>
                <td>{c.active ? 'Active' : 'Inactive'}</td>
                <td><button className="btn ghost small" onClick={() => toggle(c.id)}>{c.active ? 'Deactivate' : 'Activate'}</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}

function CustomersTab() {
  const [list, setList] = useState([]);
  const [q, setQ] = useState('');
  const load = () => api('/admin/customers').then(setList).catch(() => {});
  useEffect(() => { load(); }, []);
  const toggle = async (id) => { await api(`/admin/customers/${id}/block`, { method: 'PUT' }); load(); };
  const shown = list.filter((u) => (u.name + u.email).toLowerCase().includes(q.toLowerCase()));
  return (
    <>
      <div style={{ maxWidth: 300, marginBottom: 12 }}><input placeholder="Search customers…" value={q} onChange={(e) => setQ(e.target.value)} /></div>
      <div className="card" style={{ overflowX: 'auto' }}>
        <table>
          <thead><tr><th>Name</th><th>Email</th><th>Joined</th><th>Status</th><th /></tr></thead>
          <tbody>
            {shown.map((u) => (
              <tr key={u.id}>
                <td>{u.name}</td><td>{u.email}</td><td>{new Date(u.createdAt).toLocaleDateString()}</td>
                <td>{u.blocked ? 'Blocked' : 'Active'}</td>
                <td><button className={`btn small ${u.blocked ? '' : 'danger'}`} onClick={() => toggle(u.id)}>{u.blocked ? 'Unblock' : 'Block'}</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  );
}

function AdminsTab() {
  const [list, setList] = useState([]);
  const [form, setForm] = useState({ name: '', email: '', password: '' });
  const [error, setError] = useState('');
  const load = () => api('/super/admins').then(setList).catch(() => {});
  useEffect(() => { load(); }, []);
  const create = async (e) => {
    e.preventDefault();
    setError('');
    try { await api('/super/admins', { method: 'POST', body: form }); setForm({ name: '', email: '', password: '' }); load(); } catch (err) { setError(err.message); }
  };
  const remove = async (id) => { if (confirm('Delete this admin?')) { await api(`/super/admins/${id}`, { method: 'DELETE' }); load(); } };
  return (
    <>
      <form className="card" onSubmit={create} style={{ marginBottom: 18 }}>
        <h3>Create admin account</h3>
        <div className="form-grid">
          <input required placeholder="Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          <input required type="email" placeholder="Email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          <input required minLength={6} type="password" placeholder="Password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
        </div>
        {error && <div className="error">{error}</div>}
        <button className="btn">Create admin</button>
      </form>
      <div className="card">
        {list.map((a) => (
          <div className="row" key={a.id}><span><b>{a.name}</b> <span className="muted">{a.email}</span></span><button className="btn danger small" onClick={() => remove(a.id)}>Delete</button></div>
        ))}
        {list.length === 0 && <p className="muted">No admins yet.</p>}
      </div>
    </>
  );
}

const REASONS = ['RESTOCK', 'USAGE', 'WASTAGE', 'ADJUSTMENT'];

function InventoryTab() {
  const [items, setItems] = useState([]);
  const [form, setForm] = useState({ name: '', unit: 'kg', quantity: '', lowStockThreshold: '' });
  const [adjust, setAdjust] = useState(null); // { id, name }
  const [adj, setAdj] = useState({ change: '', reason: 'RESTOCK', note: '' });
  const [history, setHistory] = useState(null); // { name, rows }
  const [error, setError] = useState('');

  const load = () => api('/admin/inventory').then(setItems).catch((e) => setError(e.message));
  useEffect(() => { load(); }, []);

  const create = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api('/admin/inventory', { method: 'POST', body: { ...form, quantity: Number(form.quantity), lowStockThreshold: Number(form.lowStockThreshold) } });
      setForm({ name: '', unit: 'kg', quantity: '', lowStockThreshold: '' });
      load();
    } catch (err) { setError(err.message); }
  };

  const doAdjust = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api(`/admin/inventory/${adjust.id}/adjust`, { method: 'POST', body: { ...adj, change: Number(adj.change) } });
      setAdjust(null);
      setAdj({ change: '', reason: 'RESTOCK', note: '' });
      load();
    } catch (err) { setError(err.message); }
  };

  const showHistory = async (i) => setHistory({ name: i.name, rows: await api(`/admin/inventory/${i.id}/transactions`) });
  const remove = async (i) => { if (confirm(`Delete ${i.name}?`)) { await api(`/admin/inventory/${i.id}`, { method: 'DELETE' }); load(); } };
  const low = items.filter((i) => i.lowStock);

  return (
    <>
      {low.length > 0 && <div className="banner">⚠️ Low stock: {low.map((i) => i.name).join(', ')}</div>}
      <form className="card" onSubmit={create} style={{ marginBottom: 18 }}>
        <h3>Add ingredient</h3>
        <div className="form-grid">
          <input required placeholder="Name (e.g. Basmati rice)" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          <input required placeholder="Unit (kg, litre, pcs)" value={form.unit} onChange={(e) => setForm({ ...form, unit: e.target.value })} />
          <input required type="number" min="0" step="0.001" placeholder="Opening stock" value={form.quantity} onChange={(e) => setForm({ ...form, quantity: e.target.value })} />
          <input required type="number" min="0" step="0.001" placeholder="Alert when at or below" value={form.lowStockThreshold} onChange={(e) => setForm({ ...form, lowStockThreshold: e.target.value })} />
        </div>
        {error && <div className="error">{error}</div>}
        <button className="btn">Add</button>
      </form>

      {adjust && (
        <form className="card" onSubmit={doAdjust} style={{ marginBottom: 18 }}>
          <h3>Update stock: {adjust.name}</h3>
          <div className="form-grid">
            <input required type="number" step="0.001" placeholder="Change (+ add, − use)" value={adj.change} onChange={(e) => setAdj({ ...adj, change: e.target.value })} />
            <select value={adj.reason} onChange={(e) => setAdj({ ...adj, reason: e.target.value })}>{REASONS.map((r) => <option key={r}>{r}</option>)}</select>
            <input placeholder="Note (optional)" value={adj.note} onChange={(e) => setAdj({ ...adj, note: e.target.value })} />
          </div>
          <button className="btn">Save</button> <button type="button" className="btn ghost" onClick={() => setAdjust(null)}>Cancel</button>
        </form>
      )}

      <div className="card" style={{ overflowX: 'auto' }}>
        <table>
          <thead><tr><th>Item</th><th>In stock</th><th>Alert at</th><th>Status</th><th /></tr></thead>
          <tbody>
            {items.map((i) => (
              <tr key={i.id}>
                <td>{i.name}</td><td>{Number(i.quantity)} {i.unit}</td><td>{Number(i.lowStockThreshold)} {i.unit}</td>
                <td>{i.lowStock ? <span className="status CANCELLED">Low</span> : <span className="status DELIVERED">OK</span>}</td>
                <td style={{ whiteSpace: 'nowrap' }}>
                  <button className="btn small" onClick={() => setAdjust({ id: i.id, name: i.name })}>Update stock</button>{' '}
                  <button className="btn ghost small" onClick={() => showHistory(i)}>History</button>{' '}
                  <button className="btn danger small" onClick={() => remove(i)}>Delete</button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {history && (
        <div className="card" style={{ marginTop: 18 }}>
          <h3>History: {history.name} <button className="btn ghost small" onClick={() => setHistory(null)}>Close</button></h3>
          {history.rows.length === 0 && <p className="muted">No movements yet.</p>}
          {history.rows.map((t) => (
            <div className="row" key={t.id}>
              <span>{Number(t.quantityChange) > 0 ? '＋' : ''}{Number(t.quantityChange)} · {t.reason} {t.note && <span className="muted">({t.note})</span>}</span>
              <span className="muted">{t.createdBy} · {new Date(t.createdAt).toLocaleString()}</span>
            </div>
          ))}
        </div>
      )}
    </>
  );
}

const REPORT_TYPES = [
  ['sales', 'Sales / revenue'], ['orders', 'Orders'], ['customers', 'Customers'],
  ['best-sellers', 'Best-selling dishes'], ['inventory', 'Inventory'],
];
const today = () => new Date().toISOString().slice(0, 10);
const daysAgo = (n) => new Date(Date.now() - n * 86400000).toISOString().slice(0, 10);

function ReportsTab() {
  const [type, setType] = useState('sales');
  const [period, setPeriod] = useState('daily');
  const [from, setFrom] = useState(daysAgo(29));
  const [to, setTo] = useState(today());
  const [table, setTable] = useState(null);
  const [error, setError] = useState('');

  const query = (format) => `/admin/reports/${type}?period=${period}&from=${from}&to=${to}&format=${format}`;
  const preview = async () => { setError(''); try { setTable(await api(query('json'))); } catch (e) { setError(e.message); } };
  const save = async (format) => { setError(''); try { await download(query(format), `report-${type}.${format}`); } catch (e) { setError(e.message); } };

  return (
    <>
      <div className="card" style={{ marginBottom: 18 }}>
        <div className="form-grid">
          <select value={type} onChange={(e) => { setType(e.target.value); setTable(null); }}>{REPORT_TYPES.map(([v, l]) => <option key={v} value={v}>{l}</option>)}</select>
          {type === 'sales' && (
            <select value={period} onChange={(e) => setPeriod(e.target.value)}>
              <option value="daily">Daily</option><option value="weekly">Weekly</option><option value="monthly">Monthly</option>
            </select>
          )}
          {(type === 'sales' || type === 'orders') && <>
            <input type="date" value={from} onChange={(e) => setFrom(e.target.value)} />
            <input type="date" value={to} onChange={(e) => setTo(e.target.value)} />
          </>}
        </div>
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <button className="btn" onClick={preview}>Preview</button>
          <button className="btn ghost" onClick={() => save('xlsx')}>⬇ Excel</button>
          <button className="btn ghost" onClick={() => save('pdf')}>⬇ PDF</button>
        </div>
        {error && <div className="error">{error}</div>}
      </div>
      {table && (
        <div className="card" style={{ overflowX: 'auto' }}>
          <h3>{table.title}</h3>
          <table>
            <thead><tr>{table.headers.map((h) => <th key={h}>{h}</th>)}</tr></thead>
            <tbody>{table.rows.map((r, i) => <tr key={i}>{r.map((c, j) => <td key={j}>{String(c)}</td>)}</tr>)}</tbody>
          </table>
          {table.rows.length === 0 && <p className="muted">No data for this selection.</p>}
        </div>
      )}
    </>
  );
}
