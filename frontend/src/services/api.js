import axios from 'axios';
import { clearSession, getToken } from '../utils/session';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || 'http://localhost:8080',
});

api.interceptors.request.use((config) => {
  const token = getToken();
  if (token) config.headers.Authorization = `Bearer ${token}`;
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    // A 401 from /auth/login means "wrong password", not "your session ended"
    const isSignIn = error.config?.url?.startsWith('/auth/');
    if (error.response?.status === 401 && !isSignIn) {
      clearSession();
      window.dispatchEvent(new Event('snaplink:session-ended'));
    }
    return Promise.reject(error);
  }
);

/** The message to show: a field error first, then the server's message, then the fallback. */
export function errorMessage(error, fallback) {
  if (!error.response) return 'Cannot reach the server. Check your connection and try again.';
  const { data, message } = error.response.data ?? {};
  if (data && typeof data === 'object') return Object.values(data)[0] ?? fallback;
  return message || fallback;
}

export default api;
