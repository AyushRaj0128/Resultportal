import React, { useEffect, useState } from 'react';
import api, { downloadFile } from '../api';

export default function AttendancePage({ user }) {
  const [offerings, setOfferings] = useState([]);
  const [selectedId, setSelectedId] = useState('');
  const [enrollments, setEnrollments] = useState([]);
  const [summary, setSummary] = useState([]);
  const [sessionDate, setSessionDate] = useState(new Date().toISOString().slice(0, 10));
  const [sessionNo, setSessionNo] = useState(1);
  const [topic, setTopic] = useState('');
  const [statuses, setStatuses] = useState({});
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  useEffect(() => {
    const url = user.role === 'TEACHER' ? '/teachers/me/offerings' : '/offerings';
    api.get(url).then((r) => {
      setOfferings(r.data);
      if (r.data.length > 0) setSelectedId(String(r.data[0].id));
    });
  }, [user.role]);

  const loadData = async (id) => {
    if (!id) return;
    const [en, sum] = await Promise.all([api.get(`/offerings/${id}/enrollments`), api.get(`/offerings/${id}/attendance/summary`)]);
    setEnrollments(en.data);
    setSummary(sum.data);
    const init = {};
    en.data.forEach((e) => { init[e.id] = 'PRESENT'; });
    setStatuses(init);
  };

  useEffect(() => { if (selectedId) loadData(selectedId); }, [selectedId]);

  const markAllPresent = () => {
    const all = {};
    enrollments.forEach((e) => { all[e.id] = 'PRESENT'; });
    setStatuses(all);
  };

  const submitSession = async (e) => {
    e.preventDefault(); setErr(''); setMsg('');
    try {
      const records = enrollments.map((en) => ({ enrollmentId: en.id, status: statuses[en.id] || 'PRESENT' }));
      await api.post(`/offerings/${selectedId}/attendance/sessions`, { sessionDate, sessionNo: Number(sessionNo), topic, records });
      setMsg('Attendance session saved!');
      loadData(selectedId);
    } catch (ex) {
      setErr(ex.response?.data?.message || 'Failed to save attendance');
    }
  };

  return (
    <div>
      <h2>Attendance Management</h2>
      {msg && <div className="alert alert-success">{msg}</div>}
      {err && <div className="alert alert-error">{err}</div>}

      <div className="card" style={{ display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap' }}>
        <select value={selectedId} onChange={(e) => setSelectedId(e.target.value)} style={{ maxWidth: 360 }}>
          {offerings.map((o) => <option key={o.id} value={o.id}>{o.courseCode} — {o.courseTitle}</option>)}
        </select>
        {selectedId && (
          <>
            <button className="btn btn-secondary" onClick={() => downloadFile(`/reports/attendance?offeringId=${selectedId}&format=xlsx`, `attendance-${selectedId}.xlsx`)}>Export Excel</button>
            <button className="btn btn-secondary" onClick={() => downloadFile(`/reports/attendance?offeringId=${selectedId}&format=csv`, `attendance-${selectedId}.csv`)}>Export CSV</button>
          </>
        )}
      </div>

      <div className="card">
        <h3>Mark Session Attendance</h3>
        <form onSubmit={submitSession}>
          <div className="form-row">
            <input type="date" value={sessionDate} onChange={(e) => setSessionDate(e.target.value)} required />
            <input type="number" min="1" value={sessionNo} onChange={(e) => setSessionNo(e.target.value)} placeholder="Session #" required />
            <input value={topic} onChange={(e) => setTopic(e.target.value)} placeholder="Topic covered" />
            <button type="button" className="btn btn-secondary" onClick={markAllPresent}>Mark All Present</button>
          </div>
          <table>
            <thead><tr><th>Roll No</th><th>Student</th><th>Status</th></tr></thead>
            <tbody>
              {enrollments.map((en) => (
                <tr key={en.id}>
                  <td>{en.rollNumber}</td><td>{en.studentName}</td>
                  <td>
                    <select value={statuses[en.id] || 'PRESENT'} onChange={(e) => setStatuses({ ...statuses, [en.id]: e.target.value })} style={{ maxWidth: 160 }}>
                      <option value="PRESENT">PRESENT</option>
                      <option value="ABSENT">ABSENT</option>
                      <option value="LATE">LATE</option>
                      <option value="ON_LEAVE">ON_LEAVE</option>
                    </select>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
          <div style={{ marginTop: 12 }}><button className="btn">Submit Attendance</button></div>
        </form>
      </div>

      <div className="card">
        <h3>Attendance Summary</h3>
        <table>
          <thead><tr><th>Roll No</th><th>Student</th><th>Present / Total</th><th>On Leave</th><th>%</th><th>Flag</th></tr></thead>
          <tbody>
            {summary.map((s) => (
              <tr key={s.enrollmentId}>
                <td>{s.rollNumber}</td><td>{s.studentName}</td>
                <td>{s.presentOrLate} / {s.totalSessions}</td><td>{s.onLeave}</td><td>{s.percentage}%</td>
                <td>{s.shortage ? <span className="badge badge-fail">SHORTAGE</span> : <span className="badge badge-pass">OK</span>}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
