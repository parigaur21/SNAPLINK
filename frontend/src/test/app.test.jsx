import { render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import App from '../App';
import api from '../services/api';

const USER = { id: 1, name: 'Asha Rao', email: 'asha@example.com', role: 'ROLE_USER', createdAt: '2026-01-05T00:00:00Z' };
const LINK = {
  id: 7, originalUrl: 'https://example.com/docs', shortCode: 'aB3dE9x', customAlias: 'docs', shortUrl: 'http://localhost:8080/docs',
  clickCount: 42, createdAt: '2026-01-05T00:00:00Z', expiresAt: null, active: true,
};

let requests;
let handlers;

// Replaces only the network, so the real interceptors, services and pages all run
beforeEach(() => {
  requests = [];
  handlers = {
    'get /urls': () => [200, { content: [LINK], totalPages: 1, totalElements: 1 }],
    'get /urls/stats': () => [200, { totalLinks: 25, activeLinks: 20, totalClicks: 900 }],
  };
  api.defaults.adapter = async (config) => {
    const body = config.data && JSON.parse(config.data);
    requests.push({ ...config, body });
    const [status, data, message] = handlers[`${config.method} ${config.url}`](body);
    const response = { status, data: { data, message }, headers: {}, config };
    if (status >= 400) throw Object.assign(new Error('failed'), { response, config });
    return response;
  };
});

function openApp(path, { signedIn = true } = {}) {
  if (signedIn) {
    localStorage.setItem('snaplink_token', 'jwt');
    localStorage.setItem('snaplink_user', JSON.stringify(USER));
  }
  window.history.pushState({}, '', path);
  render(<App />);
}

describe('signing in', () => {
  const signIn = async () => {
    await userEvent.type(screen.getByLabelText('Email'), 'asha@example.com');
    await userEvent.type(screen.getByLabelText('Password'), 'secret12');
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }));
  };

  it('opens the dashboard and shows the user name', async () => {
    handlers['post /auth/login'] = () => [200, { token: 'jwt', user: USER }];
    openApp('/', { signedIn: false });
    await signIn();

    expect(await screen.findByRole('heading', { name: 'Your links' })).toBeInTheDocument();
    expect(screen.getByText('Asha Rao')).toBeInTheDocument();
    await waitFor(() => expect(requests.at(-1).headers.Authorization).toBe('Bearer jwt'));
  });

  it('keeps the form and explains a wrong password', async () => {
    handlers['post /auth/login'] = () => [401, null, 'Invalid email or password'];
    openApp('/login', { signedIn: false });
    await signIn();

    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid email or password');
    expect(screen.getByLabelText('Email')).toHaveValue('asha@example.com');
  });

  it('returns to sign in when the session has expired', async () => {
    handlers['get /urls'] = () => [401, null, 'Please sign in to continue'];
    openApp('/dashboard');

    expect(await screen.findByRole('button', { name: 'Sign in' })).toBeInTheDocument();
    expect(localStorage.getItem('snaplink_token')).toBeNull();
  });
});

describe('dashboard', () => {
  it('shows totals for every link, not only the visible page', async () => {
    openApp('/dashboard');

    expect(await screen.findByText('900')).toBeInTheDocument();
    expect(screen.getByRole('link', { name: '/docs' })).toHaveAttribute('href', LINK.shortUrl);
  });

  it('keeps the form open with the server message when an alias is taken', async () => {
    handlers['post /urls'] = () => [409, null, "Custom alias 'docs' is already in use"];
    openApp('/dashboard');
    await userEvent.click(screen.getByRole('button', { name: 'New link' }));
    const dialog = screen.getByRole('dialog');
    expect(within(dialog).getByLabelText('Destination URL')).toHaveFocus();
    await userEvent.type(within(dialog).getByLabelText('Destination URL'), 'https://example.com/new');
    await userEvent.type(within(dialog).getByLabelText('Custom alias (optional)'), 'docs');
    await userEvent.click(within(dialog).getByRole('button', { name: 'Create link' }));

    expect(await within(dialog).findByRole('alert')).toHaveTextContent('already in use');
    expect(within(dialog).getByLabelText('Destination URL')).toHaveValue('https://example.com/new');
  });

  it('asks before deleting', async () => {
    const remove = vi.fn(() => [200, null]);
    handlers['delete /urls/7'] = remove;
    openApp('/dashboard');
    await userEvent.click(await screen.findByRole('button', { name: 'Delete docs' }));
    expect(remove).not.toHaveBeenCalled();
    await userEvent.click(screen.getByRole('button', { name: 'Delete link' }));

    expect(await screen.findByText('Link deleted')).toBeInTheDocument();
    expect(remove).toHaveBeenCalledOnce();
  });

  it('sends one search request after typing stops', async () => {
    openApp('/dashboard');
    await screen.findByRole('link', { name: '/docs' });
    requests.length = 0;
    await userEvent.type(screen.getByLabelText('Search links'), 'docs');

    await waitFor(() => expect(requests.some((r) => r.params?.search === 'docs')).toBe(true));
    expect(requests.filter((r) => r.url === '/urls')).toHaveLength(1);
  });
});

it('shows analytics for one link', async () => {
  handlers['get /urls/7/analytics'] = () => [200, {
    link: LINK, days: 14, clicksInPeriod: 5,
    clicksPerDay: [{ date: '2026-06-01', clicks: 2 }, { date: '2026-06-02', clicks: 3 }],
    referrers: [{ label: 'google.com', clicks: 5 }], devices: [{ label: 'MOBILE', clicks: 5 }], browsers: [],
  }];
  openApp('/links/7');

  expect(await screen.findByText('5 in the last 14 days, 42 all time')).toBeInTheDocument();
  expect(screen.getByText('google.com')).toBeInTheDocument();
  expect(screen.getByText('Mobile')).toBeInTheDocument();
});
