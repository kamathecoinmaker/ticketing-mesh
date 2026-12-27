import React, { useState } from 'react';
import './Login.css';
export default function Login({ onLogin }) {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const submit = async (e) => {
    e.preventDefault();
    try {
      const res = await fetch('/login', { method: 'POST', headers: {'Content-Type':'application/json'}, body: JSON.stringify({username, password}) });
      if (!res.ok) throw new Error();
      const data = await res.json();
      onLogin(data.token);
    } catch { setError('Login failed'); }
  };
  return (
    <div className="login-container">
      <form className="login-form" onSubmit={submit}>
        <h1>Login</h1>
        {error && <div className="error">{error}</div>}
        <input placeholder="Username" value={username} onChange={e=>setUsername(e.target.value)} required/>
        <input type="password" placeholder="Password" value={password} onChange={e=>setPassword(e.target.value)} required/>
        <button type="submit">Log In</button>
      </form>
    </div>
  );
}
