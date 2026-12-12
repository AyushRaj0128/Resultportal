import React, { useEffect, useState } from 'react';
import api, { downloadFile } from '../api';

export default function StudentsPage({ user }) {
  const [students, setStudents] = useState([]);
  const [programs, setPrograms] = useState([]);
  const [q, setQ] = useState('');
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');
  const [form, setForm] = useState({
    email: '', programId: '', rollNumber: '', firstName: '', lastName: '',
    dateOfBirth: '2005-05-15', gender: 'MALE', phone: '', admissionYear: 2026, currentSemester: 1
  });

  const load = async () => {
    const res = await api.get('/students', { params: { q, size: 50 } });
    setStudents(res.data.content || []);
  };

  useEffect(() => {
    load();
    api.get('/programs').then((r) => {
      setPrograms(r.data);
      if (r.data.length > 0) setForm((f) => ({ ...f, programId: r.data[0].id }));
    });
  }, []);

  const createStudent = async (e) => {
    e.preventDefault();
    setErr(''); setMsg('');
    try {
      await api.post('/students', form);
      setMsg('Student created');
      setForm({ ...form, email: '', rollNumber: '', firstName: '', lastName: '' });
      load();
    } catch (ex) {
      setErr(ex.response?.data?.message || 'Failed to create student');
    }
  };

  const importCsv = async (e) => {
    const file = e.target.files[0];
    if (!file) return;
    const fd = new FormData();
    fd.append('file', file);
    try {
      const { data } = await api.post('/students/import', fd);
      setMsg(`Imported ${data.importedCount} students. Errors: ${data.errors.length}`);
      load();
    } catch (ex) {
      setErr(ex.response?.data?.message || 'CSV import failed');
    }
  };

  const removeStudent = async (id) => {
    if (!window.confirm('Soft-delete this student?')) return;
    await api.delete(`/students/${id}`);
    load();
  };

  return (
    <div>
      <h2>Students</h2>
      {msg && <div className="alert alert-success">{msg}</div>}
      {err && <div className="alert alert-error">{err}</div>}

      {user.role === 'ADMIN' && (
        <div className="card">
          <h3>Add Student</h3>
          <form onSubmit={createStudent}>
            <div className="form-row">
              <input placeholder="Roll Number" value={form.rollNumber} onChange={(e) => setForm({ ...form, rollNumber: e.target.value })} required />
              <input type="email" placeholder="Email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} required />
              <input placeholder="First Name" value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} required />
              <input placeholder="Last Name" value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} required />
            </div>
            <div className="form-row">
              <select value={form.programId} onChange={(e) => setForm({ ...form, programId: Number(e.target.value) })}>
                {programs.map((p) => <option key={p.id} value={p.id}>{p.code} — {p.name}</option>)}
              </select>
              <input type="date" value={form.dateOfBirth} onChange={(e) => setForm({ ...form, dateOfBirth: e.target.value })} required />
              <select value={form.gender} onChange={(e) => setForm({ ...form, gender: e.target.value })}>
                <option value="MALE">MALE</option><option value="FEMALE">FEMALE</option><option value="OTHER">OTHER</option>
              </select>
              <input type="number" placeholder="Semester" value={form.currentSemester} onChange={(e) => setForm({ ...form, currentSemester: Number(e.target.value) })} required />
            </div>
            <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
              <button className="btn">Create Student</button>
              <label className="btn btn-secondary" style={{ cursor: 'pointer' }}>
                Import CSV <input type="file" accept=".csv" onChange={importCsv} style={{ display: 'none' }} />
              </label>
              <button type="button" className="btn btn-secondary" onClick={() => downloadFile('/reports/students/export?format=csv', 'students.csv')}>Export CSV</button>
            </div>
          </form>
        </div>
      )}

      <div className="card">
        <div style={{ display: 'flex', gap: 10, marginBottom: 12 }}>
          <input placeholder="Search by name or roll number..." value={q} onChange={(e) => setQ(e.target.value)} />
          <button className="btn" onClick={load}>Search</button>
        </div>
        <table>
          <thead><tr><th>Roll No</th><th>Name</th><th>Email</th><th>Program</th><th>Sem</th><th>Status</th>{user.role === 'ADMIN' && <th>Actions</th>}</tr></thead>
          <tbody>
            {students.map((s) => (
              <tr key={s.id}>
                <td>{s.rollNumber}</td>
                <td>{s.firstName} {s.lastName}</td>
                <td>{s.email}</td>
                <td>{s.programCode}</td>
                <td>{s.currentSemester}</td>
                <td><span className="badge badge-info">{s.status}</span></td>
                {user.role === 'ADMIN' && (
                  <td><button className="btn btn-danger btn-sm" onClick={() => removeStudent(s.id)}>Delete</button></td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
