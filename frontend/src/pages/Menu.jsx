import { useEffect, useState } from 'react';
import { api } from '../api';
import FoodCard from '../components/FoodCard';

export default function Menu() {
  const [foods, setFoods] = useState([]);
  const [categories, setCategories] = useState([]);
  const [q, setQ] = useState('');
  const [veg, setVeg] = useState('');
  const [sort, setSort] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [loading, setLoading] = useState(true);
  const [reload, setReload] = useState(0);

  useEffect(() => { api('/categories').then(setCategories).catch(() => {}); }, []);

  useEffect(() => {
    const params = new URLSearchParams();
    if (q.trim()) params.set('q', q.trim());
    if (veg) params.set('veg', veg);
    if (sort) params.set('sort', sort);
    if (categoryId) params.set('categoryId', categoryId);
    const t = setTimeout(() => {
      setLoading(true);
      api('/foods?' + params).then(setFoods).catch(() => setFoods([])).finally(() => setLoading(false));
    }, 250); // debounce typing
    return () => clearTimeout(t);
  }, [q, veg, sort, categoryId, reload]);

  return (
    <>
      <h1>Our Menu</h1>
      <div className="filters">
        <input placeholder="Search dishes…" value={q} onChange={(e) => setQ(e.target.value)} />
        <select value={veg} onChange={(e) => setVeg(e.target.value)}>
          <option value="">Veg &amp; Non-veg</option>
          <option value="true">Vegetarian only</option>
          <option value="false">Non-vegetarian only</option>
        </select>
        <select value={sort} onChange={(e) => setSort(e.target.value)}>
          <option value="">Sort: Name</option>
          <option value="price_asc">Price: low to high</option>
          <option value="price_desc">Price: high to low</option>
        </select>
      </div>
      <div className="chips">
        <span className={`chip ${categoryId === '' ? 'on' : ''}`} onClick={() => setCategoryId('')}>All</span>
        {categories.map((c) => (
          <span key={c.id} className={`chip ${categoryId === String(c.id) ? 'on' : ''}`} onClick={() => setCategoryId(String(c.id))}>{c.name}</span>
        ))}
      </div>
      {loading ? <p className="muted">Loading…</p> : foods.length === 0 ? (
        <div className="empty">No dishes found. Try another search.</div>
      ) : (
        <div className="grid">{foods.map((f) => <FoodCard key={f.id} food={f} onChanged={() => setReload((n) => n + 1)} />)}</div>
      )}
    </>
  );
}
