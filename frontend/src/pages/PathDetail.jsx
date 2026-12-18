import { useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { api, pathsApi } from '../api/client'
import { useAuth } from '../context/AuthContext'

export default function PathDetail() {
  const { id } = useParams()
  const { user } = useAuth()
  const [path, setPath] = useState(null)
  const [enrollment, setEnrollment] = useState(null)
  const [done, setDone] = useState(new Set())
  const [message, setMessage] = useState('')

  useEffect(() => {
    let active = true
    async function load() {
      try {
        const { data } = await pathsApi.get(id)
        if (active) setPath(data)
        if (!user) return
        const { data: enrollments } = await api.get('/enrollments')
        const found = enrollments.find((item) => String(item.pathId) === String(id))
        if (found && active) {
          setEnrollment(found)
          const { data: progress } = await api.get(`/enrollments/${found.id}/progress`)
          setDone(new Set(progress.filter((item) => item.status === 'COMPLETED').map((item) => item.pathItemId)))
        }
      } catch (error) { if (active) setMessage(error.response?.data?.message || 'This path could not be loaded.') }
    }
    load()
    return () => { active = false }
  }, [id, user])

  const stepById = useMemo(() => new Map((path?.items || []).map((item, index) => [item.id, index + 1])), [path])

  const enroll = async () => {
    if (!user) { setMessage('Sign in to join this learning path.'); return }
    try { const { data } = await pathsApi.enroll(id); setEnrollment(data); setMessage('You are enrolled in this path.') }
    catch (error) { setMessage(error.response?.data?.message || 'Could not join this path.') }
  }

  const complete = async (itemId) => {
    if (!enrollment) return
    try {
      await api.patch(`/enrollments/${enrollment.id}/progress/${itemId}`, { status: 'COMPLETED' })
      setDone((current) => new Set([...current, itemId]))
      setMessage('Progress saved.')
    } catch (error) { setMessage(error.response?.data?.message || 'Complete the previous step first.') }
  }

  if (!path) return <div className="section-wrap detail-loading">{message || 'Loading path…'}</div>
  const completed = path.items?.filter((item) => done.has(item.id)).length || 0
  const percent = path.items?.length ? Math.round((completed / path.items.length) * 100) : 0

  return <div className="section-wrap path-detail"><Link to="/paths" className="back-link">← Back to paths</Link><div className="section-heading"><div><p className="eyebrow">LEARNING PATH</p><h1>{path.title}</h1><p className="muted">{path.description || 'A considered route through useful resources.'}</p>{enrollment && <div className="path-progress-summary"><span>{completed} of {path.items?.length || 0} steps complete</span><span className="progress-track"><i style={{ width: `${percent}%` }} /></span></div>}</div>{user?.role === 'LEARNER' && !enrollment && <button className="button" onClick={enroll}>Join path ↗</button>}</div>{message && <div className="notice">{message}</div>}<div className="path-steps">{path.items?.map((item, index) => <div className={`path-step ${done.has(item.id) ? 'is-complete' : ''}`} key={item.id}><span className="step">{String(index + 1).padStart(2, '0')}</span><div><strong>{item.resourceTitle || 'Learning resource'}</strong><span>{item.durationMinutes} min · {item.prerequisiteItemId ? `Requires step ${stepById.get(item.prerequisiteItemId) || '?'}` : 'Start here'}</span></div><div className="step-actions"><Link className="text-button" to={`/resources/${item.resourceId}`}>Open ↗</Link>{enrollment && <button className="button button-small" disabled={done.has(item.id)} onClick={() => complete(item.id)}>{done.has(item.id) ? 'Completed' : 'Mark complete'}</button>}</div></div>)}</div></div>
}
