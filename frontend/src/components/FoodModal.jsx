import { useEffect, useState } from 'react';
import { api, rupees } from '../api';
import { useAuth } from '../context/AuthContext';

export const Stars = ({ value }) => <span className="stars">{'★'.repeat(Math.round(value))}{'☆'.repeat(5 - Math.round(value))}</span>;

export default function FoodModal({ food, onClose, onChanged }) {
  const { user } = useAuth();
  const [reviews, setReviews] = useState([]);
  const [rating, setRating] = useState(5);
  const [comment, setComment] = useState('');
  const [error, setError] = useState('');

  const load = () => api(`/foods/${food.id}/reviews`).then((r) => {
    setReviews(r);
    const mine = r.find((x) => x.mine);
    if (mine) { setRating(mine.rating); setComment(mine.comment || ''); }
  }).catch(() => {});
  useEffect(() => { load(); }, [food.id]);

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api(`/foods/${food.id}/reviews`, { method: 'POST', body: { rating: Number(rating), comment } });
      await load();
      onChanged?.();
    } catch (err) { setError(err.message); }
  };
  const remove = async () => {
    await api(`/foods/${food.id}/reviews`, { method: 'DELETE' });
    setComment(''); setRating(5);
    await load();
    onChanged?.();
  };
  const hasMine = reviews.some((r) => r.mine);

  return (
    <div className="modal-back" onClick={onClose}>
      <div className="modal card" onClick={(e) => e.stopPropagation()}>
        <button className="icon-btn modal-x" onClick={onClose}>✕</button>
        {food.imageUrl && <img className="modal-img" src={food.imageUrl} alt={food.name} />}
        <h2>{food.name}</h2>
        <p className="muted">{food.description}</p>
        <p><b>{rupees(food.price)}</b> · ⏱ {food.prepTimeMinutes} min · {food.category?.name}</p>
        <h3>Reviews {reviews.length > 0 && <span className="muted">({reviews.length})</span>}</h3>
        {reviews.length === 0 && <p className="muted">No reviews yet.</p>}
        <div className="review-list">
          {reviews.map((r) => (
            <div key={r.id} className="review">
              <b>{r.userName}</b> <Stars value={r.rating} /> <span className="status">Verified purchase</span>
              {r.comment && <div>{r.comment}</div>}
              <small className="muted">{new Date(r.createdAt).toLocaleDateString()}</small>
            </div>
          ))}
        </div>
        {user?.role === 'CUSTOMER' && (
          <form onSubmit={submit} style={{ marginTop: 14 }}>
            <h3>{hasMine ? 'Edit your review' : 'Write a review'}</h3>
            <div className="field">
              <select value={rating} onChange={(e) => setRating(e.target.value)}>
                {[5, 4, 3, 2, 1].map((n) => <option key={n} value={n}>{n} ★</option>)}
              </select>
            </div>
            <div className="field"><textarea rows={2} maxLength={1000} placeholder="Tell others what you liked…" value={comment} onChange={(e) => setComment(e.target.value)} /></div>
            {error && <div className="error">{error}</div>}
            <button className="btn small">{hasMine ? 'Update review' : 'Submit review'}</button>{' '}
            {hasMine && <button type="button" className="btn danger small" onClick={remove}>Delete</button>}
          </form>
        )}
      </div>
    </div>
  );
}
