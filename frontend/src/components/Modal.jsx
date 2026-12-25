import { useEffect, useRef } from 'react';
import { X } from 'lucide-react';

/** Uses the native <dialog>, which traps focus, closes on Escape and returns focus when closed. */
export default function Modal({ title, onClose, children }) {
  const dialog = useRef(null);

  useEffect(() => {
    const element = dialog.current;
    if (!element.open) element.showModal();
    // showModal focuses the first button (Close), so move to the first field if there is one
    element.querySelector('input')?.focus();
    return () => element.close();
  }, []);

  return (
    <dialog
      ref={dialog}
      className="modal"
      aria-labelledby="modal-title"
      onCancel={(e) => {
        e.preventDefault();
        onClose();
      }}
    >
      <div className="modal-header">
        <h2 id="modal-title">{title}</h2>
        <button type="button" className="btn-icon" onClick={onClose} aria-label="Close">
          <X size={18} />
        </button>
      </div>
      {children}
    </dialog>
  );
}
