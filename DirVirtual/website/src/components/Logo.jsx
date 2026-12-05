import { Link } from 'react-router-dom'

export default function Logo({ link = true, size = 34 }) {
  const mark = (
    <svg width={size} height={size} viewBox="0 0 32 32" fill="none" aria-hidden="true">
      <path
        d="M16 2 29 9v14L16 30 3 23V9L16 2Z"
        fill="rgba(163,230,53,.08)"
        stroke="#a3e635"
        strokeWidth="1.5"
      />
      <path d="M13 11.2v9.6l7.4-4.8L13 11.2Z" fill="#a3e635" />
    </svg>
  )

  const inner = (
    <>
      {mark}
      <span className="brand-copy">
        <span className="brand-name">
          Black<span>Box</span>
        </span>
        <span className="brand-sub">Virtual Engine</span>
      </span>
    </>
  )

  if (!link) return <span className="brand">{inner}</span>
  return (
    <Link to="/" className="brand" aria-label="BlackBox home">
      {inner}
    </Link>
  )
}
