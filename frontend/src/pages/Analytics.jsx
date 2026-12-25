import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft } from 'lucide-react';
import ClicksChart from '../components/ClicksChart';
import StatusBadge from '../components/StatusBadge';
import urlService from '../services/urlService';
import { errorMessage } from '../services/api';

const PERIODS = [7, 14, 30, 90];
const DEVICE_LABELS = { DESKTOP: 'Desktop', MOBILE: 'Mobile', TABLET: 'Tablet', BOT: 'Bots and previews', UNKNOWN: 'Unknown' };

function Breakdown({ title, rows, total }) {
  return (
    <section className="card">
      <h2 className="card-title">{title}</h2>
      {rows.length === 0 && <p className="muted">No clicks in this period.</p>}
      <ul className="breakdown">
        {rows.map(({ label, clicks }) => (
          <li key={label}>
            <span className="breakdown-label">{DEVICE_LABELS[label] ?? label}</span>
            <span>{clicks}</span>
            <span className="breakdown-track"><span style={{ width: `${(clicks / total) * 100}%` }} /></span>
          </li>
        ))}
      </ul>
    </section>
  );
}

export default function Analytics() {
  const { id } = useParams();
  const [days, setDays] = useState(14);
  const [data, setData] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    const request = new AbortController();
    urlService.analytics(id, days, request.signal)
      .then((result) => {
        setData(result);
        setError('');
      })
      .catch((err) => {
        if (!request.signal.aborted) setError(errorMessage(err, 'Could not load analytics'));
      });
    return () => request.abort();
  }, [id, days]);

  return (
    <>
      <Link to="/dashboard" className="back-link"><ArrowLeft size={16} /> All links</Link>
      {error && <p className="form-alert" role="alert">{error}</p>}
      {!data && !error && <p className="muted">Loading analytics…</p>}
      {data && (
        <>
          <header className="page-header">
            <h1 className="link-title">
              <a href={data.link.shortUrl} target="_blank" rel="noopener noreferrer">{data.link.shortUrl.replace(/^https?:\/\//, '')}</a>
              <StatusBadge link={data.link} />
            </h1>
            <p className="link-destination">{data.link.originalUrl}</p>
          </header>
          <section className="card">
            <div className="toolbar">
              <div>
                <h2 className="card-title">Clicks per day</h2>
                <p className="muted">{data.clicksInPeriod} in the last {data.days} days, {data.link.clickCount} all time</p>
              </div>
              <div className="segmented" role="group" aria-label="Period">
                {PERIODS.map((period) => (
                  <button key={period} type="button" aria-pressed={days === period} onClick={() => setDays(period)}>{period} days</button>
                ))}
              </div>
            </div>
            <ClicksChart data={data.clicksPerDay} />
          </section>
          <div className="breakdown-grid">
            <Breakdown title="Top referrers" rows={data.referrers} total={data.clicksInPeriod} />
            <Breakdown title="Devices" rows={data.devices} total={data.clicksInPeriod} />
            <Breakdown title="Browsers" rows={data.browsers} total={data.clicksInPeriod} />
          </div>
        </>
      )}
    </>
  );
}
