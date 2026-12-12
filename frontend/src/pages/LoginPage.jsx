import React, { useState } from 'react';
import api from '../api';

export default function LoginPage({ onLogin }) {
  const [email, setEmail] = useState('admin@demo.edu');
  const [password, setPassword] = useState('Admin@123');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const [mustChange, setMustChange] = useState(false);
  const [pendingAuth, setPendingAuth] = useState(null);
  const [newPassword, setNewPassword] = useState('');

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const { data } = await api.post('/auth/login', { email, password });
      if (data.user.mustChangePassword) {
        sessionStorage.setItem('token', data.token);
        setPendingAuth(data);
        setMustChange(true);
      } else {
        onLogin(data);
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Login failed');
    } finally {
      setLoading(false);
    }
  };

  const changePassword = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post('/auth/change-password', { currentPassword: password, newPassword });
      const updated = { ...pendingAuth, user: { ...pendingAuth.user, mustChangePassword: false } };
      onLogin(updated);
    } catch (err) {
      setError(err.response?.data?.message || 'Password change failed');
    }
  };

  return (
    <div className="login-wrap">
      <div className="login-box">
        <h2 style={{ marginTop: 0 }}>Student Result Portal</h2>
        <p style={{ color: '#64748b', fontSize: 14 }}>
          {mustChange ? 'You must change your temporary password to continue.' : 'Sign in with your institutional email.'}
        </p>
        {error && <div className="alert alert-error">{error}</div>}

        {!mustChange ? (
          <form onSubmit={submit}>
            <div style={{ marginBottom: 12 }}>
              <label>Email</label>
              <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
            </div>
            <div style={{ marginBottom: 16 }}>
              <label>Password</label>
              <input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required />
            </div>
            <button className="btn" style={{ width: '100%' }} disabled={loading}>
              {loading ? 'Signing in...' : 'Sign In'}
            </button>
            <div style={{ marginTop: 14, fontSize: 12, color: '#64748b' }}>
              Demo: admin@demo.edu / Admin@123 | teacher1@demo.edu / Teacher@123 | student1@demo.edu / Student@123
            </div>
          </form>
        ) : (
          <form onSubmit={changePassword}>
            <div style={{ marginBottom: 16 }}>
              <label>New Password (min 8 chars, letter + digit)</label>
              <input type="password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} required />
            </div>
            <button className="btn" style={{ width: '100%' }}>Update Password</button>
          </form>
        )}
      </div>
    </div>
  );
}
