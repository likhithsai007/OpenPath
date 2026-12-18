import { useEffect, useState } from 'react'
import { Link, Navigate } from 'react-router-dom'
import { api, bookmarksApi, pathsApi, resourcesApi } from '../api/client'
import { useAuth } from '../context/AuthContext'

export default function Dashboard() {
  const { user } = useAuth()

  if (user?.role === 'CONTRIBUTOR') return <Navigate to="/contribute" replace />
  if (user?.role === 'REVIEWER') return <Navigate to="/review" replace />

  return <LearnerDashboard key={user?.userId} />
}

function LearnerDashboard() {
  const { user } = useAuth()
  const [paths, setPaths] = useState([])
  const [saved, setSaved] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    let active = true
    async function load() {
      setLoading(true)
      setError('')
      const [enrollmentResult, bookmarkResult] = await Promise.allSettled([
        api.get('/enrollments'),
        bookmarksApi.list({ page: 0, size: 6 }),
      ])
      try {
        if (enrollmentResult.status === 'rejected') throw enrollmentResult.reason
        const enrollments = enrollmentResult.value.data || []
        const enrichedPaths = await Promise.all(enrollments.map(async (enrollment) => {
          const [pathResult, progressResult] = await Promise.allSettled([
            pathsApi.get(enrollment.pathId),
            api.get(`/enrollments/${enrollment.id}/progress`),
          ])
          return {
            enrollment,
            path: pathResult.status === 'fulfilled' ? pathResult.value.data : null,
            progress: progressResult.status === 'fulfilled' ? progressResult.value.data : [],
          }
        }))
        const bookmarkPage = bookmarkResult.status === 'fulfilled' ? bookmarkResult.value.data : { content: [] }
        const bookmarks = bookmarkPage.content || bookmarkPage || []
        const savedResources = await Promise.all(bookmarks.map(async (bookmark) => {
          const result = await resourcesApi.get(bookmark.resourceId).catch(() => null)
          return result ? { bookmark, resource: result.data } : null
        }))
        if (active) {
          setPaths(enrichedPaths)
          setSaved(savedResources.filter(Boolean))
          if (bookmarkResult.status === 'rejected') setError('Your saved resources could not be loaded.')
        }
      } catch (loadError) {
        if (active) setError(loadError.response?.data?.message || 'Your dashboard could not be loaded.')
      } finally {
        if (active) setLoading(false)
      }
    }
    load()
    return () => { active = false }
  }, [])

  const activePaths = paths.filter(({ enrollment }) => enrollment.status === 'ACTIVE').length
  const completedPaths = paths.filter(({ enrollment }) => enrollment.status === 'COMPLETED').length

  return <div className="section-wrap dashboard">
    <div className="dashboard-head">
      <div><p className="eyebrow">YOUR DASHBOARD</p><h1>Good to see you, {user?.name?.split(' ')[0] || 'learner'}.</h1><p className="muted">Pick up where you left off, or find a new route to follow.</p></div>
      <Link className="button" to="/#catalogue">Explore catalogue</Link>
    </div>
    {error && <div className="notice error">{error}</div>}
    <div className="stats-row"><div><span>Active paths</span><strong>{activePaths}</strong></div><div><span>Saved resources</span><strong>{saved.length}</strong></div><div><span>Completed</span><strong>{completedPaths}</strong></div></div>
    {loading ? <div className="loading">Loading your progress…</div> : <div className="dashboard-grid">
      <section className="dashboard-card"><div className="card-heading"><h2>Your learning paths</h2><Link to="/paths">View all →</Link></div>
        {paths.length ? paths.map(({ enrollment, path, progress }) => {
          const total = path?.items?.length || 0
          const completed = progress.filter((item) => item.status === 'COMPLETED').length
          const percent = total ? Math.round((completed / total) * 100) : 0
          return <div className="list-row dashboard-path-row" key={enrollment.id}><div><strong>{path?.title || 'Learning path'}</strong><span>{completed} of {total} steps · {enrollment.status?.toLowerCase()}</span><span className="progress-track"><i style={{ width: `${percent}%` }} /></span></div><Link to={`/paths/${enrollment.pathId}`} className="row-action">Open ↗</Link></div>
        }) : <Empty text="You have not joined a path yet." link="Browse learning paths" to="/paths" />}
      </section>
      <section className="dashboard-card"><div className="card-heading"><h2>Saved resources</h2><Link to="/#catalogue">Discover more →</Link></div>
        {saved.length ? saved.map(({ bookmark, resource }) => <div className="list-row" key={bookmark.id}><div><strong>{resource.title}</strong><span>{resource.format} · {resource.durationMinutes} min</span></div><Link to={`/resources/${resource.id}`} className="row-action">Open ↗</Link></div>) : <Empty text="Save resources to build your own route." link="Explore resources" to="/#catalogue" />}
      </section>
    </div>}
  </div>
}

function Empty({ text, link, to }) { return <div className="empty-inline"><span>{text}</span><Link to={to}>{link} →</Link></div> }
