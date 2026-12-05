import { useRef, useState } from 'react'
import Icon from './Icons'

export async function copyText(text) {
  try {
    if (navigator.clipboard?.writeText) {
      await navigator.clipboard.writeText(text)
      return
    }
  } catch {
    // Fall back to the legacy selection-based approach.
  }
  const area = document.createElement('textarea')
  area.value = text
  area.style.position = 'fixed'
  area.style.opacity = '0'
  document.body.appendChild(area)
  area.select()
  document.execCommand('copy')
  document.body.removeChild(area)
  return Promise.resolve()
}

export function CopyButton({ text, label = 'Copy', className = 'copy-btn' }) {
  const [copied, setCopied] = useState(false)
  const timer = useRef(null)

  async function handleCopy() {
    await copyText(text)
    setCopied(true)
    clearTimeout(timer.current)
    timer.current = setTimeout(() => setCopied(false), 1800)
  }

  return (
    <button type="button" className={className} onClick={handleCopy} aria-label={label}>
      <Icon name={copied ? 'check' : 'copy'} size={15} />
      <span>{copied ? 'Copied' : label}</span>
    </button>
  )
}

export default function CodeBlock({
  code,
  title,
  lang = 'bash',
  icon = 'terminal',
  className = '',
}) {
  return (
    <div className={`code-block ${className}`}>
      <div className="code-head">
        <span className="code-title">
          <Icon name={icon} size={14} />
          {title || lang}
        </span>
        <CopyButton text={code} />
      </div>
      <pre>
        <code>
          {code.split('\n').map((line, index) => {
            const trimmed = line.trimStart()
            if (trimmed.startsWith('#') || trimmed.startsWith('//')) {
              return (
                <span key={index} className="tok-comment">
                  {line}
                  {'\n'}
                </span>
              )
            }
            if (trimmed.startsWith('$')) {
              const position = line.indexOf('$')
              return (
                <span key={index}>
                  <span className="tok-prompt">$</span>
                  {line.slice(position + 1)}
                  {'\n'}
                </span>
              )
            }
            return (
              <span key={index}>
                {line}
                {'\n'}
              </span>
            )
          })}
        </code>
      </pre>
    </div>
  )
}
