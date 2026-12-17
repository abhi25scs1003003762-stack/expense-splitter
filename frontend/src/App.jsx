import { useState } from 'react';
import AuthPage from './pages/AuthPage';
import GroupsPage from './pages/GroupsPage';
import GroupPage from './pages/GroupPage';
import { clearSession, getUser } from './api';

export default function App() {
  const [user, setUser] = useState(getUser());
  const [groupId, setGroupId] = useState(null);

  function logout() {
    clearSession();
    setGroupId(null);
    setUser(null);
  }

  if (!user) {
    return <AuthPage onLogin={setUser} />;
  }

  return (
    <div className="container">
      <header className="topbar">
        <h1>Expense Splitter</h1>
        <div className="user">
          <span>Hi, {user.name}</span>
          <button className="btn secondary small" onClick={logout}>Logout</button>
        </div>
      </header>

      {groupId ? (
        <GroupPage groupId={groupId} currentUser={user} onBack={() => setGroupId(null)} />
      ) : (
        <GroupsPage onOpen={setGroupId} />
      )}
    </div>
  );
}