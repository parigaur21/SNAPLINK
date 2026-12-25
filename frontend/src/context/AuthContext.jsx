import { useCallback, useEffect, useMemo, useState } from 'react';
import authService from '../services/authService';
import { AuthContext } from '../hooks/useAuth';
import { clearSession, getStoredUser, getToken, saveSession, saveUser } from '../utils/session';

export function AuthProvider({ children }) {
  // Reading storage up front means a refresh never flashes the login page
  const [user, setUser] = useState(() => (getToken() ? getStoredUser() : null));

  const logout = useCallback(() => {
    clearSession();
    setUser(null);
  }, []);

  useEffect(() => {
    window.addEventListener('snaplink:session-ended', logout);
    return () => window.removeEventListener('snaplink:session-ended', logout);
  }, [logout]);

  const start = useCallback(({ data }) => {
    saveSession(data.token, data.user);
    setUser(data.user);
  }, []);

  const value = useMemo(
    () => ({
      user,
      isAuthenticated: Boolean(user),
      login: async (email, password) => start(await authService.login(email, password)),
      register: async (name, email, password) => start(await authService.register(name, email, password)),
      logout,
      updateUser: (updated) => {
        saveUser(updated);
        setUser(updated);
      },
    }),
    [user, start, logout]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
