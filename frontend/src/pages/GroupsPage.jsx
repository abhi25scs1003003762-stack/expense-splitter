import { useEffect, useState } from 'react';
import { api } from '../api';

export default function GroupsPage({ onOpen }) {
  const [groups, setGroups] = useState([]);
  const [name, setName] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    api('/api/groups')
      .then(setGroups)
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false));
  }, []);

  async function createGroup(e) {
    e.preventDefault();
    setError('');
    try {
      const group = await api('/api/groups', { method: 'POST', body: { name } });
      setGroups([group, ...groups]);
      setName('');
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <>
      <div className="card">
        <h2>Create a group</h2>
        <form className="inline-form" onSubmit={createGroup}>
          <input
            placeholder="e.g. Goa Trip"
            value={name}
            onChange={(e) => setName(e.target.value)}
            required
          />
          <button className="btn" type="submit">Create</button>
        </form>
        {error && <div className="error">{error}</div>}
      </div>

      <h2>Your groups</h2>
      {loading && <p className="muted">Loading...</p>}
      {!loading && groups.length === 0 && (
        <div className="card muted">You are not in any group yet. Create one above.</div>
      )}

      {groups.map((g) => (
        <div className="card clickable" key={g.id} onClick={() => onOpen(g.id)}>
          <div className="row">
            <div>
              <strong>{g.name}</strong>
              <div className="muted small-text">
                {g.members.map((m) => m.name).join(', ')}
              </div>
            </div>
            <button className="btn secondary small" type="button">Open</button>
          </div>
        </div>
      ))}
    </>
  );
}