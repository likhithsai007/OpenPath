import { Link } from 'react-router-dom'
export default function ResourceCard({ resource }) {
  return <article className="resource-card">
    <div className="card-top"><span className="format-tag">{resource.format}</span><span className="bandwidth">{resource.lowBandwidth ? '◎ Low bandwidth' : '◌ Standard'}</span></div>
    <h3><Link to={`/resources/${resource.id}`}>{resource.title}</Link></h3><p className="muted">{resource.topic} · {resource.language.toUpperCase()}</p>
    <div className="card-meta"><span>{resource.level.toLowerCase()}</span><span>{resource.durationMinutes} min</span><span>↗ Open resource</span></div>
  </article>
}
