import { Link } from 'react-router-dom'
import Icon from '../components/Icons'

export default function NotFound() {
  return (
    <div className="container missing">
      <span className="eyebrow-plain">Error 404</span>
      <h1>This page is not in the sandbox.</h1>
      <p className="muted">
        The link may be wrong or the page may have moved. Try the overview, the download page or
        the documentation.
      </p>
      <div className="missing-actions">
        <Link to="/" className="btn btn-primary">
          Back to overview
        </Link>
        <Link to="/docs" className="btn btn-ghost">
          <Icon name="book" size={16} /> Documentation
        </Link>
      </div>
    </div>
  )
}
