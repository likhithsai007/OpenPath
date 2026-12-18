import { useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { bookmarksApi, resourcesApi, resolveResourceUrl } from '../api/client'
import { useAuth } from '../context/AuthContext'

export default function ResourceDetail() {
  const { id } = useParams(); const { user } = useAuth()
  const [resource, setResource] = useState(null); const [saved, setSaved] = useState(false); const [message, setMessage] = useState('')
  useEffect(() => { resourcesApi.get(id).then(({ data }) => setResource(data)).catch(() => setMessage('Resource could not be found.')) }, [id])
  useEffect(() => { if (user?.role === 'LEARNER') bookmarksApi.list({ page: 0, size: 100 }).then(({ data }) => setSaved((data.content || []).some((bookmark) => String(bookmark.resourceId) === String(id)))).catch(() => {}) }, [id, user])
  const accessibility = useMemo(() => { try { return JSON.parse(resource?.accessibilityAttrs || '{}') } catch { return {} } }, [resource])
  if (!resource) return <div className="section-wrap detail-loading">{message || 'Loading resource…'}</div>
  const toggleBookmark = async () => {
    if (!user) { setMessage('Sign in to save resources.'); return }
    try { if (saved) await resourcesApi.unbookmark(id); else await resourcesApi.bookmark(id); setSaved(!saved); setMessage(saved ? 'Removed from your saved resources.' : 'Saved to your dashboard.') }
    catch (error) { setMessage(error.response?.data?.message || 'Could not update saved resources.') }
  }
  const resourceUrl = resolveResourceUrl(resource.url)
  const actionLabel = resource.uploadedFile ? (resource.format === 'PDF' ? 'Open PDF ↗' : 'Download file ↓') : 'Open resource ↗'
  const accessibilityLabels = { captions: 'Captions or transcript', keyboardNavigation: 'Keyboard navigation', altText: 'Alternative text', contrast: 'Strong colour contrast', documentFormat: 'Accessible document format' }
  return <div className="section-wrap detail-page"><Link to="/#catalogue" className="back-link">← Back to catalogue</Link><div className="detail-layout"><article><div className="detail-tags"><span className="format-tag">{resource.format}</span><span className="bandwidth">{resource.lowBandwidth ? '◎ Low bandwidth' : '◌ Standard bandwidth'}</span></div><h1>{resource.title}</h1><p className="detail-lede">{resource.topic} · {resource.language.toUpperCase()} · {resource.level.toLowerCase()}</p><div className="detail-actions"><a className="button" href={resourceUrl} target="_blank" rel="noreferrer">{actionLabel}</a>{user?.role === 'LEARNER' && <button className="button button-ghost" onClick={toggleBookmark}>{saved ? '✓ Saved' : '＋ Save resource'}</button>}</div>{message && <div className="notice">{message}</div>}<div className="detail-copy"><h2>About this resource</h2><p>A carefully catalogued learning resource with access information surfaced up front, so you can decide whether it fits your time, language and connection.</p><h2>Accessibility details</h2>{Object.keys(accessibility).length ? <ul className="detail-checklist">{Object.entries(accessibility).map(([key, value]) => <li key={key} className={value ? 'is-available' : ''}><span>{value ? '✓' : '○'}</span>{accessibilityLabels[key] || key}</li>)}</ul> : <p>No accessibility details were provided.</p>}</div></article><aside className="detail-aside"><div><span>ESTIMATED TIME</span><strong>{resource.durationMinutes} min</strong></div><div><span>FORMAT</span><strong>{resource.format}</strong></div><div><span>ACCESS</span><strong>{resource.lowBandwidth ? 'Low bandwidth' : 'Standard'}</strong></div>{resource.uploadedFile && <div><span>FILE</span><strong>{resource.originalFilename}</strong></div>}</aside></div></div>
}
