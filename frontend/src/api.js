// All calls go to the API gateway; the gateway routes them to the right microservice.
export const BASE_URL = import.meta.env.VITE_API_URL || "http://localhost:8080";
export const STORAGE_KEY = "medicare_user";

export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

function getToken() {
  try {
    const stored = JSON.parse(localStorage.getItem(STORAGE_KEY));
    return stored ? stored.token : null;
  } catch {
    return null;
  }
}

async function request(method, path, body) {
  const headers = {};
  const token = getToken();
  if (token) headers.Authorization = `Bearer ${token}`;
  if (body !== undefined) headers["Content-Type"] = "application/json";

  let response;
  try {
    response = await fetch(BASE_URL + path, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError(0, `Cannot reach the server at ${BASE_URL}. Is the API gateway running?`);
  }

  let data = null;
  const text = await response.text();
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = text;
    }
  }

  if (!response.ok) {
    // token missing/expired -> go back to the login page
    if (response.status === 401 && token && !path.startsWith("/auth/")) {
      window.dispatchEvent(new Event("auth:logout"));
    }
    const message = (data && data.message) || `Request failed (${response.status})`;
    throw new ApiError(response.status, message);
  }
  return data;
}

export const api = {
  get: (path) => request("GET", path),
  post: (path, body) => request("POST", path, body),
  put: (path, body) => request("PUT", path, body),
  del: (path) => request("DELETE", path),
};
