import React, { useEffect, useState } from 'react';
import api, { downloadFile } from '../api';

export default function ResultsReportsPage({ user }) {
  const [semesters, setSemesters] = useState([]);
  const [selectedSem, setSelectedSem] = useState('');
  const [results, setResults] = useState([]);
  const [summary, setSummary] = useState(null);
  const [studentProfile, setStudentProfile] = useState(null);
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  useEffect(() => {
    if (user.role === 'STUDENT') {
      api.get('/students/me').then((r) => {
        setStudentProfile(r.data);
        return api.get(`/students/${r.data.id}/results`);
      }).then((res) => setResults(res.data))
        .catch((ex) => setErr(ex.response?.data?.message || 'Failed to load results'));
    } else {
      api.get('/semesters').then((r) => {
        setSemesters(r.data);
        if (r.data.length > 0) setSelectedSem(String(r.data[0].id));
      });
    }
  }, [user.role]);

  useEffect(() => {
    if (user.role !== 'STUDENT' && selectedSem) {
      api.get(`/semesters/${selectedSem}/results`).then((r) => setResults(r.data));
    }
  }, [selectedSem, user.role]);

  const processResults = async () => {
    setErr(''); setMsg('');
    try {
      const { data } = await api.post(`/semesters/${selectedSem}/results/process`);
      setSummary(data);
      setMsg(`Processed ${data.totalStudentsProcessed} students: ${data.passedCount} PASS, ${data.failedCount} FAIL, ${data.incompleteCount} INCOMPLETE.`);
      const res = await api.get(`/semesters/${selectedSem}/results`);
      setResults(res.data);
    } catch (ex) {
      setErr(ex.response?.data?.message || 'Result processing failed');
    }
  };

  if (user.role === 'STUDENT') {
    return (
      <div>
        <h2>My Published Results &amp; Reports</h2>
        {err && <div className="alert alert-error">{err}</div>}
        {studentProfile && (
          <div className="card">
            <button className="btn" onClick={() => downloadFile(`/reports/students/${studentProfile.id}/transcript`, 'transcript.pdf')}>
              Download Consolidated Transcript (PDF)
            </button>
          </div>
        )}
        {results.length === 0 ? <div className="card">No published results yet.</div> : results.map((sr) => (
          <div className="card" key={sr.id}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <h3>{sr.academicYear} — Term {sr.termNumber} | SGPA: {sr.sgpa} | CGPA: {sr.cgpa}</h3>
              <button className="btn btn-sm" onClick={() => downloadFile(`/reports/students/${sr.studentId}/report-card?semesterId=${sr.semesterId}`, `report-card-sem-${sr.termNumber}.pdf`)}>
                Download Report Card (PDF)
              </button>
            </div>
            <table>
              <thead><tr><th>Code</th><th>Course</th><th>Credits</th><th>Total %</th><th>Grade</th><th>Points</th><th>Status</th></tr></thead>
              <tbody>
                {sr.courses.map((c) => (
                  <tr key={c.offeringId}>
                    <td>{c.courseCode}</td><td>{c.courseTitle}</td><td>{c.credits}</td>
                    <td>{c.totalPercent}%</td><td>{c.letterGrade}</td><td>{c.gradePoints}</td>
                    <td><span className={`badge ${c.status === 'PASS' ? 'badge-pass' : 'badge-fail'}`}>{c.status}</span></td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ))}
      </div>
    );
  }

  return (
    <div>
      <h2>Results &amp; Reports</h2>
      {msg && <div className="alert alert-success">{msg}</div>}
      {err && <div className="alert alert-error">{err}</div>}

      <div className="card" style={{ display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap' }}>
        <select value={selectedSem} onChange={(e) => setSelectedSem(e.target.value)} style={{ maxWidth: 300 }}>
          {semesters.map((s) => <option key={s.id} value={s.id}>{s.academicYear} — Sem {s.termNumber} ({s.status})</option>)}
        </select>
        {user.role === 'ADMIN' && <button className="btn" onClick={processResults}>Process Results</button>}
        {user.role === 'ADMIN' && selectedSem && (
          <button className="btn btn-secondary" onClick={() => downloadFile(`/reports/class-result?semesterId=${selectedSem}`, `class-result-${selectedSem}.xlsx`)}>
            Download Class Result (Excel)
          </button>
        )}
      </div>

      {summary?.incompleteStudents?.length > 0 && (
        <div className="card">
          <h3>Incomplete Students ({summary.incompleteStudents.length})</h3>
          <ul>{summary.incompleteStudents.map((s) => <li key={s.studentId}>{s.rollNumber} ({s.studentName}): {s.incompleteCourses.join(', ')}</li>)}</ul>
        </div>
      )}

      <div className="card">
        <table>
          <thead><tr><th>Roll No</th><th>Student</th><th>Credits</th><th>SGPA</th><th>CGPA</th><th>Rank</th><th>Status</th><th>Report Card</th></tr></thead>
          <tbody>
            {results.map((r) => (
              <tr key={r.id}>
                <td>{r.rollNumber}</td><td>{r.studentName}</td><td>{r.earnedCredits}/{r.totalCredits}</td>
                <td>{r.sgpa}</td><td>{r.cgpa}</td><td>{r.rankInProgram ?? '-'}</td>
                <td><span className={`badge ${r.status === 'PASS' ? 'badge-pass' : r.status === 'INCOMPLETE' ? 'badge-warn' : 'badge-fail'}`}>{r.status}</span></td>
                <td><button className="btn btn-secondary btn-sm" onClick={() => downloadFile(`/reports/students/${r.studentId}/report-card?semesterId=${r.semesterId}`, `report-card-${r.rollNumber}.pdf`)}>PDF</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
