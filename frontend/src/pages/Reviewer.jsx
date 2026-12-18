import { useEffect, useState } from 'react'
import { api, resourcesApi } from '../api/client'
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts'

const initialChecklist = { captions: false, keyboardNavigation: false, altText: false, contrast: false, documentFormat: false }

export default function Reviewer() {
  const [items, setItems] = useState([])
  const [report, setReport] = useState(null)
  const [checklist, setChecklist] = useState(initialChecklist)
  const [comments, setComments] = useState('')
  const [message, setMessage] = useState('')
  const [error, setError] = useState('')
  const load = () => api.get('/resources/review-queue', { params: { page: 0, size: 20 } }).then(({ data }) => setItems(data.content || [])).catch((error) => setError(error.response?.data?.message || 'The review queue could not be loaded.'))
  useEffect(() => { load(); api.get('/reports/accessibility').then(({ data }) => setReport(data)).catch(() => {}) }, [])

  const exportReport = async () => {
    try {
      const { data } = await api.get('/reports/accessibility.csv', { responseType: 'blob' })
      const url = URL.createObjectURL(data); const link = document.createElement('a'); link.href = url; link.download = 'openpath-accessibility-report.csv'; link.click(); URL.revokeObjectURL(url)
    } catch { setError('Could not export the report.') }
  }
  const review = async (id, decision) => {
    setMessage('')
    setError('')
    try {
      await resourcesApi.review(id, { decision, checklistJson: JSON.stringify(checklist), comments: comments.trim() || (decision === 'APPROVED' ? 'Accessibility review approved.' : 'Please add the missing accessibility details.') })
      if (decision === 'APPROVED') await resourcesApi.publish(id)
      setMessage(decision === 'APPROVED' ? 'Resource approved and published.' : 'Changes requested from the contributor.')
      setChecklist(initialChecklist); setComments(''); load()
    } catch (error) { setError(error.response?.data?.message || error.message || 'Could not record the review.') }
  }
  const chartData = report ? Object.entries(report.publishedByLanguage || {}).map(([language, resources]) => ({ language: language.toUpperCase(), resources })) : []

  return <div className="section-wrap review-page"><div className="section-heading"><div><p className="eyebrow">REVIEWER WORKSPACE</p><h1>Approval queue</h1><p className="muted">Check the details before a resource becomes discoverable.</p></div><button className="button button-small" onClick={exportReport}>Export report ↓</button></div>{report && <section className="report-panel"><div className="report-cards"><div><span>Published</span><strong>{report.publishedResources}</strong></div><div><span>Low bandwidth</span><strong>{report.lowBandwidthCoveragePercent}%</strong></div><div><span>Path starts</span><strong>{report.pathStarts}</strong></div><div><span>Completions</span><strong>{report.pathCompletions}</strong></div><div><span>Views</span><strong>{report.resourceViews}</strong></div></div><div className="chart-wrap"><h2>Published resources by language</h2>{chartData.length ? <ResponsiveContainer width="100%" height={210}><BarChart data={chartData}><CartesianGrid stroke="#2b2d2d" vertical={false} /><XAxis dataKey="language" stroke="#9b9b95" /><YAxis allowDecimals={false} stroke="#9b9b95" /><Tooltip contentStyle={{ background: '#171919', border: '1px solid #2b2d2d', color: '#f5f4ef' }} /><Bar dataKey="resources" fill="#b8f45d" radius={[2, 2, 0, 0]} /></BarChart></ResponsiveContainer> : <p className="muted">No published resources in this report period.</p>}</div></section>}{(error || message) && <div className={error ? 'notice error' : 'notice'} role={error ? 'alert' : 'status'}>{error || message}</div>}<section className="review-tools"><div><h2>Accessibility checklist</h2><p className="muted">Select only the accessibility features you verified. Leave unavailable or inapplicable features unchecked. You can approve without selecting every option.</p></div><div className="accessibility-grid">{[['captions', 'Captions or transcript'], ['keyboardNavigation', 'Keyboard navigation'], ['altText', 'Alternative text'], ['contrast', 'Strong colour contrast'], ['documentFormat', 'Accessible document format']].map(([key, label]) => <label className="check-label" key={key}><input type="checkbox" checked={checklist[key]} onChange={(event) => { setChecklist((current) => ({ ...current, [key]: event.target.checked })); setMessage(''); setError('') }} /> {label}</label>)}</div><label className="field"><span>Reviewer note</span><textarea rows="2" value={comments} onChange={(event) => setComments(event.target.value)} placeholder="Add a helpful note for the contributor" /></label></section><div className="queue">{items.length ? items.map((resource) => <div className="queue-row" key={resource.id}><div><span className="format-tag">{resource.format}</span><h3>{resource.title}</h3><p>{resource.topic} · {resource.language} · {resource.durationMinutes} min</p></div><div className="queue-actions"><button className="button button-small" onClick={() => review(resource.id, 'APPROVED')}>Approve</button><button className="button button-small button-ghost" onClick={() => review(resource.id, 'CHANGES_REQUESTED')}>Request changes</button></div></div>) : <div className="empty-state"><strong>The queue is clear.</strong><span>New submissions will appear here.</span></div>}</div></div>
}
