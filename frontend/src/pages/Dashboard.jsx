import { useState, useEffect, useCallback } from 'react';
import urlService from '../services/urlService';
import CreateUrlModal from '../components/CreateUrlModal';
import EditUrlModal from '../components/EditUrlModal';
import ConfirmDialog from '../components/ConfirmDialog';
import Toast from '../components/Toast';

export default function Dashboard() {
  const [urls, setUrls] = useState([]);
  const [loading, setLoading] = useState(true);
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [sortBy, setSortBy] = useState('createdAt');
  const [sortDirection, setSortDirection] = useState('desc');
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [editUrl, setEditUrl] = useState(null);
  const [deleteUrl, setDeleteUrl] = useState(null);
  const [toasts, setToasts] = useState([]);

  const addToast = (message, type = 'success') => {
    const id = Date.now();
    setToasts((prev) => [...prev, { id, message, type }]);
    setTimeout(() => setToasts((prev) => prev.filter((t) => t.id !== id)), 4000);
  };

  const fetchUrls = useCallback(async () => {
    setLoading(true);
    try {
      const result = await urlService.getUrls(page, 10, sortBy, sortDirection, search);
      const pageData = result.data;
      setUrls(pageData.content || []);
      setTotalPages(pageData.totalPages || 0);
      setTotalElements(pageData.totalElements || 0);
    } catch (err) {
      addToast('Failed to load URLs', 'error');
    } finally {
      setLoading(false);
    }
  }, [page, sortBy, sortDirection, search]);

  useEffect(() => {
    fetchUrls();
  }, [fetchUrls]);

  const handleSort = (field) => {
    if (sortBy === field) {
      setSortDirection((prev) => (prev === 'asc' ? 'desc' : 'asc'));
    } else {
      setSortBy(field);
      setSortDirection('desc');
    }
    setPage(0);
  };

  const handleSearch = (e) => {
    setSearch(e.target.value);
    setPage(0);
  };

  const handleCreate = async (data) => {
    try {
      await urlService.createUrl(data.originalUrl, data.customAlias, data.expiresAt);
      addToast('Short URL created successfully!');
      setShowCreateModal(false);
      fetchUrls();
    } catch (err) {
      const msg = err.response?.data?.message || 'Failed to create URL';
      addToast(msg, 'error');
    }
  };

  const handleUpdate = async (id, data) => {
    try {
      await urlService.updateUrl(id, data.originalUrl, data.customAlias, data.expiresAt, data.active);
      addToast('URL updated successfully!');
      setEditUrl(null);
      fetchUrls();
    } catch (err) {
      const msg = err.response?.data?.message || 'Failed to update URL';
      addToast(msg, 'error');
    }
  };

  const handleDelete = async () => {
    if (!deleteUrl) return;
    try {
      await urlService.deleteUrl(deleteUrl.id);
      addToast('URL deleted successfully!');
      setDeleteUrl(null);
      fetchUrls();
    } catch (err) {
      addToast('Failed to delete URL', 'error');
    }
  };

  const copyToClipboard = (text) => {
    navigator.clipboard.writeText(text);
    addToast('Copied to clipboard!', 'info');
  };

  const getStatusBadge = (url) => {
    if (!url.active) return <span className="badge badge-inactive">Inactive</span>;
    if (url.expiresAt && new Date(url.expiresAt) < new Date()) {
      return <span className="badge badge-expired">Expired</span>;
    }
    return <span className="badge badge-active">Active</span>;
  };

  const formatDate = (dateStr) => {
    if (!dateStr) return '—';
    return new Date(dateStr).toLocaleDateString('en-US', {
      month: 'short',
      day: 'numeric',
      year: 'numeric',
    });
  };

  const activeCount = urls.filter((u) => u.active && (!u.expiresAt || new Date(u.expiresAt) > new Date())).length;
  const totalClicks = urls.reduce((sum, u) => sum + (u.clickCount || 0), 0);

  return (
    <div>
      <div className="page-header">
        <h1>Dashboard</h1>
        <p>Manage and track all your shortened URLs</p>
      </div>

      <div className="stats-grid">
        <div className="stat-card">
          <div className="stat-icon purple">🔗</div>
          <div>
            <div className="stat-value">{totalElements}</div>
            <div className="stat-label">Total Links</div>
          </div>
        </div>
        <div className="stat-card">
          <div className="stat-icon green">✓</div>
          <div>
            <div className="stat-value">{activeCount}</div>
            <div className="stat-label">Active Links</div>
          </div>
        </div>
        <div className="stat-card">
          <div className="stat-icon blue">👆</div>
          <div>
            <div className="stat-value">{totalClicks}</div>
            <div className="stat-label">Total Clicks</div>
          </div>
        </div>
      </div>

      <div className="card">
        <div className="toolbar">
          <div className="search-box">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
            <input
              type="text"
              placeholder="Search URLs..."
              value={search}
              onChange={handleSearch}
            />
          </div>
          <button className="btn btn-primary" onClick={() => setShowCreateModal(true)}>
            + New Short URL
          </button>
        </div>

        {loading ? (
          <div style={{ textAlign: 'center', padding: '48px' }}>
            <span className="spinner lg" />
          </div>
        ) : urls.length === 0 ? (
          <div className="empty-state">
            <h3>No links yet</h3>
            <p>Create your first short URL to get started tracking clicks and sharing links.</p>
            <button className="btn btn-primary" onClick={() => setShowCreateModal(true)}>
              + Create Your First Link
            </button>
          </div>
        ) : (
          <>
            <div className="url-table-container">
              <table className="url-table">
                <thead>
                  <tr>
                    <th
                      className={sortBy === 'originalUrl' ? 'sorted' : ''}
                      onClick={() => handleSort('originalUrl')}
                    >
                      Original URL {sortBy === 'originalUrl' ? (sortDirection === 'asc' ? '↑' : '↓') : ''}
                    </th>
                    <th>Short URL</th>
                    <th
                      className={sortBy === 'clickCount' ? 'sorted' : ''}
                      onClick={() => handleSort('clickCount')}
                    >
                      Clicks {sortBy === 'clickCount' ? (sortDirection === 'asc' ? '↑' : '↓') : ''}
                    </th>
                    <th>Status</th>
                    <th
                      className={sortBy === 'createdAt' ? 'sorted' : ''}
                      onClick={() => handleSort('createdAt')}
                    >
                      Created {sortBy === 'createdAt' ? (sortDirection === 'asc' ? '↑' : '↓') : ''}
                    </th>
                    <th>Expires</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {urls.map((url) => (
                    <tr key={url.id}>
                      <td>
                        <div className="url-original" title={url.originalUrl}>
                          {url.originalUrl}
                        </div>
                      </td>
                      <td>
                        <div className="url-short">
                          <a href={url.shortUrl} target="_blank" rel="noopener noreferrer">
                            {url.shortUrl}
                          </a>
                          <button onClick={() => copyToClipboard(url.shortUrl)} title="Copy">
                            📋
                          </button>
                        </div>
                      </td>
                      <td>
                        <span className="click-count">{url.clickCount}</span>
                      </td>
                      <td>{getStatusBadge(url)}</td>
                      <td>{formatDate(url.createdAt)}</td>
                      <td>{formatDate(url.expiresAt)}</td>
                      <td>
                        <div className="actions-cell">
                          <button
                            className="btn-icon"
                            title="Edit"
                            onClick={() => setEditUrl(url)}
                          >
                            ✏️
                          </button>
                          <button
                            className="btn-icon"
                            title="Delete"
                            onClick={() => setDeleteUrl(url)}
                          >
                            🗑️
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {totalPages > 1 && (
              <div className="pagination">
                <button disabled={page === 0} onClick={() => setPage((p) => p - 1)}>
                  ← Previous
                </button>
                <span className="page-info">
                  Page {page + 1} of {totalPages}
                </span>
                <button disabled={page >= totalPages - 1} onClick={() => setPage((p) => p + 1)}>
                  Next →
                </button>
              </div>
            )}
          </>
        )}
      </div>

      {showCreateModal && (
        <CreateUrlModal
          onClose={() => setShowCreateModal(false)}
          onCreate={handleCreate}
        />
      )}

      {editUrl && (
        <EditUrlModal
          url={editUrl}
          onClose={() => setEditUrl(null)}
          onUpdate={handleUpdate}
        />
      )}

      {deleteUrl && (
        <ConfirmDialog
          title="Delete URL"
          message={`Are you sure you want to delete the link for "${deleteUrl.originalUrl}"? This action cannot be undone.`}
          onConfirm={handleDelete}
          onCancel={() => setDeleteUrl(null)}
        />
      )}

      <Toast toasts={toasts} />
    </div>
  );
}
