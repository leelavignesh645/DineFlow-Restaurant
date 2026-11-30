import { useState } from 'react';
import { motion } from 'framer-motion';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { useShop } from '../context/ShopContext';
import { rupees } from '../api';
import FoodModal, { Stars } from './FoodModal';

export default function FoodCard({ food, onChanged }) {
  const { user } = useAuth();
  const { add, favIds, toggleFav } = useShop();
  const nav = useNavigate();
  const [added, setAdded] = useState(false);
  const [showModal, setShowModal] = useState(false);
  const isFav = favIds.has(food.id);

  const guard = (fn) => async () => {
    if (!user) return nav('/login');
    try { await fn(); } catch (e) { alert(e.message); }
  };

  const onAdd = guard(async () => {
    await add(food.id);
    setAdded(true);
    setTimeout(() => setAdded(false), 1200);
  });

  return (
    <>
      <motion.div className={`card food ${food.available ? '' : 'sold-out'}`} initial={{ opacity: 0, y: 20 }} animate={{ opacity: 1, y: 0 }} whileHover={{ y: -4 }} transition={{ duration: 0.25 }}>
        <div className="food-img" onClick={() => setShowModal(true)} style={{ cursor: 'pointer' }}>
          {food.imageUrl ? <img src={food.imageUrl} alt={food.name} /> : <span>🍽️</span>}
          {user?.role === 'CUSTOMER' && (
            <button className="heart" onClick={(e) => { e.stopPropagation(); guard(() => toggleFav(food.id))(); }} aria-label="Favourite">{isFav ? '❤️' : '🤍'}</button>
          )}
        </div>
        <div className="food-body">
          <h3 style={{ margin: 0, cursor: 'pointer' }} onClick={() => setShowModal(true)}><span className={`veg-mark ${food.veg ? '' : 'non'}`} />{food.name}</h3>
          <div className="muted">
            {food.reviewCount > 0 ? <><Stars value={food.avgRating} /> {food.avgRating} ({food.reviewCount})</> : 'No reviews yet'}
          </div>
          <p className="muted">{food.description}</p>
          <span className="muted">⏱ {food.prepTimeMinutes} min · {food.category?.name}</span>
          <div className="food-foot">
            <span className="price">{rupees(food.price)}</span>
            {food.available ? (
              <button className="btn small" onClick={onAdd}>{added ? '✓ Added' : '+ Add'}</button>
            ) : (
              <span className="muted">Unavailable</span>
            )}
          </div>
        </div>
      </motion.div>
      {showModal && <FoodModal food={food} onClose={() => setShowModal(false)} onChanged={onChanged} />}
    </>
  );
}
