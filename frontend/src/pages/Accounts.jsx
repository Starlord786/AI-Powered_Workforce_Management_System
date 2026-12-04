import { useEffect, useState } from 'react';
import api from '../api';
import { useAuth } from '../AuthContext';

const CHARS = 'abcdefghjkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789';

function randomPassword(len = 10) {
  const bytes = new Uint32Array(len);
  crypto.getRandomValues(bytes);
  return Array.from(bytes, (b) => CHARS[b % CHARS.length]).join('');
}

export default function Accounts() {
  const { user } = useAuth();
  const canManage = ['ADMIN', 'HR'].includes(user.role);
  const roles = user.role === 'ADMIN' ? ['EMPLOYEE', 'MANAGER', 'HR', 'ADMIN'] : ['EMPLOYEE', 'MANAGER'];

  const [accounts, setAccounts] = useState([]);
  const [employees, setEmployees] = useState([]);
  const [form, setForm] = useState({ employeeId: '', role: 'EMPLOYEE', password: '' });
  const [msg, setMsg] = useState(null);

  async function load() {
    try { setAccounts((await api.get('/api/users')).data); } catch (e) { /* ignore */ }
    try { setEmployees((await api.get('/api/employees')).data); } catch (e) { /* ignore */ }
  }

  useEffect(() => { if (canManage) load(); }, []);

  function change(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  const withoutAccount = employees.filter(
    (e) => e.status === 'ACTIVE' && !accounts.some((a) => a.employeeId === e.id)
  );

  async function create(e) {
    e.preventDefault();
    setMsg(null);
    try {
      const { data } = await api.post('/api/users', {
        employeeId: Number(form.employeeId),
        role: form.role,
        password: form.password,
      });
      setMsg({
        ok: true,
        text: `Account created. Login email: ${data.email}   Password: ${form.password}   (copy it now, it cannot be shown again)`,
      });
      setForm({ employeeId: '', role: 'EMPLOYEE', password: '' });
      load();
    } catch (err) {
      setMsg({ ok: false, text: err.response?.data?.error || 'Could not create the account' });
    }
  }

  async function reset(a) {
    const pw = window.prompt(`New password for ${a.email} (at least 8 characters)`, randomPassword());
    if (pw === null) return;
    setMsg(null);
    try {
      await api.put(`/api/users/${a.id}/password`, { password: pw });
      setMsg({ ok: true, text: `Password for ${a.email} is now: ${pw}   (copy it now, it cannot be shown again)` });
    } catch (err) {
      setMsg({ ok: false, text: err.response?.data?.error || 'Could not change the password' });
    }
  }

  if (!canManage) {
    return <div><h1>Accounts</h1><p className="muted">You do not have access to this page.</p></div>;
  }

  return (
    <div>
      <h1>Login accounts</h1>
      {msg && <div className={msg.ok ? 'success' : 'error'}>{msg.text}</div>}

      <form className="panel" onSubmit={create}>
        <h3>Create a login for an employee</h3>
        <div className="grid">
          <select name="employeeId" value={form.employeeId} onChange={change} required>
            <option value="">Employee (without a login)</option>
            {withoutAccount.map((e) => (
              <option key={e.id} value={e.id}>{e.firstName} {e.lastName} ({e.email})</option>
            ))}
          </select>
          <select name="role" value={form.role} onChange={change}>
            {roles.map((r) => <option key={r} value={r}>{r}</option>)}
          </select>
          <input name="password" placeholder="Password (min 8 characters)" value={form.password}
                 onChange={change} required minLength={8} />
          <button type="button" onClick={() => setForm({ ...form, password: randomPassword() })}>
            Generate password
          </button>
        </div>
        <button type="submit">Create account</button>
        {withoutAccount.length === 0 && (
          <p className="muted">Every active employee already has a login. Add a new employee first on the Employees page.</p>
        )}
      </form>

      <h2>Existing accounts</h2>
      <table>
        <thead>
          <tr><th>Login email</th><th>Employee</th><th>Role</th><th></th></tr>
        </thead>
        <tbody>
          {accounts.map((a) => {
            const locked = user.role !== 'ADMIN' && ['ADMIN', 'HR'].includes(a.role);
            return (
              <tr key={a.id}>
                <td>{a.email}</td>
                <td>{a.employeeName || '-'}</td>
                <td>{a.role}</td>
                <td className="cell-actions">{!locked && <button onClick={() => reset(a)}>Reset password</button>}</td>
              </tr>
            );
          })}
        </tbody>
      </table>
    </div>
  );
}
