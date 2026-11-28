import { useCallback, useEffect, useState } from "react";
import { api } from "../api.js";
import { useAuth } from "../AuthContext.jsx";
import { formatDate, formatTime, todayIso } from "../format.js";

// Shows the time slots of one doctor. Everybody can book a free slot,
// ADMIN / DOCTOR can also add new slots.
export default function SlotsPanel({ doctor, onClose, notify }) {
  const { user, isStaff } = useAuth();
  const [slots, setSlots] = useState([]);
  const [loading, setLoading] = useState(true);
  const [date, setDate] = useState("");
  const [availableOnly, setAvailableOnly] = useState(true);
  const [slotForm, setSlotForm] = useState({ slotDate: "", startTime: "", endTime: "" });
  const [booking, setBooking] = useState(null); // the slot the user is about to book
  const [patientName, setPatientName] = useState(user.username);
  const [reason, setReason] = useState("");
  const [busy, setBusy] = useState(false);

  const loadSlots = useCallback(async () => {
    setLoading(true);
    try {
      const params = new URLSearchParams();
      if (date) params.set("date", date);
      if (availableOnly) params.set("availableOnly", "true");
      const qs = params.toString();
      setSlots(await api.get(`/doctors/${doctor.id}/slots${qs ? "?" + qs : ""}`));
    } catch (e) {
      notify("error", e.message);
    } finally {
      setLoading(false);
    }
  }, [doctor.id, date, availableOnly, notify]);

  useEffect(() => {
    loadSlots();
  }, [loadSlots]);

  const addSlot = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await api.post(`/doctors/${doctor.id}/slots`, slotForm);
      notify("success", "Slot added");
      setSlotForm({ slotDate: slotForm.slotDate, startTime: "", endTime: "" });
      await loadSlots();
    } catch (err) {
      notify("error", err.message);
    } finally {
      setBusy(false);
    }
  };

  const book = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      const appointment = await api.post("/appointments", {
        patientName: patientName.trim(),
        doctorId: doctor.id,
        slotId: booking.id,
        reason: reason.trim(),
      });
      notify(
        "success",
        `Appointment #${appointment.id} booked with ${doctor.name} on ${formatDate(appointment.appointmentDate)} at ${formatTime(
          appointment.startTime
        )}`
      );
      setBooking(null);
      setReason("");
      await loadSlots();
    } catch (err) {
      notify("error", err.message);
      await loadSlots(); // the slot may have been taken by someone else
      setBooking(null);
    } finally {
      setBusy(false);
    }
  };

  // group slots by date
  const grouped = slots.reduce((acc, slot) => {
    (acc[slot.slotDate] = acc[slot.slotDate] || []).push(slot);
    return acc;
  }, {});
  const dates = Object.keys(grouped).sort();

  return (
    <section className="card panel">
      <div className="panel-head">
        <div>
          <h2>{doctor.name}</h2>
          <p className="muted">
            {doctor.specialization} &middot; {doctor.facility}
          </p>
        </div>
        <button className="btn btn-outline btn-small" onClick={onClose}>
          Close
        </button>
      </div>

      <div className="toolbar">
        <label className="inline">
          Date
          <input type="date" value={date} onChange={(e) => setDate(e.target.value)} />
        </label>
        {date && (
          <button className="btn btn-outline btn-small" onClick={() => setDate("")}>
            All dates
          </button>
        )}
        <label className="inline checkbox">
          <input type="checkbox" checked={availableOnly} onChange={(e) => setAvailableOnly(e.target.checked)} />
          Only free slots
        </label>
      </div>

      {loading ? (
        <p className="muted">Loading slots...</p>
      ) : dates.length === 0 ? (
        <p className="muted">No slots found.</p>
      ) : (
        dates.map((d) => (
          <div key={d} className="slot-day">
            <h4>{formatDate(d)}</h4>
            <div className="slot-list">
              {grouped[d].map((slot) => (
                <div key={slot.id} className={slot.booked ? "slot slot-booked" : "slot"}>
                  <span>
                    {formatTime(slot.startTime)} - {formatTime(slot.endTime)}
                  </span>
                  {slot.booked ? (
                    <span className="badge status-booked">Booked</span>
                  ) : (
                    <button className="btn btn-primary btn-small" onClick={() => setBooking(slot)}>
                      Book
                    </button>
                  )}
                </div>
              ))}
            </div>
          </div>
        ))
      )}

      {booking && (
        <form className="form booking-form" onSubmit={book}>
          <h3>
            Book {formatDate(booking.slotDate)}, {formatTime(booking.startTime)} - {formatTime(booking.endTime)}
          </h3>
          <label>
            Patient name
            <input value={patientName} onChange={(e) => setPatientName(e.target.value)} required />
          </label>
          <label>
            Reason for visit
            <input value={reason} onChange={(e) => setReason(e.target.value)} placeholder="e.g. Chest pain, check-up" />
          </label>
          <div className="row">
            <button className="btn btn-primary" disabled={busy}>
              {busy ? "Booking..." : "Confirm booking"}
            </button>
            <button type="button" className="btn btn-outline" onClick={() => setBooking(null)}>
              Cancel
            </button>
          </div>
        </form>
      )}

      {isStaff && (
        <form className="form add-slot" onSubmit={addSlot}>
          <h3>Add a slot</h3>
          <div className="row wrap">
            <label>
              Date
              <input
                type="date"
                min={todayIso()}
                value={slotForm.slotDate}
                onChange={(e) => setSlotForm({ ...slotForm, slotDate: e.target.value })}
                required
              />
            </label>
            <label>
              From
              <input
                type="time"
                value={slotForm.startTime}
                onChange={(e) => setSlotForm({ ...slotForm, startTime: e.target.value })}
                required
              />
            </label>
            <label>
              To
              <input
                type="time"
                value={slotForm.endTime}
                onChange={(e) => setSlotForm({ ...slotForm, endTime: e.target.value })}
                required
              />
            </label>
            <button className="btn btn-primary" disabled={busy}>
              Add slot
            </button>
          </div>
        </form>
      )}
    </section>
  );
}
