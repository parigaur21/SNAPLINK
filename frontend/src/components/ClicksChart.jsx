import { useState } from 'react';
import { niceMax } from '../utils/format';

const WIDTH = 720;
const HEIGHT = 220;
const LEFT = 48;
const BOTTOM = 26;
const TOP = 12;

// The API groups by UTC day, so labels must be read as UTC too
const dayLabel = (date) =>
  new Date(`${date}T00:00:00Z`).toLocaleDateString('en-IN', { day: 'numeric', month: 'short', timeZone: 'UTC' });

export default function ClicksChart({ data }) {
  const [hovered, setHovered] = useState(null);
  const max = niceMax(Math.max(...data.map((d) => d.clicks)));
  const slot = (WIDTH - LEFT) / data.length;
  const barWidth = Math.min(slot - 2, 24);
  const plotHeight = HEIGHT - TOP - BOTTOM;
  const y = (value) => TOP + plotHeight * (1 - value / max);
  const labelEvery = Math.ceil(data.length / 7);

  return (
    <div className="chart">
      <svg viewBox={`0 0 ${WIDTH} ${HEIGHT}`} role="img"
        aria-label={`Clicks per day for ${data.length} days. The table below has the numbers.`}>
        {[0, max / 2, max].map((tick) => (
          <g key={tick}>
            <line className="chart-grid" x1={LEFT} x2={WIDTH} y1={y(tick)} y2={y(tick)} />
            <text className="chart-text" x={LEFT - 8} y={y(tick) + 4} textAnchor="end">{tick}</text>
          </g>
        ))}
        {data.map(({ date, clicks }, i) => {
          const x = LEFT + slot * i + (slot - barWidth) / 2;
          const height = plotHeight * (clicks / max);
          const radius = Math.min(4, height, barWidth / 2);
          const base = TOP + plotHeight;
          return (
            <g key={date} onMouseEnter={() => setHovered(i)} onMouseLeave={() => setHovered(null)}>
              <rect x={LEFT + slot * i} y={TOP} width={slot} height={plotHeight} fill="transparent" />
              {clicks > 0 && (
                <path className={`chart-bar ${hovered === i ? 'hovered' : ''}`}
                  d={`M${x},${base} v${-(height - radius)} q0,${-radius} ${radius},${-radius} h${barWidth - 2 * radius} q${radius},0 ${radius},${radius} v${height - radius} z`} />
              )}
              {i % labelEvery === 0 && (
                <text className="chart-text" x={LEFT + slot * (i + 0.5)} y={HEIGHT - 6} textAnchor="middle">{dayLabel(date)}</text>
              )}
            </g>
          );
        })}
      </svg>
      {hovered !== null && (
        <div className="chart-tooltip" style={{ left: `${((LEFT + slot * (hovered + 0.5)) / WIDTH) * 100}%` }}>
          <strong>{data[hovered].clicks}</strong> on {dayLabel(data[hovered].date)}
        </div>
      )}
      <details className="chart-table">
        <summary>Show as table</summary>
        <table>
          <thead><tr><th scope="col">Day (UTC)</th><th scope="col">Clicks</th></tr></thead>
          <tbody>
            {data.map(({ date, clicks }) => <tr key={date}><td>{dayLabel(date)}</td><td>{clicks}</td></tr>)}
          </tbody>
        </table>
      </details>
    </div>
  );
}
