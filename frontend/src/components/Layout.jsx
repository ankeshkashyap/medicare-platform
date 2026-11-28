import { NavLink, Navigate, Outlet } from "react-router-dom";
import { useAuth } from "../AuthContext.jsx";

export default function Layout() {
  const { user, logout, isStaff } = useAuth();

  // not logged in -> login page
  if (!user) return <Navigate to="/login" replace />;

  return (
    <>
      <header className="navbar">
        <div className="navbar-inner">
          <span className="brand">MediCare</span>
          <nav className="nav-links">
            <NavLink to="/doctors">Doctors</NavLink>
            <NavLink to="/appointments">{isStaff ? "Appointments" : "My appointments"}</NavLink>
            <NavLink to="/invoices">{isStaff ? "Invoices" : "My invoices"}</NavLink>
          </nav>
          <div className="user-box">
            <span className="user-name">{user.username}</span>
            <span className={`badge role-${user.role.toLowerCase()}`}>{user.role}</span>
            <button className="btn btn-outline btn-small" onClick={logout}>
              Logout
            </button>
          </div>
        </div>
      </header>
      <main className="container">
        <Outlet />
      </main>
    </>
  );
}
