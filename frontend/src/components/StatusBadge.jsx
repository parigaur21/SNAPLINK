import { linkStatus } from '../utils/format';

const LABELS = { active: 'Active', expired: 'Expired', inactive: 'Off' };

export default function StatusBadge({ link }) {
  const status = linkStatus(link);
  return <span className={`badge badge-${status}`}>{LABELS[status]}</span>;
}
