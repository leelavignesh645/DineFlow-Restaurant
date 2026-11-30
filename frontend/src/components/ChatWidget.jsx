import { useEffect, useRef, useState } from 'react';
import { api } from '../api';

const SUGGESTIONS = ['Recommend something vegetarian', 'Any offers today?', 'Dishes under 250', "Where's my order?"];

export default function ChatWidget() {
  const [open, setOpen] = useState(false);
  const [msgs, setMsgs] = useState([{ role: 'assistant', content: "Hi! I'm the DineFlow assistant. Ask me about dishes, offers or your order." }]);
  const [text, setText] = useState('');
  const [busy, setBusy] = useState(false);
  const [basic, setBasic] = useState(false);
  const end = useRef(null);

  useEffect(() => { end.current?.scrollIntoView({ behavior: 'smooth' }); }, [msgs, open]);

  const send = async (message) => {
    const m = (message ?? text).trim();
    if (!m || busy) return;
    const history = msgs.slice(1);
    setMsgs((x) => [...x, { role: 'user', content: m }]);
    setText('');
    setBusy(true);
    try {
      const res = await api('/ai/chat', { method: 'POST', body: { message: m, history } });
      setBasic(res.mode === 'basic');
      setMsgs((x) => [...x, { role: 'assistant', content: res.reply }]);
    } catch (e) {
      setMsgs((x) => [...x, { role: 'assistant', content: '⚠️ ' + e.message }]);
    } finally {
      setBusy(false);
    }
  };

  return (
    <>
      {open && (
        <div className="chat card">
          <div className="chat-head"><b>🍽️ DineFlow Assistant</b><button className="icon-btn" onClick={() => setOpen(false)}>✕</button></div>
          <div className="chat-body">
            {msgs.map((m, i) => <div key={i} className={`bubble ${m.role}`}>{m.content}</div>)}
            {busy && <div className="bubble assistant">Typing…</div>}
            <div ref={end} />
          </div>
          {msgs.length === 1 && (
            <div className="chips" style={{ padding: '0 10px' }}>
              {SUGGESTIONS.map((s) => <span key={s} className="chip" onClick={() => send(s)}>{s}</span>)}
            </div>
          )}
          {basic && <div className="muted" style={{ padding: '0 12px', fontSize: '0.75rem' }}>Basic mode – add an AI API key on the server for smarter answers.</div>}
          <form className="chat-input" onSubmit={(e) => { e.preventDefault(); send(); }}>
            <input value={text} onChange={(e) => setText(e.target.value)} placeholder="Type your question…" maxLength={500} />
            <button className="btn small" disabled={busy}>Send</button>
          </form>
        </div>
      )}
      <button className="chat-fab" onClick={() => setOpen(!open)} aria-label="Open assistant">💬</button>
    </>
  );
}
