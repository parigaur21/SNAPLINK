import { createContext, useContext } from 'react';

export const ToastContext = createContext(null);

/** Returns toast(message, type) where type is 'success', 'error' or 'info'. */
export const useToast = () => useContext(ToastContext);
