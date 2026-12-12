import React, { useState } from 'react';
import { Routes, Route, Navigate, NavLink, useNavigate } from 'react-router-dom';
import LoginPage from './pages/LoginPage';
import DashboardPage from './pages/DashboardPage';
import StudentsPage from './pages/StudentsPage';
import AcademicPage from './pages/AcademicPage';
import MarksEntryPage from './pages/MarksEntryPage';
import AttendancePage from './pages/AttendancePage';
import ResultsReportsPage from './pages/ResultsReportsPage';
import AdminSettingsPage from './pages/AdminSettingsPage';

function Layout({ user, onLogout, children }) {
  const role = user?.role;
  return (
    <div className="layout">
      <aside className="sidebar">
        <h2>Result Portal</h2>
        <NavLink to="/" end className="nav-link">Dashboard</NavLink>
        {(role === 'ADMIN' || role === 'TEACHER') && <NavLink to="/students" className="nav-link">Students</NavLink>}
        {role === 'ADMIN' && <NavLink to="/academic" className="nav-link">Academic &amp; Faculty</NavLink>}
        {(role === 'ADMIN' || role === 'TEACHER') && <NavLink to="/marks" className="nav-link">Marks Entry</NavLink>}
        {(role === 'ADMIN' || role === 'TEACHER') && <NavLink to="/attendance" className="nav-link">Attendance</NavLink>}
        <NavLink to="/results" className="nav-link">{role === 'STUDENT' ? 'My Results & Reports' : 'Results & Reports'}</NavLink>
        {role === 'ADMIN' && <NavLink to="/settings" className="nav-link">Audit &amp; Settings</NavLink>}
      </aside>
      <div className="main">
        <header className="topbar">
          <div><strong>{user?.email}</strong> <span className="badge badge-info">{role}</span></div>
          <button className="btn btn-secondary btn-sm" onClick={onLogout}>Logout</button>
        </header>
        <main className="content">{children}</main>
      </div>
    </div>
  );
}

export default function App() {
  const navigate = useNavigate();
  const [user, setUser] = useState(() => {
    try { return JSON.parse(sessionStorage.getItem('user')); } catch { return null; }
  });

  const handleLogin = (data) => {
    sessionStorage.setItem('token', data.token);
    sessionStorage.setItem('user', JSON.stringify(data.user));
    setUser(data.user);
    navigate('/');
  };

  const handleLogout = () => {
    sessionStorage.removeItem('token');
    sessionStorage.removeItem('user');
    setUser(null);
    navigate('/login');
  };

  if (!user) {
    return (
      <Routes>
        <Route path="/login" element={<LoginPage onLogin={handleLogin} />} />
        <Route path="*" element={<Navigate to="/login" replace />} />
      </Routes>
    );
  }

  return (
    <Layout user={user} onLogout={handleLogout}>
      <Routes>
        <Route path="/" element={<DashboardPage user={user} />} />
        <Route path="/students" element={<StudentsPage user={user} />} />
        <Route path="/academic" element={<AcademicPage />} />
        <Route path="/marks" element={<MarksEntryPage user={user} />} />
        <Route path="/attendance" element={<AttendancePage user={user} />} />
        <Route path="/results" element={<ResultsReportsPage user={user} />} />
        <Route path="/settings" element={<AdminSettingsPage />} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Layout>
  );
}
