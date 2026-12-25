const TOKEN_KEY = 'snaplink_token';
const USER_KEY = 'snaplink_user';

export const getToken = () => localStorage.getItem(TOKEN_KEY);

export function getStoredUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY));
  } catch {
    return null;
  }
}

export function saveSession(token, user) {
  localStorage.setItem(TOKEN_KEY, token);
  saveUser(user);
}

export const saveUser = (user) => localStorage.setItem(USER_KEY, JSON.stringify(user));

export function clearSession() {
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(USER_KEY);
}
