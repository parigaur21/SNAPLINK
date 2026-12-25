import { useState } from 'react';
import Modal from './Modal';
import { errorMessage } from '../services/api';
import { fromLocalInput, toLocalInput } from '../utils/format';

/** Creates a link, or edits one when `link` is given. */
export default function LinkFormModal({ link, onSubmit, onClose }) {
  const editing = Boolean(link);
  const originalExpiry = toLocalInput(link?.expiresAt);
  const [originalUrl, setOriginalUrl] = useState(link?.originalUrl ?? '');
  const [customAlias, setCustomAlias] = useState(link?.customAlias ?? '');
  const [expiresAt, setExpiresAt] = useState(originalExpiry);
  const [active, setActive] = useState(link?.active ?? true);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    try {
      await onSubmit({
        originalUrl,
        customAlias: customAlias || null,
        // The input drops seconds, so an untouched date is sent back exactly as it was
        expiresAt: expiresAt === originalExpiry ? (link?.expiresAt ?? null) : fromLocalInput(expiresAt),
        ...(editing && { active }),
      });
    } catch (err) {
      setError(errorMessage(err, 'Could not save the link'));
      setSaving(false);
    }
  };

  return (
    <Modal title={editing ? 'Edit link' : 'New short link'} onClose={onClose}>
      <form onSubmit={handleSubmit}>
        <div className="modal-body">
          {error && <p className="form-alert" role="alert">{error}</p>}
          <div className="form-group">
            <label htmlFor="originalUrl">Destination URL</label>
            <input id="originalUrl" type="url" className="form-input" placeholder="https://example.com/a-very-long-address"
              value={originalUrl} onChange={(e) => setOriginalUrl(e.target.value)} maxLength={2048} required />
          </div>
          <div className="form-group">
            <label htmlFor="customAlias">Custom alias (optional)</label>
            <input id="customAlias" type="text" className="form-input" placeholder="summer-sale" value={customAlias}
              onChange={(e) => setCustomAlias(e.target.value)} minLength={3} maxLength={20} pattern="[a-zA-Z0-9_\-]+"
              title="Letters, numbers, hyphens and underscores" aria-describedby="alias-hint" />
            <span id="alias-hint" className="form-hint">3–20 letters, numbers, hyphens or underscores. Capitals matter.</span>
          </div>
          <div className="form-group">
            <label htmlFor="expiresAt">Expires (optional)</label>
            <input id="expiresAt" type="datetime-local" className="form-input" value={expiresAt}
              onChange={(e) => setExpiresAt(e.target.value)} />
          </div>
          {editing && (
            <label className="checkbox">
              <input type="checkbox" checked={active} onChange={(e) => setActive(e.target.checked)} />
              Link is active
            </label>
          )}
        </div>
        <div className="modal-footer">
          <button type="button" className="btn btn-secondary" onClick={onClose}>Cancel</button>
          <button type="submit" className="btn btn-primary" disabled={saving}>
            {saving ? 'Saving…' : editing ? 'Save changes' : 'Create link'}
          </button>
        </div>
      </form>
    </Modal>
  );
}
