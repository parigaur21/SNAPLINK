import { useEffect, useState } from 'react';
import { useAuth } from '../hooks/useAuth';
import { useToast } from '../hooks/useToast';
import { errorMessage } from '../services/api';
import userService from '../services/userService';
import { formatDate } from '../utils/format';

export default function Profile() {
  const { user, updateUser } = useAuth();
  const toast = useToast();
  const [name, setName] = useState(user.name);
  const [email, setEmail] = useState(user.email);
  const [memberSince, setMemberSince] = useState(user.createdAt);
  const [error, setError] = useState('');
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    userService.getProfile()
      .then(({ data }) => {
        setName(data.name);
        setEmail(data.email);
        setMemberSince(data.createdAt);
      })
      .catch((err) => setError(errorMessage(err, 'Could not load your profile')));
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError('');
    try {
      const { data } = await userService.updateProfile(name, email);
      updateUser(data);
      toast('Profile saved');
    } catch (err) {
      setError(errorMessage(err, 'Could not save your profile'));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="profile-container">
      <header className="page-header">
        <h1>Profile</h1>
        {memberSince && <p>Member since {formatDate(memberSince)}</p>}
      </header>
      <form className="card auth-form" onSubmit={handleSubmit}>
        {error && <p className="form-alert" role="alert">{error}</p>}
        <div className="form-group">
          <label htmlFor="name">Full name</label>
          <input id="name" type="text" className="form-input" autoComplete="name" value={name} onChange={(e) => setName(e.target.value)} minLength={2} maxLength={100} required />
        </div>
        <div className="form-group">
          <label htmlFor="email">Email</label>
          <input id="email" type="email" className="form-input" autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
        </div>
        <div><button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving…' : 'Save changes'}</button></div>
      </form>
    </div>
  );
}
