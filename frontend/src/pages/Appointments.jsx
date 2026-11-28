import { useCallback, useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../api.js";
import { useAuth } from "../AuthContext.jsx";
import Notice from "../components/Notice.jsx";
import StatusBadge from "../components/StatusBadge.jsx";
import { formatDate, formatTime } from "../format.js";

export default function Appointments() {
  const { isStaff } = useAuth();
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [notice, setNotice] = useState(null);
  const [search, setSearch] = useState("");
  const [statusFilter, setStatusFilter] = useState("ALL");

  const load = useCallback(async (patientName) => {
    setLoading(true);
    try {
      // patients only see their own bookings, ADMIN / DOCTOR see everything
      let path = isStaff ? "/appointments" : "/appointments/my";
      if (isStaff && patientName) path += `?patientName=${encodeURIComponent(patientName)}`;
      setItems(await api.get(path));
    } catch (e) {
      setNotice({ type: "error", text: e.message });
    } finally {
      setLoading(false);
    }
  }, [isStaff]);

  useEffect(() => {
    load("");
  }, [load]);

  const applySearch = (e) => {
    e.preventDefault();
    load(search.trim());
  };

  const cancel = async (a) => {
    if (!window.confirm(`Cancel appointment #${a.id} with ${a.doctorName}?`)) return;
    try {
      await api.put(`/appointments/${a.id}/cancel`);
      setNotice({ type: "success", text: `Appointment #${a.id} cancelled. The slot is free again.` });
      load(search.trim());
    } catch (err) {
      setNotice({ type: "error", text: err.message });
    }
  };

  const complete = async (a) => {
    if (!window.confirm(`Mark appointment #${a.id} as completed and create the invoice?`)) return;
    try {
      const updated = await api.put(`/appointments/${a.id}/complete`);
      setNotice({ type: "success", text: `Appointment #${a.id} completed. Invoice #${updated.invoiceId} created.` });
      load(search.trim());
    } catch (err) {
      setNotice({ type: "error", text: err.message });
    }
  };

  const visible = items.filter((a) => statusFilter === "ALL" || a.status === statusFilter);

  return (
    <div>
      <div className="page-head">
        <h1>{isStaff ? "Appointments" : "My appointments"}</h1>
      </div>

      <Notice notice={notice} onClose={() => setNotice(null)} />

      <div className="toolbar">
        {isStaff && (
          <form className="row" onSubmit={applySearch}>
            <input placeholder="Search by patient name" value={search} onChange={(e) => setSearch(e.target.value)} />
            <button className="btn btn-outline">Search</button>
          </form>
        )}
        <label className="inline">
          Status
          <select value={statusFilter} onChange={(e) => setStatusFilter(e.target.value)}>
            <option value="ALL">All</option>
            <option value="BOOKED">Booked</option>
            <option value="COMPLETED">Completed</option>
            <option value="CANCELLED">Cancelled</option>
          </select>
        </label>
        <button className="btn btn-outline" onClick={() => load(search.trim())}>
          Refresh
        </button>
      </div>

      {loading ? (
        <p className="muted">Loading appointments...</p>
      ) : visible.length === 0 ? (
        <p className="muted">No appointments found. Book one from the Doctors page.</p>
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>#</th>
                <th>Patient</th>
                <th>Doctor</th>
                <th>Date</th>
                <th>Time</th>
                <th>Reason</th>
                <th>Status</th>
                <th>Invoice</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {visible.map((a) => (
                <tr key={a.id}>
                  <td>{a.id}</td>
                  <td>{a.patientName}</td>
                  <td>{a.doctorName}</td>
                  <td>{formatDate(a.appointmentDate)}</td>
                  <td>
                    {formatTime(a.startTime)} - {formatTime(a.endTime)}
                  </td>
                  <td>{a.reason || "-"}</td>
                  <td>
                    <StatusBadge status={a.status} />
                  </td>
                  <td>{a.invoiceId ? <Link to="/invoices">#{a.invoiceId}</Link> : "-"}</td>
                  <td>
                    {a.status === "BOOKED" && (
                      <div className="row">
                        {isStaff && (
                          <button className="btn btn-primary btn-small" onClick={() => complete(a)}>
                            Complete
                          </button>
                        )}
                        <button className="btn btn-danger btn-small" onClick={() => cancel(a)}>
                          Cancel
                        </button>
                      </div>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
