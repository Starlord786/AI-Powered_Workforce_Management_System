import logo from '../assets/logo.png';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import { useAuth } from '../AuthContext';

export default function Layout() {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate('/login');
  }

  return (
    <div className="app">
      <aside className="sidebar">
        <div className="brand"><img src={logo} alt="" /><h2>Workforce</h2></div>
        <nav>
          <NavLink to="/" end>Dashboard</NavLink>
          <NavLink to="/employees">Employees</NavLink>
          <NavLink to="/attendance">Attendance</NavLink>
          <NavLink to="/leave">Leave</NavLink>
          <NavLink to="/tasks">Tasks</NavLink>
          <NavLink to="/payroll">Payroll</NavLink>
          <NavLink to="/shifts">Shifts</NavLink>
          <NavLink to="/chat">Assistant</NavLink>
          {['ADMIN', 'HR'].includes(user.role) && <NavLink to="/attrition">Attrition</NavLink>}
          {['ADMIN', 'HR'].includes(user.role) && <NavLink to="/accounts">Accounts</NavLink>}
        </nav>
        <div className="userbox">
          <div>{user.email}</div>
          <small>{user.role}</small>
          <button onClick={handleLogout}>Log out</button>
        </div>
      </aside>
      <main className="content">
        <Outlet />
      </main>
    </div>
  );
}
