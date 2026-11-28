import { useState } from "react";
import { Navigate, useNavigate } from "react-router-dom";
import { api } from "../api.js";
import { useAuth } from "../AuthContext.jsx";
import Notice from "../components/Notice.jsx";

export default function AuthPage() {
  const { user, login } = useAuth();
  const navigate = useNavigate();
  const [mode, setMode] = useState("login");
  const [form, setForm] = useState({ username: "", password: "", role: "PATIENT" });
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState(null);

  if (user) return <Navigate to="/doctors" replace />;

  const change = (e) => setForm({ ...form, [e.target.name]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setNotice(null);
    try {
      const path = mode === "login" ? "/auth/login" : "/auth/register";
      const body =
        mode === "login"
          ? { username: form.username, password: form.password }
          : { username: form.username, password: form.password, role: form.role };
      const data = await api.post(path, body);
      login(data);
      navigate("/doctors", { replace: true });
    } catch (err) {
      setNotice({ type: "error", text: err.message });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth-wrap">
      <div className="auth-card">
        <h1>MediCare Health Alliances</h1>
        <p className="muted">Patient consultation and scheduling platform</p>

        <div className="tabs">
          <button type="button" className={mode === "login" ? "tab active" : "tab"} onClick={() => setMode("login")}>
            Login
          </button>
          <button
            type="button"
            className={mode === "register" ? "tab active" : "tab"}
            onClick={() => setMode("register")}
          >
            Register
          </button>
        </div>

        <Notice notice={notice} onClose={() => setNotice(null)} />

        <form onSubmit={submit} className="form">
          <label>
            Username
            <input name="username" value={form.username} onChange={change} required minLength={3} autoFocus />
          </label>
          <label>
            Password
            <input
              name="password"
              type="password"
              value={form.password}
              onChange={change}
              required
              minLength={mode === "register" ? 6 : 1}
            />
          </label>
          {mode === "register" && (
            <label>
              Role
              <select name="role" value={form.role} onChange={change}>
                <option value="PATIENT">Patient</option>
                <option value="DOCTOR">Doctor</option>
                <option value="ADMIN">Admin</option>
              </select>
            </label>
          )}
          <button className="btn btn-primary" disabled={busy}>
            {busy ? "Please wait..." : mode === "login" ? "Login" : "Create account"}
          </button>
        </form>

        {mode === "login" && <p className="hint">Default admin: admin / admin123</p>}
      </div>
    </div>
  );
}
