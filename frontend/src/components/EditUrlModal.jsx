import { useState } from 'react';

export default function EditUrlModal({ url, onClose, onUpdate }) {
  const [originalUrl, setOriginalUrl] = useState(url.originalUrl);
  const [customAlias, setCustomAlias] = useState(url.customAlias || '');
  const [expiresAt, setExpiresAt] = useState(
    url.expiresAt ? url.expiresAt.slice(0, 16) : ''
  );
  const [active, setActive] = useState(url.active);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setLoading(true);
    try {
      await onUpdate(url.id, {
        originalUrl,
        customAlias: customAlias || undefined,
        expiresAt: expiresAt ? expiresAt + ':00' : undefined,
        active,
      });
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="modal-overlay" onClick={onClose}>
      <div className="modal" onClick={(e) => e.stopPropagation()}>
        <div className="modal-header">
          <h2>Edit URL</h2>
          <button className="btn-icon" onClick={onClose}>✕</button>
        </div>
        <form onSubmit={handleSubmit}>
          <div className="modal-body">
            <div className="form-group">
              <label htmlFor="editOriginalUrl">Original URL</label>
              <input
                id="editOriginalUrl"
                type="url"
                className="form-input"
                value={originalUrl}
                onChange={(e) => setOriginalUrl(e.target.value)}
                required
              />
            </div>
            <div className="form-group">
              <label htmlFor="editCustomAlias">Custom Alias</label>
              <input
                id="editCustomAlias"
                type="text"
                className="form-input"
                value={customAlias}
                onChange={(e) => setCustomAlias(e.target.value)}
                minLength={3}
                maxLength={20}
                pattern="^[a-zA-Z0-9_-]*$"
              />
            </div>
            <div className="form-group">
              <label htmlFor="editExpiresAt">Expiration Date</label>
              <input
                id="editExpiresAt"
                type="datetime-local"
                className="form-input"
                value={expiresAt}
                onChange={(e) => setExpiresAt(e.target.value)}
              />
            </div>
            <div className="form-group">
              <label style={{ display: 'flex', alignItems: 'center', gap: '8px', cursor: 'pointer' }}>
                <input
                  type="checkbox"
                  checked={active}
                  onChange={(e) => setActive(e.target.checked)}
                  style={{ width: 18, height: 18, accentColor: 'var(--accent-primary)' }}
                />
                Link is active
              </label>
            </div>
          </div>
          <div className="modal-footer">
            <button type="button" className="btn btn-secondary" onClick={onClose}>
              Cancel
            </button>
            <button type="submit" className="btn btn-primary" disabled={loading}>
              {loading ? <span className="spinner" /> : null}
              {loading ? 'Saving...' : 'Save Changes'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
