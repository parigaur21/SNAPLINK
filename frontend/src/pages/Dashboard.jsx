import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowDown, ArrowUp, ChartColumn, Copy, Pencil, Plus, Search, Trash2 } from 'lucide-react';
import ConfirmDialog from '../components/ConfirmDialog';
import LinkFormModal from '../components/LinkFormModal';
import StatusBadge from '../components/StatusBadge';
import { useToast } from '../hooks/useToast';
import { errorMessage } from '../services/api';
import urlService from '../services/urlService';
import { formatDate } from '../utils/format';

const PAGE_SIZE = 10;

function SortHeader({ field, sort, onSort, children }) {
  const current = sort.by === field;
  const Arrow = sort.direction === 'asc' ? ArrowUp : ArrowDown;
  return (
    <th scope="col" aria-sort={current ? `${sort.direction}ending` : undefined}>
      <button type="button" className="sort-button" onClick={() => onSort(field)}>
        {children} {current && <Arrow size={14} aria-hidden="true" />}
      </button>
    </th>
  );
}

export default function Dashboard() {
  const toast = useToast();
  const [stats, setStats] = useState(null);
  const [links, setLinks] = useState(null);
  const [loadError, setLoadError] = useState('');
  const [searchText, setSearchText] = useState('');
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [sort, setSort] = useState({ by: 'createdAt', direction: 'desc' });
  const [version, setVersion] = useState(0); // changing it reloads the list
  const [dialog, setDialog] = useState(null); // { type: 'create' | 'edit' | 'delete', link }

  const reload = useCallback(() => setVersion((v) => v + 1), []);
  const closeDialog = () => setDialog(null);

  // Wait until typing pauses, so each keystroke is not a request
  useEffect(() => {
    const timer = setTimeout(() => {
      setSearch(searchText.trim());
      setPage(0);
    }, 300);
    return () => clearTimeout(timer);
  }, [searchText]);

  // Aborting the previous request stops a slow old answer from replacing a newer one
  useEffect(() => {
    const request = new AbortController();
    const params = { page, size: PAGE_SIZE, sortBy: sort.by, sortDirection: sort.direction, search };
    Promise.all([urlService.list(params, request.signal), urlService.stats(request.signal)])
      .then(([pageOfLinks, totals]) => {
        // Deleting the only link on the last page leaves that page empty
        if (page > 0 && pageOfLinks.content.length === 0) {
          setPage(page - 1);
          return;
        }
        setLinks(pageOfLinks);
        setStats(totals);
        setLoadError('');
      })
      .catch((err) => {
        if (!request.signal.aborted) setLoadError(errorMessage(err, 'Could not load your links'));
      });
    return () => request.abort();
  }, [page, sort, search, version]);

  const handleSort = (field) => {
    setSort((prev) => ({ by: field, direction: prev.by === field && prev.direction === 'desc' ? 'asc' : 'desc' }));
    setPage(0);
  };

  const copy = async (shortUrl) => {
    try {
      await navigator.clipboard.writeText(shortUrl);
      toast('Link copied', 'info');
    } catch {
      toast('Could not copy. Select the link and copy it by hand.', 'error');
    }
  };

  // Errors are shown inside the form, so the user's input is not lost
  const handleSave = async (values) => {
    if (dialog.type === 'edit') {
      await urlService.update(dialog.link.id, values);
      toast('Changes saved');
    } else {
      const created = await urlService.create(values);
      toast(`Created ${created.shortUrl}`);
    }
    closeDialog();
    reload();
  };

  const handleDelete = async () => {
    try {
      await urlService.remove(dialog.link.id);
      toast('Link deleted');
      closeDialog();
      reload();
    } catch (err) {
      toast(errorMessage(err, 'Could not delete the link'), 'error');
    }
  };

  const newLinkButton = (
    <button type="button" className="btn btn-primary" onClick={() => setDialog({ type: 'create' })}>
      <Plus size={18} aria-hidden="true" /> New link
    </button>
  );

  return (
    <>
      <header className="page-header">
        <h1>Your links</h1>
        <dl className="stats">
          <div><dt>Links</dt><dd>{stats?.totalLinks ?? '–'}</dd></div>
          <div><dt>Active</dt><dd>{stats?.activeLinks ?? '–'}</dd></div>
          <div><dt>Clicks</dt><dd>{stats?.totalClicks ?? '–'}</dd></div>
        </dl>
      </header>

      <div className="toolbar">
        <div className="search-box">
          <Search size={16} aria-hidden="true" />
          <input type="search" placeholder="Search by URL or alias" aria-label="Search links" value={searchText}
            onChange={(e) => setSearchText(e.target.value)} />
        </div>
        {newLinkButton}
      </div>

      {loadError && (
        <p className="form-alert" role="alert">
          {loadError} <button type="button" className="text-button" onClick={reload}>Try again</button>
        </p>
      )}
      {!links && !loadError && <p className="muted">Loading your links…</p>}

      {links?.content.length === 0 && (
        <div className="empty-state">
          <h2>{search ? `No links match “${search}”` : 'No links yet'}</h2>
          <p>{search ? 'Try part of the destination address or the alias.' : 'Shorten your first URL to start tracking its clicks.'}</p>
        </div>
      )}

      {links?.content.length > 0 && (
        <div className="table-container">
          <table className="url-table">
            <thead>
              <tr>
                <th scope="col">Short link</th>
                <SortHeader field="originalUrl" sort={sort} onSort={handleSort}>Destination</SortHeader>
                <SortHeader field="clickCount" sort={sort} onSort={handleSort}>Clicks</SortHeader>
                <th scope="col">Status</th>
                <SortHeader field="createdAt" sort={sort} onSort={handleSort}>Created</SortHeader>
                <SortHeader field="expiresAt" sort={sort} onSort={handleSort}>Expires</SortHeader>
                <th scope="col"><span className="visually-hidden">Actions</span></th>
              </tr>
            </thead>
            <tbody>
              {links.content.map((link) => {
                const code = link.customAlias || link.shortCode;
                return (
                  <tr key={link.id}>
                    <td className="cell-short">
                      <a href={link.shortUrl} target="_blank" rel="noopener noreferrer">/{code}</a>
                      <button type="button" className="btn-icon" onClick={() => copy(link.shortUrl)} aria-label={`Copy ${code}`} title="Copy">
                        <Copy size={16} />
                      </button>
                    </td>
                    <td className="cell-destination" title={link.originalUrl}>{link.originalUrl}</td>
                    <td className="cell-number">{link.clickCount}</td>
                    <td><StatusBadge link={link} /></td>
                    <td>{formatDate(link.createdAt)}</td>
                    <td>{formatDate(link.expiresAt)}</td>
                    <td className="cell-actions">
                      <Link className="btn-icon" to={`/links/${link.id}`} aria-label={`Analytics for ${code}`} title="Analytics"><ChartColumn size={16} /></Link>
                      <button type="button" className="btn-icon" onClick={() => setDialog({ type: 'edit', link })} aria-label={`Edit ${code}`} title="Edit"><Pencil size={16} /></button>
                      <button type="button" className="btn-icon danger" onClick={() => setDialog({ type: 'delete', link })} aria-label={`Delete ${code}`} title="Delete"><Trash2 size={16} /></button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}

      {links?.totalPages > 1 && (
        <nav className="pagination" aria-label="Pages">
          <button type="button" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
          <span className="page-info">Page {page + 1} of {links.totalPages}</span>
          <button type="button" disabled={page >= links.totalPages - 1} onClick={() => setPage(page + 1)}>Next</button>
        </nav>
      )}

      {(dialog?.type === 'create' || dialog?.type === 'edit') && (
        <LinkFormModal link={dialog.link} onSubmit={handleSave} onClose={closeDialog} />
      )}
      {dialog?.type === 'delete' && (
        <ConfirmDialog title="Delete this link?" confirmLabel="Delete link"
          message={`${dialog.link.shortUrl} will stop working and its click history will be removed. This cannot be undone.`}
          onConfirm={handleDelete} onCancel={closeDialog} />
      )}
    </>
  );
}
