import { useEffect, useState } from 'react';
import { api } from '../api';
import { money, formatDate } from '../utils';
import MembersCard from '../components/MembersCard';
import AddExpenseForm from '../components/AddExpenseForm';

function balanceInfo(balance) {
  const value = Number(balance);
  if (value > 0.004) return { text: `gets back ${money(value)}`, className: 'positive' };
  if (value < -0.004) return { text: `owes ${money(-value)}`, className: 'negative' };
  return { text: 'settled up', className: 'muted' };
}

export default function GroupPage({ groupId, currentUser, onBack }) {
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [version, setVersion] = useState(0);

  useEffect(() => {
    let cancelled = false;
    Promise.all([
      api(`/api/groups/${groupId}`),
      api(`/api/groups/${groupId}/expenses`),
      api(`/api/groups/${groupId}/balances`),
      api(`/api/groups/${groupId}/settle-suggestions`),
      api(`/api/groups/${groupId}/settlements`),
    ])
      .then(([group, expenses, balances, suggestions, settlements]) => {
        if (!cancelled) setData({ group, expenses, balances, suggestions, settlements });
      })
      .catch((err) => {
        if (!cancelled) setError(err.message);
      });
    return () => {
      cancelled = true;
    };
  }, [groupId, version]);

  const refresh = () => setVersion((v) => v + 1);

  async function markPaid(t) {
    const ok = window.confirm(`Record that ${t.from.name} paid ${t.to.name} ${money(t.amount)}?`);
    if (!ok) return;
    try {
      await api(`/api/groups/${groupId}/settlements`, {
        method: 'POST',
        body: { fromUserId: t.from.id, toUserId: t.to.id, amount: t.amount },
      });
      refresh();
    } catch (err) {
      window.alert(err.message);
    }
  }

  if (error) {
    return (
      <>
        <button className="btn secondary back" onClick={onBack}>← Back</button>
        <div className="error">{error}</div>
      </>
    );
  }

  if (!data) {
    return <p className="muted">Loading...</p>;
  }

  const { group, expenses, balances, suggestions, settlements } = data;

  return (
    <>
      <button className="btn secondary back" onClick={onBack}>← All groups</button>
      <h2>{group.name}</h2>

      <div className="card">
        <h2>Balances</h2>
        {balances.map((b) => {
          const info = balanceInfo(b.balance);
          return (
            <div className="row item" key={b.user.id}>
              <span>
                {b.user.name}
                {b.user.id === currentUser.id && <span className="tag">you</span>}
              </span>
              <span className={info.className}>{info.text}</span>
            </div>
          );
        })}
      </div>

      <div className="card">
        <h2>Settle up</h2>
        {suggestions.length === 0 && <p className="positive">All settled up 🎉</p>}
        {suggestions.map((t) => (
          <div className="row item" key={`${t.from.id}-${t.to.id}`}>
            <span>
              <strong>{t.from.name}</strong> pays <strong>{t.to.name}</strong> {money(t.amount)}
            </span>
            <button className="btn small" onClick={() => markPaid(t)}>Mark as paid</button>
          </div>
        ))}
      </div>

      <AddExpenseForm
        groupId={groupId}
        members={group.members}
        currentUserId={currentUser.id}
        onAdded={refresh}
      />

      <div className="card">
        <h2>Expenses</h2>
        {expenses.length === 0 && <p className="muted">No expenses yet.</p>}
        {expenses.map((e) => (
          <div className="item" key={e.id}>
            <div className="row">
              <strong>{e.description}</strong>
              <strong>{money(e.amount)}</strong>
            </div>
            <div className="muted small-text">
              {e.paidBy.name} paid · {e.splitType.toLowerCase()} split
              {e.category ? ` · ${e.category}` : ''} · {formatDate(e.createdAt)}
            </div>
            <div className="splits">
              {e.splits.map((s) => (
                <span className="chip" key={s.user.id}>
                  {s.user.name}: {money(s.shareAmount)}
                </span>
              ))}
            </div>
          </div>
        ))}
      </div>

      <MembersCard group={group} onChanged={refresh} />

      <div className="card">
        <h2>Payment history</h2>
        {settlements.length === 0 && <p className="muted">No payments recorded yet.</p>}
        {settlements.map((s) => (
          <div className="row item" key={s.id}>
            <span>{s.from.name} paid {s.to.name}</span>
            <span>
              {money(s.amount)} <span className="muted small-text">· {formatDate(s.createdAt)}</span>
            </span>
          </div>
        ))}
      </div>
    </>
  );
}