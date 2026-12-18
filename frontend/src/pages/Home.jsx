import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { resourcesApi } from '../api/client'
import ResourceCard from '../components/ResourceCard'

const empty = { language: '', level: '', format: '', maxDuration: '', lowBandwidth: false, query: '' }

export default function Home() {
  const [filters, setFilters] = useState(empty)
  const [page, setPage] = useState({ content: [], totalPages: 0 })
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const search = async (next = filters, pageNo = 0) => {
    setLoading(true)
    setError('')
    try {
      const { query, lowBandwidth, maxDuration, ...rest } = next
      const { data } = await resourcesApi.list({ ...rest, q: query || undefined, maxDuration: maxDuration || undefined, lowBandwidth: lowBandwidth ? true : undefined, page: pageNo, size: 9 })
      setPage(data)
    } catch (err) {
      setError(err.response?.data?.message || 'Could not load resources. Is the API running?')
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { search() }, [])

  const update = (event) => {
    const { name, value, type, checked } = event.target
    setFilters({ ...filters, [name]: type === 'checkbox' ? checked : value })
  }

  return <>
    <section className="landing-hero">
      <div className="landing-hero-copy">
        <div className="hero-kicker"><span className="kicker-dot" /> OPEN ACCESS / HUMAN PROGRESS</div>
        <h1>Learning that meets people <em>where they are.</em></h1>
        <p className="landing-lede">Find useful knowledge in your language, at your level, and within the limits of your connection.</p>
        <div className="hero-actions"><a href="#catalogue" className="button">Explore the catalogue <span>↓</span></a><Link to="/paths" className="button button-ghost">Browse learning paths <span>↗</span></Link></div>
        <div className="hero-note"><span className="hero-note-index">01</span><span><strong>Choose your conditions.</strong> OpenPath makes the next step easier to see.</span></div>
      </div>
      <div className="landing-hero-visual" aria-label="OpenPath learning route preview">
        <div className="visual-grid" /><div className="visual-glow" /><div className="visual-orbit orbit-one" /><div className="visual-orbit orbit-two" />
        <div className="visual-label visual-label-top">THE OPENPATH INDEX <span>LIVE / 01</span></div>
        <div className="visual-panel visual-main-panel"><div className="panel-topline"><span className="panel-status"><i /> YOUR NEXT ROUTE</span><span className="panel-code">OP / 04</span></div><h2>Design for<br /><em>everyone.</em></h2><p>6 resources · 42 minutes · low bandwidth</p><div className="panel-progress"><span /><span /><span /><span /><span /><span /></div><div className="panel-footer"><span>CURATED LEARNING PATH</span><strong>Open path ↗</strong></div></div>
        <div className="visual-panel visual-mini-panel"><span className="mini-label">01 / RESOURCE</span><strong>Accessible<br />web basics</strong><span className="mini-meta">PDF · EN · 12 MIN</span></div>
        <div className="visual-caption"><span>Filter by what matters</span><span className="caption-line" /><span>Language / bandwidth / format</span></div>
      </div>
    </section>

    <section className="signal-strip" aria-label="OpenPath highlights"><div><span className="signal-number">01</span><strong>Find what fits</strong><small>Language, level, format</small></div><div><span className="signal-number">02</span><strong>Follow a route</strong><small>Curated paths, clear steps</small></div><div><span className="signal-number">03</span><strong>Keep moving</strong><small>Progress that stays visible</small></div><div className="signal-end"><span>BUILT FOR REAL CONNECTIONS</span><i>↗</i></div></section>

    <section className="landing-intro section-wrap"><div className="intro-index">[ THE IDEA ]</div><div><h2>Good learning starts with <em>the right conditions.</em></h2><p>OpenPath brings accessible resources into one calm, useful place. Search with intention, save what helps, and move through a path that respects your time and your bandwidth.</p><Link to="/register" className="text-link">Join the open path <span>↗</span></Link></div></section>

    <section id="catalogue" className="catalogue section-wrap landing-catalogue"><div className="section-heading"><div><p className="eyebrow">THE OPENPATH INDEX</p><h2>Start with what you need.</h2><p className="catalogue-subtitle">A growing library of resources checked for context and access.</p></div><span className="result-note"><b>{page.totalElements || 0}</b> resources indexed</span></div>
      <form className="filter-bar landing-filter" onSubmit={(event) => { event.preventDefault(); search(filters) }}><label className="search-field"><span>⌕</span><input name="query" value={filters.query} onChange={update} placeholder="Search a topic or resource" aria-label="Search resources" /></label><select name="language" value={filters.language} onChange={update} aria-label="Language"><option value="">Language</option><option value="en">English</option><option value="te">Telugu</option><option value="hi">Hindi</option></select><select name="level" value={filters.level} onChange={update} aria-label="Level"><option value="">Any level</option><option value="BEGINNER">Beginner</option><option value="INTERMEDIATE">Intermediate</option><option value="ADVANCED">Advanced</option></select><select name="format" value={filters.format} onChange={update} aria-label="Format"><option value="">Format</option><option value="ARTICLE">Article</option><option value="VIDEO">Video</option><option value="AUDIO">Audio</option><option value="PDF">PDF</option><option value="DOC">Word document</option><option value="DOCX">Word document (DOCX)</option><option value="XLS">Excel workbook</option><option value="XLSX">Excel workbook (XLSX)</option><option value="CSV">CSV</option></select><input className="duration-filter" name="maxDuration" type="number" min="1" value={filters.maxDuration} onChange={update} placeholder="Max min" aria-label="Maximum duration in minutes" /><label className="check-label"><input type="checkbox" name="lowBandwidth" checked={filters.lowBandwidth} onChange={update} /> Low bandwidth</label><button className="button button-small" type="submit">Filter results</button></form>
      {error && <div className="notice error">{error}</div>}{loading ? <div className="loading">Loading the catalogue…</div> : page.content?.length ? <div className="resource-grid">{page.content.map((resource) => <ResourceCard resource={resource} key={resource.id} />)}</div> : <div className="empty-state"><strong>No published resources yet.</strong><span>Try another filter or check back soon.</span></div>}
      {page.totalPages > 1 && <div className="pagination"><button disabled={page.number === 0} onClick={() => search(filters, page.number - 1)}>← Previous</button><span>Page {(page.number || 0) + 1} of {page.totalPages}</span><button disabled={page.number + 1 >= page.totalPages} onClick={() => search(filters, page.number + 1)}>Next →</button></div>}
    </section>

    <section className="condition-section section-wrap"><div className="condition-heading"><p className="eyebrow">MAKE IT YOURS</p><h2>Search by the conditions<br /><em>that shape your day.</em></h2></div><div className="condition-grid"><a href="#catalogue" className="condition-card"><span className="condition-no">01</span><strong>Your language</strong><p>Find resources that speak the way you learn.</p><span className="condition-arrow">↗</span></a><a href="#catalogue" className="condition-card"><span className="condition-no">02</span><strong>Your bandwidth</strong><p>Choose materials that work with your connection.</p><span className="condition-arrow">↗</span></a><a href="#catalogue" className="condition-card"><span className="condition-no">03</span><strong>Your format</strong><p>Read, watch, listen, or download and keep going.</p><span className="condition-arrow">↗</span></a></div></section>

    <section className="how section-wrap landing-how" id="how"><div><p className="eyebrow">A CLEARER WAY IN</p><h2>One clear route,<br /><em>many ways in.</em></h2><p className="how-lede">OpenPath connects discovery with momentum. Every feature is designed to help a learner take one useful next step.</p></div><div className="how-grid"><div className="step-card"><span className="step">01</span><h3>Choose what fits</h3><p>Filter by language, level, format and bandwidth before you begin.</p></div><div className="step-card"><span className="step">02</span><h3>Follow your path</h3><p>Save resources and move through ordered learning paths at your pace.</p></div><div className="step-card"><span className="step">03</span><h3>See your progress</h3><p>Keep the next step visible, with completion and bookmarks in one place.</p></div></div></section>

    <section className="landing-cta section-wrap"><div><p className="eyebrow">YOUR NEXT STEP IS OPEN</p><h2>Make a little room<br />for <em>what’s next.</em></h2></div><div><p>Join a growing learning community built around access, clarity, and progress.</p><Link to="/register" className="button">Create your account <span>↗</span></Link></div></section>
  </>
}
