import React, { useEffect, useState } from 'react';
import api from '../api';

export default function DashboardPage({ user }) {
  const [data, setData] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    const endpoint = user.role === 'ADMIN' ? '/dashboard/admin' : user.role === 'TEACHER' ? '/dashboard/teacher' : '/dashboard/student';
    api.get(endpoint).then((res) => setData(res.data)).catch((err) => setError(err.response?.data?.message || 'Failed to load dashboard'));
  }, [user.role]);

  if (error) return <div className="alert alert-error">{error}</div>;
  if (!data) return <div className="card">Loading dashboard...</div>;

  if (user.role === 'ADMIN') {
    return (
      <div>
        <h2>Admin Dashboard</h2>
        <div className="grid">
          <div className="stat-card"><div className="stat-label">Total Students</div><div className="stat-value">{data.totalStudents}</div></div>
          <div className="stat-card"><div className="stat-label">Total Teachers</div><div className="stat-value">{data.totalTeachers}</div></div>
          <div className="stat-card"><div className="stat-label">Courses</div><div className="stat-value">{data.totalCourses}</div></div>
          <div className="stat-card"><div className="stat-label">Latest Pass %</div><div className="stat-value">{data.latestPassPercentage}%</div></div>
          <div className="stat-card"><div className="stat-label">Attendance Shortages</div><div className="stat-value">{data.attendanceShortageCount}</div></div>
          <div className="stat-card"><div className="stat-label">Pending Results</div><div className="stat-value">{data.pendingResultsCount}</div></div>
        </div>
      </div>
    );
  }

  if (user.role === 'TEACHER') {
    return (
      <div>
        <h2>Teacher Dashboard</h2>
        <div className="grid">
          <div className="stat-card"><div className="stat-label">Assigned Courses</div><div className="stat-value">{data.assignedOfferingsCount}</div></div>
          <div className="stat-card"><div className="stat-label">Pending Marks Offerings</div><div className="stat-value">{data.pendingMarksOfferingsCount}</div></div>
          <div className="stat-card"><div className="stat-label">Today's Attendance Sessions</div><div className="stat-value">{data.todayAttendanceSessionsCount}</div></div>
        </div>
        <div className="card">
          <h3>My Assigned Course Offerings</h3>
          <table>
            <thead><tr><th>Code</th><th>Title</th><th>Program</th><th>Semester</th><th>Section</th></tr></thead>
            <tbody>
              {data.offerings.map((o) => (
                <tr key={o.id}>
                  <td>{o.courseCode}</td><td>{o.courseTitle}</td><td>{o.programCode}</td>
                  <td>{o.academicYear} (Sem {o.termNumber})</td><td>{o.section}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    );
  }

  return (
    <div>
      <h2>Student Dashboard — {data.fullName} ({data.rollNumber})</h2>
      <div className="grid">
        <div className="stat-card"><div className="stat-label">Current SGPA</div><div className="stat-value">{data.currentSgpa}</div></div>
        <div className="stat-card"><div className="stat-label">Current CGPA</div><div className="stat-value">{data.currentCgpa}</div></div>
      </div>
      <div className="card">
        <h3>Attendance by Course</h3>
        <table>
          <thead><tr><th>Course</th><th>Present / Total</th><th>Percentage</th><th>Status</th></tr></thead>
          <tbody>
            {data.attendance.map((a) => (
              <tr key={a.offeringId}>
                <td>{a.courseCode} — {a.courseTitle}</td>
                <td>{a.presentOrLate} / {a.totalSessions}</td>
                <td>{a.percentage}%</td>
                <td>{a.shortage ? <span className="badge badge-fail">SHORTAGE</span> : <span className="badge badge-pass">OK</span>}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
