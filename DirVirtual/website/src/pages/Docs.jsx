import { useEffect, useMemo, useState } from 'react'
import { Link, Navigate, NavLink, useNavigate, useParams } from 'react-router-dom'
import Icon from '../components/Icons'
import Markdown from '../components/Markdown'
import { DOC_SECTIONS } from '../data/docs'
import { slugify } from '../utils'

export default function Docs() {
  const { slug } = useParams()
  const navigate = useNavigate()
  const [query, setQuery] = useState('')

  useEffect(() => {
    setQuery('')
  }, [slug])

  const filtered = useMemo(() => {
    const needle = query.trim().toLowerCase()
    if (!needle) return DOC_SECTIONS
    return DOC_SECTIONS.filter((section) =>
      section.title.toLowerCase().includes(needle),
    )
  }, [query])

  if (!slug) {
    return <Navigate to={`/docs/${DOC_SECTIONS[0].slug}`} replace />
  }

  const index = DOC_SECTIONS.findIndex((section) => section.slug === slug)
  const section = index >= 0 ? DOC_SECTIONS[index] : null

  if (!section) {
    return (
      <div className="container missing">
        <span className="eyebrow-plain">404</span>
        <h1>That documentation page does not exist.</h1>
        <p className="muted">
          The section may have been renamed. Head back to the guide index or search from the
          sidebar.
        </p>
        <Link className="btn btn-primary" to={`/docs/${DOC_SECTIONS[0].slug}`}>
          Back to the guide
        </Link>
      </div>
    )
  }

  const subheadings = section.body
    .split('\n')
    .filter((line) => /^###\s+/.test(line))
    .map((line) => {
      const title = line.replace(/^###\s+/, '').trim()
      return { title, id: slugify(title) }
    })

  const previous = DOC_SECTIONS[index - 1]
  const next = DOC_SECTIONS[index + 1]

  return (
    <div className="docs-page">
      <div className="container docs-shell">
        <aside className="docs-sidebar">
          <div className="docs-search">
            <Icon name="search" size={16} />
            <input
              type="search"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder="Filter sections…"
              aria-label="Filter documentation sections"
            />
            {query && (
              <button
                type="button"
                className="search-clear"
                onClick={() => setQuery('')}
                aria-label="Clear filter"
              >
                <Icon name="x" size={14} />
              </button>
            )}
          </div>

          <p className="sidebar-label">User guide</p>

          <nav className="docs-nav">
            {filtered.map((item) => {
              const itemIndex = DOC_SECTIONS.indexOf(item)
              return (
                <NavLink
                  key={item.slug}
                  to={`/docs/${item.slug}`}
                  className={({ isActive }) => `docs-nav-link ${isActive ? 'active' : ''}`}
                >
                  <span className="docs-nav-num">
                    {String(itemIndex + 1).padStart(2, '0')}
                  </span>
                  {item.title}
                </NavLink>
              )
            })}
            {filtered.length === 0 && (
              <p className="docs-empty">No sections match “{query}”.</p>
            )}
          </nav>

          <div className="sidebar-cta">
            <strong>Need the app?</strong>
            <span>Debug APKs are ready to install.</span>
            <Link to="/download" className="btn btn-primary btn-sm">
              <Icon name="download" size={15} /> Download
            </Link>
          </div>
        </aside>

        <article className="docs-content">
          <select
            className="docs-mobile-select"
            value={slug}
            onChange={(event) => navigate(`/docs/${event.target.value}`)}
            aria-label="Choose documentation section"
          >
            {DOC_SECTIONS.map((item) => (
              <option key={item.slug} value={item.slug}>
                {item.title}
              </option>
            ))}
          </select>

          <div className="doc-topline">
            <span>
              Docs <span className="slash">/</span> {section.title}
            </span>
            <span>
              {index + 1} of {DOC_SECTIONS.length}
            </span>
          </div>

          <h1>{section.title}</h1>

          <Markdown>{section.body}</Markdown>

          <nav className="doc-pager" aria-label="Documentation pagination">
            {previous ? (
              <Link to={`/docs/${previous.slug}`} className="pager-link prev">
                <span>Previous</span>
                <strong>{previous.title}</strong>
              </Link>
            ) : (
              <span />
            )}
            {next ? (
              <Link to={`/docs/${next.slug}`} className="pager-link next">
                <span>Next</span>
                <strong>{next.title}</strong>
              </Link>
            ) : (
              <span />
            )}
          </nav>

          <div className="doc-source">
            <Icon name="gitBranch" size={15} />
            Generated from{' '}
            <a
              href="https://github.com/ALEX5402/NewBlackbox/blob/main/Docs.md"
              target="_blank"
              rel="noreferrer"
            >
              Docs.md
            </a>{' '}
            in the repository.
          </div>
        </article>

        {subheadings.length > 1 && (
          <aside className="docs-rail">
            <p className="sidebar-label">On this page</p>
            <nav className="rail-nav">
              {subheadings.map((heading) => (
                <a key={heading.id} href={`#${heading.id}`}>
                  {heading.title}
                </a>
              ))}
            </nav>
          </aside>
        )}
      </div>
    </div>
  )
}
