import { useState } from 'react';
import { api } from '../api';

export default function MembersCard({ group, onChanged }) {
  const [email, setEmail] = useState('');
  const [error, setError] = useState('');

  async function addMember(e) {
    e.preventDefault();
    setError('');
    try {
      await api(`/api/groups/${group.id}/members`, { method: 'POST', body: { email } });
      setEmail('');
      onChanged();
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div className="card">
      <h2>Members</h2>
      {group.members.map((m) => (
        <div className="item" key={m.id}>
          {m.name} <span className="muted">({m.email})</span>
          {m.id === group.createdBy.id && <span className="tag">creator</span>}
        </div>
      ))}

      <form className="inline-form" onSubmit={addMember}>
        <input
          type="email"
          placeholder="Friend's email (must be registered)"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          required
        />
        <button className="btn" type="submit">Add</button>
      </form>
      {error && <div className="error">{error}</div>}
    </div>
  );
}