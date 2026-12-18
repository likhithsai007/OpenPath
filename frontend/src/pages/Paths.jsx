import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { pathsApi } from '../api/client'
import { useAuth } from '../context/AuthContext'

export default function Paths() {
  const { user } = useAuth()
  const [paths, setPaths] = useState([])
  const [loading, setLoading] = useState(true)
  const [message, setMessage] = useState('')

  const load = async () => {
    setLoading(true)
    try {
      const { data } = await pathsApi.list({ page: 0, size: 20 })
      setPaths(data.content || data || [])
    } catch (error) {
      setMessage(error.response?.data?.message || 'Learning paths could not be loaded.')
    } finally { setLoading(false) }
  }

  useEffect(() => { load() }, [])

  const enroll = async (id) => {
    if (!user) { setMessage('Sign in to join a learning path.'); return }
    try {
      await pathsApi.enroll(id)
      setMessage('You are enrolled. Your next step is ready on the dashboard.')
    } catch (error) { setMessage(error.response?.data?.message || 'Could not join this path.') }
  }

  return <div className="section-wrap paths-page">
    <div className="section-heading"><div><p className="eyebrow">CURATED ROUTES</p><h1>Learning paths</h1><p className="muted">A sequence of resources with a clear next step.</p></div>{user?.role === 'CONTRIBUTOR' && <Link className="button" to="/paths/new">Create a path</Link>}</div>
    {message && <div className="notice">{message}</div>}
    {loading ? <div className="loading">Loading paths…</div> : <div className="path-grid">{paths.length ? paths.map((path, index) => <article className="path-card" key={path.id}><div className="path-number">{String(index + 1).padStart(2, '0')}</div><p className="eyebrow">{path.items?.length || 0} STEPS · {path.status}</p><h2><Link to={`/paths/${path.id}`}>{path.title}</Link></h2><p>{path.description || 'A considered route through useful resources.'}</p><div className="path-footer"><span>{path.items?.slice(0, 2).map((item) => item.resourceTitle).join(' · ') || 'Curated resources'}</span><button className="text-button" onClick={() => enroll(path.id)}>Join path →</button></div></article>) : <div className="empty-state"><strong>No published paths yet.</strong><span>Come back soon for curated routes.</span></div>}</div>}
  </div>
}
