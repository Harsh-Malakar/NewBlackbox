import { useEffect, useState } from 'react'
import { Link, NavLink, Outlet, useLocation } from 'react-router-dom'
import Logo from './Logo'
import Icon from './Icons'
import { SITE } from '../data/site'

const NAV = [
  { to: '/', label: 'Overview', end: true },
  { to: '/download', label: 'Download' },
  { to: '/docs', label: 'Docs' },
  { to: '/changelog', label: 'Changelog' },
]

function ScrollToTop() {
  const { pathname } = useLocation()
  useEffect(() => {
    window.scrollTo({ top: 0, behavior: 'instant' })
  }, [pathname])
  return null
}

export default function Layout() {
  const [open, setOpen] = useState(false)
  const { pathname } = useLocation()

  useEffect(() => setOpen(false), [pathname])

  return (
    <div className="site">
      <ScrollToTop />

      <div className="topbar">
        <div className="container topbar-inner">
          <span className="topbar-badge">v{SITE.version}</span>
          <span className="topbar-text">
            Android 14+ ready · debug builds available for testing
          </span>
          <Link to="/download" className="topbar-link">
            Get the APK <Icon name="arrowRight" size={13} />
          </Link>
        </div>
      </div>

      <header className="site-header">
        <div className="container header-inner">
          <Logo />

          <nav className={`nav ${open ? 'open' : ''}`}>
            {NAV.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.end}
                className={({ isActive }) => `nav-link ${isActive ? 'active' : ''}`}
                onClick={() => setOpen(false)}
              >
                {item.label}
              </NavLink>
            ))}
            <a
              href={SITE.repo}
              className="nav-link nav-github"
              target="_blank"
              rel="noreferrer"
            >
              <Icon name="github" size={16} />
              GitHub
            </a>
          </nav>

          <div className="header-actions">
            <a
              href={SITE.repo}
              target="_blank"
              rel="noreferrer"
              className="icon-btn hide-sm"
              aria-label="GitHub repository"
            >
              <Icon name="github" size={18} />
            </a>
            <Link to="/download" className="btn btn-primary btn-sm hide-xs">
              <Icon name="download" size={16} />
              Download
            </Link>
            <button
              type="button"
              className="icon-btn menu-btn"
              aria-label={open ? 'Close menu' : 'Open menu'}
              aria-expanded={open}
              onClick={() => setOpen((value) => !value)}
            >
              <Icon name={open ? 'x' : 'menu'} size={20} />
            </button>
          </div>
        </div>
      </header>

      <main>
        <Outlet />
      </main>

      <footer className="site-footer">
        <div className="container footer-grid">
          <div className="footer-brand">
            <Logo />
            <p>
              A userspace virtual engine that lets Android apps run in an isolated sandbox —
              clone, spoof and test without root.
            </p>
            <div className="footer-badges">
              <span className="pill">Apache-2.0</span>
              <span className="pill">Android 5.0+</span>
              <span className="pill">No root</span>
            </div>
          </div>

          <div className="footer-col">
            <h4>Product</h4>
            <Link to="/">Overview</Link>
            <Link to="/download">Download APK</Link>
            <Link to="/docs">Documentation</Link>
            <Link to="/changelog">Release notes</Link>
          </div>

          <div className="footer-col">
            <h4>Developers</h4>
            <a href={SITE.repo} target="_blank" rel="noreferrer">
              Source code
            </a>
            <Link to="/docs/installation-and-setup">User guide</Link>
            <Link to="/docs/api-reference">API reference</Link>
            <Link to="/download#build">Build from source</Link>
          </div>

          <div className="footer-col">
            <h4>Project</h4>
            <a href={`${SITE.repo}/blob/main/LICENSE`} target="_blank" rel="noreferrer">
              License
            </a>
            <a href={`${SITE.repo}/issues`} target="_blank" rel="noreferrer">
              Report an issue
            </a>
            <a href={`${SITE.repo}#credits`} target="_blank" rel="noreferrer">
              Credits
            </a>
            <Link to="/docs/faq">FAQ</Link>
          </div>
        </div>

        <div className="container footer-bottom">
          <span>
            © 2026 BlackBox · NewBlackbox. Built from the project&apos;s own documentation.
          </span>
          <span>
            Independent open-source project, not affiliated with Google or Android.
          </span>
        </div>
      </footer>
    </div>
  )
}
