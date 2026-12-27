import React, { useEffect, useState, useRef, useCallback } from 'react';
import SockJS from 'sockjs-client';
import { Client } from '@stomp/stompjs';
import { ToastContainer, toast } from 'react-toastify';
import 'react-toastify/dist/ReactToastify.css';
import CheckoutSidebar from './components/CheckoutSidebar';
import Login from './components/Login';
import './App.css';

const GRID_SIZE = 100;
const SEATS_PER_ROW = 10;

const generateSeatNumber = (index) => {
  const row = String.fromCharCode(65 + Math.floor(index / SEATS_PER_ROW));
  const col = (index % SEATS_PER_ROW) + 1;
  return `${row}${col}`;
};

const initialSeats = Array.from({ length: GRID_SIZE }, (_, i) => ({
  id: i + 1,
  number: generateSeatNumber(i),
  status: 'AVAILABLE',
}));

function App() {
  const [token, setToken] = useState(localStorage.getItem('token') || null);
  const [seats, setSeats] = useState(initialSeats);
  const [myHeldSeats, setMyHeldSeats] = useState(new Map());
  const stompClient = useRef(null);

  useEffect(() => {
    if (token) {
      localStorage.setItem('token', token);
    } else {
      localStorage.removeItem('token');
    }
  }, [token]);

  const createAuthHeaders = () => ({
    'Authorization': `Bearer ${token}`,
    'Content-Type': 'application/json',
  });

  const connectWebSocket = useCallback(() => {
    if (!token) return () => {};

    const client = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 3000,
      onConnect: () => {
        console.log('WebSocket connected');
        client.subscribe('/topic/seats', (message) => {
          const updatedSeat = JSON.parse(message.body);
          setSeats((prev) =>
            prev.map((s) => (s.id === updatedSeat.id ? { ...s, status: updatedSeat.status } : s))
          );
          if (updatedSeat.status !== 'PENDING') {
            setMyHeldSeats((prev) => {
              const next = new Map(prev);
              next.delete(updatedSeat.id);
              return next;
            });
          }
        });
      },
      onWebSocketError: (error) => {
        console.error('WebSocket error', error);
      },
      onStompError: (frame) => {
        console.error('STOMP error', frame.headers['message']);
      },
    });

    stompClient.current = client;
    client.activate();

    return () => {
      client.deactivate();
    };
  }, [token]);

  useEffect(() => {
    const cleanup = connectWebSocket();
    return cleanup;
  }, [connectWebSocket]);

  const handleSeatClick = async (seat) => {
    if (seat.status !== 'AVAILABLE' || !token) return;
    try {
      const res = await fetch(`/api/seats/${seat.id}/hold`, {
        method: 'POST',
        headers: createAuthHeaders(),
      });
      if (res.status === 409) {
        toast.error('Seat taken!');
        return;
      }
      if (!res.ok) throw new Error('Failed');
      setSeats((prev) =>
        prev.map((s) => (s.id === seat.id ? { ...s, status: 'PENDING' } : s))
      );
      setMyHeldSeats((prev) => {
        const next = new Map(prev);
        next.set(seat.id, Date.now());
        return next;
      });
      toast.success('Seat held!');
    } catch (err) {
      toast.error('Could not hold seat');
    }
  };

  const confirmPurchase = async (seatId) => {
    if (!token) return;
    try {
      const res = await fetch(`/api/seats/${seatId}/confirm`, {
        method: 'POST',
        headers: createAuthHeaders(),
      });
      if (!res.ok) {
        toast.error('Could not confirm purchase');
        return;
      }
      setMyHeldSeats((prev) => {
        const next = new Map(prev);
        next.delete(seatId);
        return next;
      });
      toast.success('Purchase confirmed!');
    } catch (err) {
      toast.error('Error confirming purchase');
    }
  };

  const handleLogout = () => {
    setToken(null);
    setSeats(initialSeats);
    setMyHeldSeats(new Map());
  };

  if (!token) {
    return <Login onLogin={setToken} />;
  }

  const heldSeatsList = Array.from(myHeldSeats.entries()).map(([id, startTime]) => {
    const seatData = seats.find((s) => s.id === id);
    return { id, number: seatData ? seatData.number : '?', startTime };
  });

  return (
    <div className="app-container">
      <ToastContainer position="top-right" autoClose={3000} hideProgressBar />
      <button className="logout-btn" onClick={handleLogout}>Logout</button>
      <div className="main-content">
        <div className="stadium-area">
          <h1>Stadium Seating</h1>
          <div className="seat-grid">
            {seats.map((seat) => (
              <div
                key={seat.id}
                className={`seat ${seat.status.toLowerCase()}`}
                onClick={() => handleSeatClick(seat)}
                title={`${seat.number} ? ${seat.status}`}
              >
                {seat.number}
              </div>
            ))}
          </div>
        </div>
        <CheckoutSidebar heldSeats={heldSeatsList} onConfirm={confirmPurchase} />
      </div>
    </div>
  );
}

export default App;
