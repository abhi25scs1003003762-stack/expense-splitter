import { useState } from 'react';
import { api } from '../api';

export default function AddExpenseForm({ groupId, members, currentUserId, onAdded }) {
  const [description, setDescription] = useState('');
  const [amount, setAmount] = useState('');
  const [category, setCategory] = useState('');
  const [paidById, setPaidById] = useState(currentUserId);
  const [splitType, setSplitType] = useState('EQUAL');
  const [included, setIncluded] = useState({});
  const [values, setValues] = useState({});
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  // everyone is included unless unticked
  const isIncluded = (id) => included[id] !== false;
  const selected = members.filter((m) => isIncluded(m.id));

  const entered = selected.reduce((sum, m) => sum + Number(values[m.id] || 0), 0);
  const target = splitType === 'EXACT' ? Number(amount || 0) : 100;
  const matches = Math.abs(entered - target) < 0.005;

  function toggle(id) {
    setIncluded({ ...included, [id]: !isIncluded(id) });
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError('');
    if (selected.length === 0) {
      setError('Choose at least one person');
      return;
    }

    const splits = selected.map((m) =>
      splitType === 'EQUAL'
        ? { userId: m.id }
        : { userId: m.id, value: Number(values[m.id] || 0) }
    );

    setSaving(true);
    try {
      await api(`/api/groups/${groupId}/expenses`, {
        method: 'POST',
        body: {
          description,
          amount: Number(amount),
          paidById: Number(paidById),
          splitType,
          category: category || null,
          splits,
        },
      });
      setDescription('');
      setAmount('');
      setCategory('');
      setValues({});
      onAdded();
    } catch (err) {
      setError(err.message);
    } finally {
      setSaving(false);
    }
  }

  return (
    <div className="card">
      <h2>Add an expense</h2>
      <form onSubmit={handleSubmit}>
        <div className="form-grid">
          <div>
            <label htmlFor="desc">What for?</label>
            <input id="desc" value={description} onChange={(e) => setDescription(e.target.value)}
              placeholder="Dinner" required />
          </div>
          <div>
            <label htmlFor="amount">Amount (₹)</label>
            <input id="amount" type="number" step="0.01" min="0.01" value={amount}
              onChange={(e) => setAmount(e.target.value)} placeholder="900" required />
          </div>
          <div>
            <label htmlFor="paidBy">Paid by</label>
            <select id="paidBy" value={paidById} onChange={(e) => setPaidById(Number(e.target.value))}>
              {members.map((m) => (
                <option key={m.id} value={m.id}>{m.name}</option>
              ))}
            </select>
          </div>
          <div>
            <label htmlFor="category">Category (optional)</label>
            <input id="category" value={category} onChange={(e) => setCategory(e.target.value)}
              placeholder="Food" />
          </div>
        </div>

        <label htmlFor="splitType">Split</label>
        <select id="splitType" value={splitType} onChange={(e) => setSplitType(e.target.value)}>
          <option value="EQUAL">Equally</option>
          <option value="EXACT">By exact amounts</option>
          <option value="PERCENTAGE">By percentages</option>
        </select>

        <label>Who shares it?</label>
        <div className="people">
          {members.map((m) => (
            <div className="person-row" key={m.id}>
              <label>
                <input type="checkbox" checked={isIncluded(m.id)} onChange={() => toggle(m.id)} />
                {m.name}
              </label>
              {splitType !== 'EQUAL' && isIncluded(m.id) && (
                <input
                  type="number" step="0.01" min="0"
                  placeholder={splitType === 'EXACT' ? '₹' : '%'}
                  value={values[m.id] || ''}
                  onChange={(e) => setValues({ ...values, [m.id]: e.target.value })}
                />
              )}
            </div>
          ))}
        </div>

        {splitType !== 'EQUAL' && (
          <p className={matches ? 'positive' : 'negative'}>
            Entered {entered.toFixed(2)} of {target.toFixed(2)}
            {splitType === 'PERCENTAGE' ? ' %' : ' ₹'}
          </p>
        )}

        {error && <div className="error">{error}</div>}

        <button className="btn full" type="submit" disabled={saving}>
          {saving ? 'Saving...' : 'Add expense'}
        </button>
      </form>
    </div>
  );
}