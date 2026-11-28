import { useCallback, useEffect, useState } from "react";
import { api } from "../api.js";
import { useAuth } from "../AuthContext.jsx";
import Notice from "../components/Notice.jsx";
import StatusBadge from "../components/StatusBadge.jsx";
import { formatMoney } from "../format.js";

export default function Invoices() {
  const { isStaff } = useAuth();
  const [items, setItems] = useState([]);
  const [loading, setLoading] = useState(true);
  const [notice, setNotice] = useState(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      if (isStaff) {
        setItems(await api.get("/billing/invoices"));
      } else {
        // a patient sees the invoices of his own appointments
        const appointments = await api.get("/appointments/my");
        const ids = appointments.filter((a) => a.invoiceId).map((a) => a.invoiceId);
        setItems(await Promise.all(ids.map((id) => api.get(`/billing/invoices/${id}`))));
      }
    } catch (e) {
      setNotice({ type: "error", text: e.message });
    } finally {
      setLoading(false);
    }
  }, [isStaff]);

  useEffect(() => {
    load();
  }, [load]);

  const pay = async (invoice) => {
    if (!window.confirm(`Pay invoice #${invoice.id} (total ${formatMoney(invoice.totalAmount)})?`)) return;
    try {
      await api.put(`/billing/invoices/${invoice.id}/pay`);
      setNotice({ type: "success", text: `Invoice #${invoice.id} paid.` });
      load();
    } catch (err) {
      setNotice({ type: "error", text: err.message });
    }
  };

  const pending = items
    .filter((i) => i.status === "PENDING")
    .reduce((sum, i) => sum + Number(i.totalAmount || 0), 0);

  return (
    <div>
      <div className="page-head">
        <h1>{isStaff ? "Invoices" : "My invoices"}</h1>
        <button className="btn btn-outline" onClick={load}>
          Refresh
        </button>
      </div>

      <Notice notice={notice} onClose={() => setNotice(null)} />

      {loading ? (
        <p className="muted">Loading invoices...</p>
      ) : items.length === 0 ? (
        <p className="muted">No invoices yet. An invoice is created when a doctor completes an appointment.</p>
      ) : (
        <>
          <p className="summary">
            Pending amount: <strong>{formatMoney(pending)}</strong>
          </p>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Invoice</th>
                  <th>Appointment</th>
                  <th>Patient</th>
                  <th>Doctor</th>
                  <th className="num">Fee</th>
                  <th className="num">Service charge</th>
                  <th className="num">Tax</th>
                  <th className="num">Total</th>
                  <th>Status</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {items.map((i) => (
                  <tr key={i.id}>
                    <td>#{i.id}</td>
                    <td>#{i.appointmentId}</td>
                    <td>{i.patientName}</td>
                    <td>{i.doctorName}</td>
                    <td className="num">{formatMoney(i.consultationFee)}</td>
                    <td className="num">{formatMoney(i.serviceCharge)}</td>
                    <td className="num">{formatMoney(i.taxAmount)}</td>
                    <td className="num">
                      <strong>{formatMoney(i.totalAmount)}</strong>
                    </td>
                    <td>
                      <StatusBadge status={i.status} />
                    </td>
                    <td>
                      {i.status === "PENDING" && (
                        <button className="btn btn-primary btn-small" onClick={() => pay(i)}>
                          Pay
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}
    </div>
  );
}
