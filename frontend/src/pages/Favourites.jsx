import { Link } from 'react-router-dom';
import { useShop } from '../context/ShopContext';
import FoodCard from '../components/FoodCard';

export default function Favourites() {
  const { favs } = useShop();
  return (
    <>
      <h1>Your Favourites</h1>
      {favs.length === 0 ? (
        <div className="empty">No favourites yet. <Link to="/menu" style={{ color: 'var(--accent)' }}>Browse the menu</Link> and tap the heart.</div>
      ) : (
        <div className="grid">{favs.map((f) => <FoodCard key={f.id} food={f} />)}</div>
      )}
    </>
  );
}
