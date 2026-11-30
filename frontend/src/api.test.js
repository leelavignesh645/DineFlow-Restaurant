import { afterEach, describe, expect, it, vi } from 'vitest';
import { api, rupees } from './api';

afterEach(() => {
  vi.restoreAllMocks();
  localStorage.clear();
});

describe('rupees', () => {
  it('formats with the rupee sign and Indian digit grouping', () => {
    expect(rupees(1234567)).toBe('₹12,34,567');
    expect(rupees(49)).toBe('₹49');
  });
  it('treats missing values as zero', () => {
    expect(rupees(null)).toBe('₹0');
  });
});

describe('api', () => {
  it('sends the saved token and returns parsed JSON', async () => {
    localStorage.setItem('df_token', 'abc');
    const fetchMock = vi.fn().mockResolvedValue({ ok: true, status: 200, json: async () => ({ hello: 'world' }) });
    vi.stubGlobal('fetch', fetchMock);

    const data = await api('/foods');

    expect(data).toEqual({ hello: 'world' });
    expect(fetchMock.mock.calls[0][0]).toBe('/api/foods');
    expect(fetchMock.mock.calls[0][1].headers.Authorization).toBe('Bearer abc');
  });

  it('throws the server message on errors', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: false, status: 400, json: async () => ({ message: 'Invalid coupon code' }) }));
    await expect(api('/orders/quote', { method: 'POST', body: {} })).rejects.toThrow('Invalid coupon code');
  });

  it('returns null for 204 responses', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue({ ok: true, status: 204 }));
    expect(await api('/favourites/1', { method: 'DELETE' })).toBeNull();
  });
});
