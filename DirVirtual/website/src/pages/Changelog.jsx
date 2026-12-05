import { Link } from 'react-router-dom'
import ReleaseNotesRaw from '../../../RELEASE_NOTES.md?raw'
import Markdown from '../components/Markdown'
import Icon from '../components/Icons'
import { SITE } from '../data/site'

const ReleaseNotes = ReleaseNotesRaw.replace(/^#\s+.*\r?\n/, '')

export default function Changelog() {
  return (
    <div className="page">
      <section className="page-hero">
        <div className="hero-glow small" aria-hidden="true" />
        <div className="container">
          <span className="eyebrow">
            <span className="pulse-dot" />
            Changelog
          </span>
          <h1>What changed in BlackBox.</h1>
          <p className="page-lead">
            Release notes for the current build — new features, bug fixes and the details behind
            them. For the full commit history, see the repository.
          </p>
          <div className="release-meta">
            <span className="pill">Version {SITE.version}</span>
            <span className="pill warn">Latest build</span>
            <a
              href={`${SITE.repo}/commits/main`}
              target="_blank"
              rel="noreferrer"
              className="text-link"
            >
              Commit history <Icon name="external" size={14} />
            </a>
          </div>
        </div>
      </section>

      <section className="container section-tight">
        <div className="prose-card">
          <Markdown>{ReleaseNotes}</Markdown>
        </div>

        <div className="changelog-footer">
          <Link to="/download" className="btn btn-primary">
            <Icon name="download" size={17} /> Download version {SITE.version}
          </Link>
          <Link to="/docs/troubleshooting" className="btn btn-ghost">
            Troubleshooting guide
          </Link>
        </div>
      </section>
    </div>
  )
}
