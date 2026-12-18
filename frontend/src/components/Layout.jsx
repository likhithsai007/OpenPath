import { Link, NavLink } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

export default function Layout({ children }) {
  const { user, logout } = useAuth()
  return <div className="app-shell">
    <header className="topbar">
      <Link className="brand" to="/"><span className="brand-mark">↗</span><span>OpenPath</span></Link>
      <nav className="nav-links" aria-label="Primary navigation">
        <div className="nav-cluster nav-cluster-resources" aria-label="Resources">
          <a className="nav-resource-link" href="/#catalogue">Resources</a>
          {user?.role === 'CONTRIBUTOR' && <NavLink to="/contribute">Contribute</NavLink>}
          {user?.role === 'REVIEWER' && <NavLink to="/review">Review queue</NavLink>}
        </div>
        <span className="nav-divider" aria-hidden="true" />
        <div className="nav-cluster" aria-label="Learning">
          <NavLink to="/paths">Learning paths</NavLink>
          {user && <NavLink to="/dashboard">My dashboard</NavLink>}
        </div>
      </nav>
      <div className="nav-actions">{user ? <><span className="role-pill">{user.role}</span><button className="text-button" onClick={logout}>Sign out</button></> : <><Link className="text-button" to="/login">Sign in</Link><Link className="button button-small" to="/register">Join OpenPath</Link></>}</div>
    </header>
    <main>{children}</main>
    <footer className="footer"><div><strong>OpenPath</strong><span>Learning should meet you where you are.</span></div><span>Built for accessible, low-bandwidth discovery.</span></footer>
  </div>
}
