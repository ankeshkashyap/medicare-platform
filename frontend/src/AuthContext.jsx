import { createContext, useCallback, useContext, useEffect, useState } from "react";
import { STORAGE_KEY } from "./api.js";

const AuthContext = createContext(null);

function loadUser() {
  try {
    return JSON.parse(localStorage.getItem(STORAGE_KEY));
  } catch {
    return null;
  }
}

export function AuthProvider({ children }) {
  const [user, setUser] = useState(loadUser);

  const login = useCallback((data) => {
    const u = { token: data.token, username: data.username, role: data.role };
    localStorage.setItem(STORAGE_KEY, JSON.stringify(u));
    setUser(u);
  }, []);

  const logout = useCallback(() => {
    localStorage.removeItem(STORAGE_KEY);
    setUser(null);
  }, []);

  // api.js fires this event when the gateway answers 401 (expired token)
  useEffect(() => {
    window.addEventListener("auth:logout", logout);
    return () => window.removeEventListener("auth:logout", logout);
  }, [logout]);

  const isStaff = !!user && (user.role === "ADMIN" || user.role === "DOCTOR");

  return <AuthContext.Provider value={{ user, login, logout, isStaff }}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  return useContext(AuthContext);
}
