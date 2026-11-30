import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { motion } from 'framer-motion';
import { api } from '../api';
import FoodCard from '../components/FoodCard';

export default function Home() {
  const [foods, setFoods] = useState([]);
  const [coupons, setCoupons] = useState([]);

  useEffect(() => {
    api('/foods').then((f) => setFoods(f.filter((x) => x.available).slice(0, 6))).catch(() => {});
    api('/coupons/available').then(setCoupons).catch(() => {});
  }, []);

  return (
    <>
      <section className="hero">
        <motion.div initial={{ opacity: 0, x: -30 }} animate={{ opacity: 1, x: 0 }}>
          <h1>Hot, fresh &amp; <em>delivered</em> to your door.</h1>
          <p className="muted">Order your favourite biryani, starters and desserts in a few taps. Pay cash on delivery, track your order live.</p>
          <Link to="/menu" className="btn">Explore the menu</Link>
        </motion.div>
        <motion.div className="hero-art" animate={{ rotate: [0, 6, -6, 0] }} transition={{ repeat: Infinity, duration: 6 }}>🍛</motion.div>
      </section>

      {coupons.length > 0 && (
        <>
          <h2>Today's offers</h2>
          <div className="features">
            {coupons.map((c) => (
              <div key={c.id} className="card">
                <b style={{ color: 'var(--accent)' }}>{c.code}</b>
                <p className="muted" style={{ margin: '6px 0 0' }}>{c.description}</p>
              </div>
            ))}
          </div>
        </>
      )}

      <h2>Popular dishes</h2>
      <div className="grid">{foods.map((f) => <FoodCard key={f.id} food={f} />)}</div>
    </>
  );
}
