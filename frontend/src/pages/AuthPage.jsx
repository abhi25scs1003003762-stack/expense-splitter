import { useState } from 'react';
import { api, saveSession } from '../api';

export default function AuthPage({ onLogin }) {
  const [mode, setMode] = useState('login'); // 'login' or 'register'
  const [form, setForm] = useState({ name: '', email: '', password: '' });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const isRegister = mode === 'register';

  function update(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      if (isRegister) {
        await api('/api/auth/register', { method: 'POST', body: form });
      }
      const data = await api('/api/auth/login', {
        method: 'POST',
        body: { email: form.email, password: form.password },
      });
      saveSession(data.token, data.user);
      onLogin(data.user);
    } catch (err) {
      setError(err.message);
    } finally {
      setLoading(false);
    }
  }

  function switchMode() {
    setMode(isRegister ? 'login' : 'register');
    setError('');
  }

  return (
    <div className="auth-wrap">
      <form className="card auth-card" onSubmit={handleSubmit}>
        <h1>Expense Splitter</h1>
        <p className="sub">{isRegister ? 'Create your account' : 'Log in to continue'}</p>

        {isRegister && (
          <>
            <label htmlFor="name">Name</label>
            <input id="name" name="name" value={form.name} onChange={update} required />
          </>
        )}

        <label htmlFor="email">Email</label>
        <input id="email" name="email" type="email" value={form.email} onChange={update} required />

        <label htmlFor="password">Password</label>
        <input
          id="password" name="password" type="password"
          value={form.password} onChange={update} required
        />

        {error && <div className="error">{error}</div>}

        <button className="btn full" type="submit" disabled={loading}>
          {loading ? 'Please wait...' : isRegister ? 'Register' : 'Log in'}
        </button>

        <p className="switch">
          {isRegister ? 'Already have an account? ' : "Don't have an account? "}
          <button type="button" className="link-btn" onClick={switchMode}>
            {isRegister ? 'Log in' : 'Register'}
          </button>
        </p>
      </form>
    </div>
  );
}