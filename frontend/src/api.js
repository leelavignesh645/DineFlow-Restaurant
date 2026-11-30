// Tiny fetch wrapper: adds the JWT, parses JSON, and throws Error(message) on failures.
export async function api(path, { method = 'GET', body } = {}) {
  const headers = { 'Content-Type': 'application/json' };
  const token = localStorage.getItem('df_token');
  if (token) headers.Authorization = `Bearer ${token}`;

  const res = await fetch('/api' + path, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });
  const data = res.status === 204 ? null : await res.json().catch(() => null);
  if (!res.ok) throw new Error(data?.message || `Request failed (${res.status})`);
  return data;
}

// Downloads a file (PDF invoice, Excel/PDF report) while sending the login token.
export async function download(path, filename) {
  const token = localStorage.getItem('df_token');
  const res = await fetch('/api' + path, { headers: token ? { Authorization: `Bearer ${token}` } : {} });
  if (!res.ok) {
    const data = await res.json().catch(() => null);
    throw new Error(data?.message || 'Download failed');
  }
  const url = URL.createObjectURL(await res.blob());
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  a.click();
  URL.revokeObjectURL(url);
}

// Uploads a dish photo (admin). Returns { url }.
export async function upload(file) {
  const token = localStorage.getItem('df_token');
  const form = new FormData();
  form.append('file', file);
  const res = await fetch('/api/admin/images', {
    method: 'POST',
    headers: token ? { Authorization: `Bearer ${token}` } : {}, // no Content-Type: the browser sets the multipart boundary
    body: form,
  });
  const data = await res.json().catch(() => null);
  if (!res.ok) throw new Error(data?.message || 'Upload failed');
  return data;
}

const loaded = {};
// Loads an external script once (Razorpay checkout, Google sign-in).
export function loadScript(src) {
  if (!loaded[src]) {
    loaded[src] = new Promise((resolve, reject) => {
      const s = document.createElement('script');
      s.src = src;
      s.async = true;
      s.onload = resolve;
      s.onerror = () => { delete loaded[src]; reject(new Error('Could not load ' + src)); };
      document.body.appendChild(s);
    });
  }
  return loaded[src];
}

export const rupees = (n) => '₹' + Number(n ?? 0).toLocaleString('en-IN', { maximumFractionDigits: 2 });
