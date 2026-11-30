import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import { api } from '../api';
import { useAuth } from './AuthContext';

const Ctx = createContext(null);
export const useShop = () => useContext(Ctx);

// Holds the cart and favourites of the logged-in customer.
export function ShopProvider({ children }) {
  const { user } = useAuth();
  const [items, setItems] = useState([]);
  const [favs, setFavs] = useState([]);

  const refresh = useCallback(async () => {
    if (!user) {
      setItems([]);
      setFavs([]);
      return;
    }
    const [c, f] = await Promise.all([api('/cart'), api('/favourites')]);
    setItems(c);
    setFavs(f);
  }, [user]);

  useEffect(() => {
    refresh().catch(() => {});
  }, [refresh]);

  const add = async (foodId, quantity = 1) => {
    setItems(await api('/cart/items', { method: 'POST', body: { foodId, quantity } }));
  };
  const setQty = async (id, quantity) => {
    setItems(await api(`/cart/items/${id}`, { method: 'PUT', body: { quantity } }));
  };
  const remove = async (id) => {
    setItems(await api(`/cart/items/${id}`, { method: 'DELETE' }));
  };
  const toggleFav = async (foodId) => {
    const isFav = favs.some((f) => f.id === foodId);
    await api(`/favourites/${foodId}`, { method: isFav ? 'DELETE' : 'POST' });
    setFavs(await api('/favourites'));
  };

  const favIds = new Set(favs.map((f) => f.id));
  const count = items.reduce((n, i) => n + i.quantity, 0);

  return (
    <Ctx.Provider value={{ items, favs, favIds, count, add, setQty, remove, toggleFav, refresh }}>
      {children}
    </Ctx.Provider>
  );
}
