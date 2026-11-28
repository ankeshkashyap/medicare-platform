import { useCallback, useEffect, useState } from "react";
import { api } from "../api.js";
import { useAuth } from "../AuthContext.jsx";
import Notice from "../components/Notice.jsx";
import SlotsPanel from "../components/SlotsPanel.jsx";
import { formatMoney } from "../format.js";

const emptyDoctor = { name: "", specialization: "", facility: "", consultationFee: "", experienceYears: "" };

export default function Doctors() {
  const { isStaff } = useAuth();
  const [doctors, setDoctors] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState("");
  const [notice, setNotice] = useState(null);
  const [selected, setSelected] = useState(null);
  const [showAdd, setShowAdd] = useState(false);
  const [form, setForm] = useState(emptyDoctor);

  const notify = useCallback((type, text) => setNotice({ type, text }), []);

  const loadDoctors = useCallback(
    async (specialization) => {
      setLoading(true);
      try {
        const query = specialization ? `?specialization=${encodeURIComponent(specialization)}` : "";
        setDoctors(await api.get("/doctors" + query));
      } catch (e) {
        notify("error", e.message);
      } finally {
        setLoading(false);
      }
    },
    [notify]
  );

  useEffect(() => {
    loadDoctors("");
  }, [loadDoctors]);

  const applyFilter = (e) => {
    e.preventDefault();
    loadDoctors(search.trim());
  };

  const clearFilter = () => {
    setSearch("");
    loadDoctors("");
  };

  const change = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const addDoctor = async (e) => {
    e.preventDefault();
    try {
      await api.post("/doctors", {
        name: form.name.trim(),
        specialization: form.specialization.trim(),
        facility: form.facility.trim(),
        consultationFee: Number(form.consultationFee),
        experienceYears: form.experienceYears === "" ? null : Number(form.experienceYears),
      });
      notify("success", "Doctor added");
      setForm(emptyDoctor);
      setShowAdd(false);
      loadDoctors(search.trim());
    } catch (err) {
      notify("error", err.message);
    }
  };

  const deleteDoctor = async (doctor) => {
    if (!window.confirm(`Delete ${doctor.name} and all of the doctor's slots?`)) return;
    try {
      await api.del(`/doctors/${doctor.id}`);
      notify("success", `${doctor.name} deleted`);
      if (selected && selected.id === doctor.id) setSelected(null);
      loadDoctors(search.trim());
    } catch (err) {
      notify("error", err.message);
    }
  };

  return (
    <div>
      <div className="page-head">
        <h1>Doctors</h1>
        {isStaff && (
          <button className="btn btn-primary" onClick={() => setShowAdd(!showAdd)}>
            {showAdd ? "Close form" : "+ Add doctor"}
          </button>
        )}
      </div>

      <Notice notice={notice} onClose={() => setNotice(null)} />

      {showAdd && (
        <form className="card form" onSubmit={addDoctor}>
          <h3>New doctor</h3>
          <div className="grid-2">
            <label>
              Name
              <input name="name" value={form.name} onChange={change} required />
            </label>
            <label>
              Specialization
              <input name="specialization" value={form.specialization} onChange={change} required />
            </label>
            <label>
              Hospital / clinic
              <input name="facility" value={form.facility} onChange={change} required />
            </label>
            <label>
              Consultation fee
              <input
                name="consultationFee"
                type="number"
                min="0"
                step="0.01"
                value={form.consultationFee}
                onChange={change}
                required
              />
            </label>
            <label>
              Experience (years)
              <input name="experienceYears" type="number" min="0" value={form.experienceYears} onChange={change} />
            </label>
          </div>
          <button className="btn btn-primary">Save doctor</button>
        </form>
      )}

      <form className="toolbar" onSubmit={applyFilter}>
        <input
          placeholder="Filter by specialization, e.g. Cardiology"
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <button className="btn btn-outline">Search</button>
        {search && (
          <button type="button" className="btn btn-outline" onClick={clearFilter}>
            Clear
          </button>
        )}
      </form>

      {loading ? (
        <p className="muted">Loading doctors...</p>
      ) : doctors.length === 0 ? (
        <p className="muted">No doctors found.</p>
      ) : (
        <div className="cards">
          {doctors.map((d) => (
            <div key={d.id} className={selected && selected.id === d.id ? "card doctor selected" : "card doctor"}>
              <h3>{d.name}</h3>
              <p className="spec">{d.specialization}</p>
              <p className="muted">{d.facility}</p>
              <p className="muted">
                {d.experienceYears != null ? `${d.experienceYears} years experience` : "Experience not listed"}
              </p>
              <p className="fee">Fee: {formatMoney(d.consultationFee)}</p>
              <div className="row">
                <button className="btn btn-primary btn-small" onClick={() => setSelected(d)}>
                  View slots
                </button>
                {isStaff && (
                  <button className="btn btn-danger btn-small" onClick={() => deleteDoctor(d)}>
                    Delete
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}

      {selected && <SlotsPanel key={selected.id} doctor={selected} onClose={() => setSelected(null)} notify={notify} />}
    </div>
  );
}
