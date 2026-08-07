import { createContext, useContext, useState, useEffect, useCallback } from 'react';
import authService from '../services/authService';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [token, setToken] = useState(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const storedToken = localStorage.getItem('snaplink_token');
    const storedUser = localStorage.getItem('snaplink_user');
    if (storedToken && storedUser) {
      setToken(storedToken);
      setUser(JSON.parse(storedUser));
    }
    setLoading(false);
  }, []);

  const login = useCallback(async (email, password) => {
    const result = await authService.login(email, password);
    const { token: jwt, name, email: userEmail } = result.data;
    localStorage.setItem('snaplink_token', jwt);
    localStorage.setItem('snaplink_user', JSON.stringify({ name, email: userEmail }));
    setToken(jwt);
    setUser({ name, email: userEmail });
    return result;
  }, []);

  const register = useCallback(async (name, email, password) => {
    const result = await authService.register(name, email, password);
    const { token: jwt, name: userName, email: userEmail } = result.data;
    localStorage.setItem('snaplink_token', jwt);
    localStorage.setItem('snaplink_user', JSON.stringify({ name: userName, email: userEmail }));
    setToken(jwt);
    setUser({ name: userName, email: userEmail });
    return result;
  }, []);

  const logout = useCallback(() => {
    localStorage.removeItem('snaplink_token');
    localStorage.removeItem('snaplink_user');
    setToken(null);
    setUser(null);
  }, []);

  const updateUser = useCallback((updatedUser) => {
    setUser(updatedUser);
    localStorage.setItem('snaplink_user', JSON.stringify(updatedUser));
  }, []);

  const isAuthenticated = !!token;

  return (
    <AuthContext.Provider value={{ user, token, loading, isAuthenticated, login, register, logout, updateUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within an AuthProvider');
  }
  return context;
}
