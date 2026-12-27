import React, { useState, useEffect, useRef } from 'react';
import './CheckoutSidebar.css';
const HOLD_MS = 600000;
function fmt(ms) { if (ms <= 0) return '0:00'; const s = Math.floor(ms/1000); return `${Math.floor(s/60)}:${String(s%60).padStart(2,'0')}`; }
function SeatTimer({ start }) {
  const [remaining, setRemaining] = useState(Math.max(HOLD_MS - (Date.now()-start), 0));
  useEffect(() => {
    const id = setInterval(() => setRemaining(Math.max(HOLD_MS - (Date.now()-start), 0)), 1000);
    return () => clearInterval(id);
  }, [start]);
  return <span className="countdown">{fmt(remaining)}</span>;
}
export default function CheckoutSidebar({ heldSeats, onConfirm }) {
  if (!heldSeats.length) return <aside className="checkout-sidebar"><h2>Basket</h2><p>No seats held</p></aside>;
  return (
    <aside className="checkout-sidebar">
      <h2>Your Basket</h2>
      {heldSeats.map(s => (
        <div key={s.id} className="basket-item">
          <span>{s.number}</span>
          <SeatTimer start={s.startTime} />
          <button onClick={()=>onConfirm(s.id)}>Confirm Purchase</button>
        </div>
      ))}
    </aside>
  );
}
