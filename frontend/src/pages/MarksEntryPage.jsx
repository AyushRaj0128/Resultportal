import React, { useEffect, useState } from 'react';
import api, { downloadFile } from '../api';

export default function MarksEntryPage({ user }) {
  const [offerings, setOfferings] = useState([]);
  const [selectedId, setSelectedId] = useState('');
  const [grid, setGrid] = useState(null);
  const [stats, setStats] = useState(null);
  const [edits, setEdits] = useState({});
  const [msg, setMsg] = useState('');
  const [err, setErr] = useState('');

  useEffect(() => {
    const url = user.role === 'TEACHER' ? '/teachers/me/offerings' : '/offerings';
    api.get(url).then((r) => {
      setOfferings(r.data);
      if (r.data.length > 0) setSelectedId(String(r.data[0].id));
    });
  }, [user.role]);

  const loadGrid = async (id) => {
    if (!id) return;
    setErr('');
    try {
      const [g, s] = await Promise.all([api.get(`/offerings/${id}/marks`), api.get(`/offerings/${id}/stats`)]);
      setGrid(g.data);
      setStats(s.data);
      setEdits({});
    } catch (ex) {
      setErr(ex.response?.data?.message || 'Failed to load marks');
    }
  };

  useEffect(() => { if (selectedId) loadGrid(selectedId); }, [selectedId]);

  const setCell = (enrollmentId, componentId, value, absent, version) => {
    const key = `${enrollmentId}_${componentId}`;
    setEdits((prev) => ({
      ...prev,
      [key]: { enrollmentId, componentId, marksObtained: absent ? null : Number(value), absent, version }
    }));
  };

  const saveAll = async () => {
    const entries = Object.values(edits);
    if (entries.length === 0) return;
    setErr(''); setMsg('');
    try {
      await api.put(`/offerings/${selectedId}/marks`, { entries, reason: 'UI Marks Entry' });
      setMsg(`Saved ${entries.length} mark entries.`);
      loadGrid(selectedId);
    } catch (ex) {
      setErr(ex.response?.data?.message || 'Failed to save marks');
    }
  };

  const uploadCsv = async (e) => {
    const file = e.target.files[0];
    if (!file) return;
    const fd = new FormData();
    fd.append('file', file);
    try {
      const { data } = await api.post(`/offerings/${selectedId}/marks/import`, fd);
      setMsg(`Imported ${data.importedCount} marks. Errors: ${data.errors.length}`);
      loadGrid(selectedId);
    } catch (ex) {
      setErr(ex.response?.data?.message || 'CSV upload failed');
    }
  };

  return (
    <div>
      <h2>Marks Entry</h2>
      {msg && <div className="alert alert-success">{msg}</div>}
      {err && <div className="alert alert-error">{err}</div>}

      <div className="card" style={{ display: 'flex', gap: 12, alignItems: 'center', flexWrap: 'wrap' }}>
        <select value={selectedId} onChange={(e) => setSelectedId(e.target.value)} style={{ maxWidth: 360 }}>
          {offerings.map((o) => <option key={o.id} value={o.id}>{o.courseCode} — {o.courseTitle} ({o.semesterStatus})</option>)}
        </select>
        <button className="btn" onClick={saveAll} disabled={Object.keys(edits).length === 0}>Save Changes ({Object.keys(edits).length})</button>
        <label className="btn btn-secondary" style={{ cursor: 'pointer' }}>
          Import CSV <input type="file" accept=".csv" onChange={uploadCsv} style={{ display: 'none' }} />
        </label>
        {selectedId && (
          <>
            <button className="btn btn-secondary" onClick={() => downloadFile(`/reports/offerings/${selectedId}/course-report?format=pdf`, `course-${selectedId}.pdf`)}>Course PDF</button>
            <button className="btn btn-secondary" onClick={() => downloadFile(`/reports/offerings/${selectedId}/course-report?format=xlsx`, `course-${selectedId}.xlsx`)}>Course Excel</button>
          </>
        )}
      </div>

      {stats && (
        <div className="grid">
          <div className="stat-card"><div className="stat-label">Average %</div><div className="stat-value">{stats.averagePercent}%</div></div>
          <div className="stat-card"><div className="stat-label">Highest %</div><div className="stat-value">{stats.highestPercent}%</div></div>
          <div className="stat-card"><div className="stat-label">Lowest %</div><div className="stat-value">{stats.lowestPercent}%</div></div>
          <div className="stat-card"><div className="stat-label">Pass %</div><div className="stat-value">{stats.passPercentage}%</div></div>
        </div>
      )}

      {grid && (
        <div className="card" style={{ overflowX: 'auto' }}>
          <table>
            <thead>
              <tr>
                <th>Roll No</th><th>Student</th>
                {grid.components.map((c) => <th key={c.id}>{c.name} (/{c.maxMarks}, {c.weightage}%)</th>)}
              </tr>
            </thead>
            <tbody>
              {grid.rows.map((row) => (
                <tr key={row.enrollmentId}>
                  <td>{row.rollNumber}</td><td>{row.studentName}</td>
                  {grid.components.map((c) => {
                    const key = `${row.enrollmentId}_${c.id}`;
                    const cell = row.marksByComponent[c.id];
                    const edited = edits[key];
                    const val = edited ? (edited.absent ? '' : edited.marksObtained ?? '') : (cell?.absent ? '' : cell?.marksObtained ?? '');
                    const isAbs = edited ? edited.absent : (cell?.absent || false);
                    return (
                      <td key={c.id}>
                        <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
                          <input
                            type="number" step="0.01" min="0" max={c.maxMarks} disabled={isAbs}
                            value={val} style={{ width: 80 }}
                            onChange={(e) => setCell(row.enrollmentId, c.id, e.target.value, false, cell?.version)}
                          />
                          <label style={{ fontSize: 11, display: 'flex', alignItems: 'center', gap: 2 }}>
                            <input type="checkbox" checked={isAbs} style={{ width: 'auto' }}
                              onChange={(e) => setCell(row.enrollmentId, c.id, 0, e.target.checked, cell?.version)} /> ABS
                          </label>
                        </div>
                      </td>
                    );
                  })}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
