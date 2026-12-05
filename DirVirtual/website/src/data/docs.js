import DocsRaw from '../../../Docs.md?raw'

const SLUG_OVERRIDES = {
  'API Reference': 'api-reference',
  'Frequently Asked Questions': 'faq',
}

function slugify(title) {
  return (
    SLUG_OVERRIDES[title] ||
    title
      .toLowerCase()
      .replace(/&/g, 'and')
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/^-+|-+$/g, '')
  )
}

function splitSections(markdown) {
  const lines = markdown.split('\n')
  const sections = []
  let current = null

  for (const line of lines) {
    const heading = line.match(/^##\s+(.+?)\s*$/)
    if (heading && !line.startsWith('###')) {
      const title = heading[1]

      if (title.toLowerCase() === 'table of contents') {
        current = { title, skip: true }
        continue
      }

      current = { title, slug: slugify(title), body: [] }
      sections.push(current)
      continue
    }

    if (current && !current.skip) current.body.push(line)
  }

  return sections
    .filter((section) => !section.skip && section.body.length)
    .map((section) => ({
      title: section.title,
      slug: section.slug,
      body: section.body.join('\n').trim(),
    }))
}

export const DOC_TITLE = 'BlackBox User Guide'
export const DOC_SECTIONS = splitSections(DocsRaw)
export const DOC_RAW = DocsRaw
