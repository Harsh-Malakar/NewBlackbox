import ReactMarkdown from 'react-markdown'
import remarkGfm from 'remark-gfm'
import CodeBlock from './CodeBlock'
import { slugify } from '../utils'

function textOf(node) {
  if (node == null || node === false) return ''
  if (typeof node === 'string' || typeof node === 'number') return String(node)
  if (Array.isArray(node)) return node.map(textOf).join('')
  if (node.props) return textOf(node.props.children)
  return ''
}

function headingId(children) {
  return slugify(textOf(children))
}

function extractCode(children) {
  const child = Array.isArray(children) ? children[0] : children
  const className = child?.props?.className || ''
  const lang = className.replace('language-', '') || 'code'
  const content = child?.props?.children
  const raw = Array.isArray(content) ? content.join('') : String(content ?? '')
  return { lang, raw: raw.replace(/\n$/, '') }
}

const heading = (Tag) =>
  function Heading({ children, node, ...props }) {
    const id = headingId(children)
    return (
      <Tag id={id} {...props}>
        {children}
        <a className="heading-anchor" href={`#${id}`} aria-label="Link to this section">
          #
        </a>
      </Tag>
    )
  }

export default function Markdown({ children }) {
  return (
    <div className="markdown">
      <ReactMarkdown
        remarkPlugins={[remarkGfm]}
        components={{
          h1: heading('h1'),
          h2: heading('h2'),
          h3: heading('h3'),
          h4: heading('h4'),
          pre({ children }) {
            const { lang, raw } = extractCode(children)
            return (
              <CodeBlock
                code={raw}
                lang={lang}
                title={lang === 'code' ? 'plain text' : lang}
                icon={['bash', 'sh', 'shell'].includes(lang) ? 'terminal' : 'fileCode'}
              />
            )
          },
          code({ className, children, node, ...props }) {
            if (className?.includes('language-')) {
              return (
                <code className={className} {...props}>
                  {children}
                </code>
              )
            }
            return (
              <code className="inline-code" {...props}>
                {children}
              </code>
            )
          },
          table({ children }) {
            return (
              <div className="table-wrap">
                <table>{children}</table>
              </div>
            )
          },
          a({ href = '', children, node, ...props }) {
            const external = /^https?:\/\//.test(href)
            return (
              <a
                href={href}
                {...props}
                {...(external ? { target: '_blank', rel: 'noreferrer' } : {})}
              >
                {children}
              </a>
            )
          },
          img({ src = '', alt = '', node, ...props }) {
            return <img src={src} alt={alt} loading="lazy" {...props} />
          },
        }}
      >
        {children}
      </ReactMarkdown>
    </div>
  )
}
