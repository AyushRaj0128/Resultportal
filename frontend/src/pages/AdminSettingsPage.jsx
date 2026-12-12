import React, { useEffect, useState } from 'react';
import api from '../api';

export default function AdminSettingsPage() {
  const [settings, setSettings] = useState({});
  const [scheme, setScheme] = useState([]);
  const [logs, setLogs] = useState([]);
  const [msg, setMsg] = useState('');

  useEffect(() => {
    api.get('/settings').then((r) => setSettings(r.data));
    api.get('/grade-scheme').then((r) => setScheme(r.data));
    api.get('/audit-logs?size=30').then((r) => setLogs(r.data.content || []));
  }, []);

  const saveSettings = async (e) => {
    e.preventDefault();
    const { data } = await api.put('/settings', settings);
    setSettings(data);
    setMsg('Settings updated');
  };

  return (
    <div>
      <h2>Settings &amp; Audit Log</h2>
      {msg && <div className="alert alert-success">{msg}</div>}

      <div className="card">
        <h3>Application Thresholds</h3>
        <form onSubmit={saveSettings}>
          <div className="form-row">
            {Object.entries(settings).map(([k, v]) => (
              <div key={k}>
                <label style={{ fontSize: 12, color: '#64748b' }}>{k}</label>
                <input value={v} onChange={(e) => setSettings({ ...settings, [k]: e.target.value })} />
              </div>
            ))}
          </div>
          <button className="btn">Save Settings</button>
        </form>
      </div>

      <div className="card">
        <h3>Grading Scheme</h3>
        <table>
          <thead><tr><th>Letter</th><th>Min %</th><th>Max %</th><th>Grade Points</th><th>Pass</th></tr></thead>
          <tbody>
            {scheme.map((g) => (
              <tr key={g.id}><td>{g.letter}</td><td>{g.minPercent}</td><td>{g.maxPercent}</td><td>{g.gradePoints}</td><td>{g.pass ? 'Yes' : 'No'}</td></tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="card">
        <h3>Recent Audit Logs</h3>
        <table>
          <thead><tr><th>Time</th><th>Actor ID</th><th>Action</th><th>Entity</th><th>Details</th></tr></thead>
          <tbody>
            {logs.map((l) => (
              <tr key={l.id}>
                <td>{l.createdAt}</td><td>{l.actorUserId ?? 'SYSTEM'}</td>
                <td><span className="badge badge-info">{l.action}</span></td>
                <td>{l.entityType} #{l.entityId ?? '-'}</td>
                <td style={{ fontSize: 12, maxWidth: 320, overflowWrap: 'anywhere' }}>{l.details}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
