import React, { useEffect, useState } from 'react';
import api from '../api';

export default function AcademicPage() {
  const [departments, setDepartments] = useState([]);
  const [programs, setPrograms] = useState([]);
  const [semesters, setSemesters] = useState([]);
  const [courses, setCourses] = useState([]);
  const [teachers, setTeachers] = useState([]);
  const [offerings, setOfferings] = useState([]);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  const [deptForm, setDeptForm] = useState({ code: '', name: '' });
  const [semForm, setSemForm] = useState({ academicYear: '2026-2027', termNumber: 4, startDate: '2027-01-10', endDate: '2027-05-30' });

  const loadAll = async () => {
    const [d, p, s, c, t, o] = await Promise.all([
      api.get('/departments'), api.get('/programs'), api.get('/semesters'),
      api.get('/courses?size=50'), api.get('/teachers?size=50'), api.get('/offerings')
    ]);
    setDepartments(d.data); setPrograms(p.data); setSemesters(s.data);
    setCourses(c.data.content || []); setTeachers(t.data.content || []); setOfferings(o.data);
  };

  useEffect(() => { loadAll(); }, []);

  const createDept = async (e) => {
    e.preventDefault(); setErr(''); setMsg('');
    try { await api.post('/departments', deptForm); setDeptForm({ code: '', name: '' }); setMsg('Department created'); loadAll(); }
    catch (ex) { setErr(ex.response?.data?.message || 'Error'); }
  };

  const createSem = async (e) => {
    e.preventDefault(); setErr(''); setMsg('');
    try { await api.post('/semesters', semForm); setMsg('Semester created'); loadAll(); }
    catch (ex) { setErr(ex.response?.data?.message || 'Error'); }
  };

  const changeSemStatus = async (id, status) => {
    const reason = window.prompt(`Confirm changing semester status to ${status}. Enter reason (required if moving backward):`, status);
    if (reason === null) return;
    try { await api.patch(`/semesters/${id}/status`, { status, reason }); setMsg(`Semester status updated to ${status}`); loadAll(); }
    catch (ex) { setErr(ex.response?.data?.message || 'Status update failed'); }
  };

  return (
    <div>
      <h2>Academic Structure &amp; Faculty</h2>
      {msg && <div className="alert alert-success">{msg}</div>}
      {err && <div className="alert alert-error">{err}</div>}

      <div className="card">
        <h3>Semesters</h3>
        <form onSubmit={createSem} className="form-row">
          <input placeholder="Academic Year (2026-2027)" value={semForm.academicYear} onChange={(e) => setSemForm({ ...semForm, academicYear: e.target.value })} required />
          <input type="number" placeholder="Term" value={semForm.termNumber} onChange={(e) => setSemForm({ ...semForm, termNumber: Number(e.target.value) })} required />
          <input type="date" value={semForm.startDate} onChange={(e) => setSemForm({ ...semForm, startDate: e.target.value })} required />
          <input type="date" value={semForm.endDate} onChange={(e) => setSemForm({ ...semForm, endDate: e.target.value })} required />
          <button className="btn">Add Semester</button>
        </form>
        <table>
          <thead><tr><th>Year</th><th>Term</th><th>Dates</th><th>Status</th><th>Actions</th></tr></thead>
          <tbody>
            {semesters.map((s) => (
              <tr key={s.id}>
                <td>{s.academicYear}</td><td>Sem {s.termNumber}</td><td>{s.startDate} → {s.endDate}</td>
                <td><span className="badge badge-info">{s.status}</span></td>
                <td style={{ display: 'flex', gap: 6 }}>
                  {s.status !== 'OPEN' && <button className="btn btn-secondary btn-sm" onClick={() => changeSemStatus(s.id, 'OPEN')}>Open</button>}
                  {s.status !== 'LOCKED' && <button className="btn btn-secondary btn-sm" onClick={() => changeSemStatus(s.id, 'LOCKED')}>Lock</button>}
                  {s.status !== 'PUBLISHED' && <button className="btn btn-sm" onClick={() => changeSemStatus(s.id, 'PUBLISHED')}>Publish</button>}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      <div className="card">
        <h3>Departments ({departments.length}) &amp; Programs ({programs.length})</h3>
        <form onSubmit={createDept} className="form-row">
          <input placeholder="Dept Code (e.g. ECE)" value={deptForm.code} onChange={(e) => setDeptForm({ ...deptForm, code: e.target.value })} required />
          <input placeholder="Department Name" value={deptForm.name} onChange={(e) => setDeptForm({ ...deptForm, name: e.target.value })} required />
          <button className="btn">Add Department</button>
        </form>
        <table>
          <thead><tr><th>Code</th><th>Department Name</th></tr></thead>
          <tbody>{departments.map((d) => <tr key={d.id}><td>{d.code}</td><td>{d.name}</td></tr>)}</tbody>
        </table>
      </div>

      <div className="card">
        <h3>Course Offerings ({offerings.length}) &amp; Teachers ({teachers.length}) &amp; Courses ({courses.length})</h3>
        <table>
          <thead><tr><th>Course</th><th>Title</th><th>Credits</th><th>Teacher</th><th>Program</th><th>Semester</th></tr></thead>
          <tbody>
            {offerings.map((o) => (
              <tr key={o.id}>
                <td>{o.courseCode}</td><td>{o.courseTitle}</td><td>{o.credits}</td>
                <td>{o.teacherName}</td><td>{o.programCode} ({o.section})</td>
                <td>{o.academicYear} Sem {o.termNumber}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
