import { useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { pathsApi, resourcesApi } from '../api/client'

const blankItem = () => ({ resourceId: '', prerequisiteSequenceNo: '' })

export default function PathBuilder() {
  const navigate = useNavigate()
  const [resources, setResources] = useState([])
  const [form, setForm] = useState({ title: '', description: '' })
  const [items, setItems] = useState([blankItem()])
  const [message, setMessage] = useState('')
  const [loading, setLoading] = useState(true)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    resourcesApi.list({ page: 0, size: 100 }).then(({ data }) => setResources(data.content || data || [])).catch((error) => setMessage(error.response?.data?.message || 'Published resources could not be loaded.')).finally(() => setLoading(false))
  }, [])

  const updateItem = (index, field, value) => setItems((current) => current.map((item, itemIndex) => itemIndex === index ? { ...item, [field]: value } : item))
  const addItem = () => setItems((current) => [...current, blankItem()])
  const removeItem = (index) => setItems((current) => current.length === 1 ? current : current.filter((_, itemIndex) => itemIndex !== index))

  const submit = async (event) => {
    event.preventDefault()
    setBusy(true)
    setMessage('')
    try {
      if (!items.every((item) => item.resourceId)) throw new Error('Choose a resource for every step.')
      const body = { title: form.title, description: form.description, items: items.map((item, index) => ({ resourceId: Number(item.resourceId), sequenceNo: index + 1, prerequisiteSequenceNo: item.prerequisiteSequenceNo ? Number(item.prerequisiteSequenceNo) : null })) }
      const { data } = await pathsApi.create(body)
      await pathsApi.publish(data.id)
      navigate('/paths')
    } catch (error) { setMessage(error.response?.data?.message || error.message || 'Could not create the path.') } finally { setBusy(false) }
  }

  return <div className="section-wrap form-page"><div className="section-heading"><div><p className="eyebrow">CONTRIBUTOR STUDIO</p><h1>Build a learning path</h1><p className="muted">Choose published resources and put them in an order learners can follow.</p></div></div><form className="wide-form" onSubmit={submit}><div className="form-grid"><label className="field"><span>Path title</span><input required value={form.title} onChange={(event) => setForm({ ...form, title: event.target.value })} placeholder="For example, Accessible web basics" /></label><label className="field"><span>Short description</span><input value={form.description} onChange={(event) => setForm({ ...form, description: event.target.value })} placeholder="What will learners be able to do?" /></label></div><div className="path-builder-list"><div className="builder-heading"><div><h2>Path steps</h2><p className="muted">Start with the first resource. A step can require an earlier step.</p></div><span>{items.length} {items.length === 1 ? 'step' : 'steps'}</span></div>{loading ? <div className="loading">Loading published resources…</div> : items.map((item, index) => <div className="builder-row" key={index}><span className="builder-step">{String(index + 1).padStart(2, '0')}</span><label className="field"><span>Resource</span><select required value={item.resourceId} onChange={(event) => updateItem(index, 'resourceId', event.target.value)}><option value="">Choose a resource</option>{resources.map((resource) => <option key={resource.id} value={resource.id}>{resource.title} · {resource.durationMinutes} min</option>)}</select></label><label className="field"><span>Prerequisite</span><select value={item.prerequisiteSequenceNo} onChange={(event) => updateItem(index, 'prerequisiteSequenceNo', event.target.value)}><option value="">None</option>{items.slice(0, index).map((_, previousIndex) => <option key={previousIndex + 1} value={previousIndex + 1}>Step {previousIndex + 1}</option>)}</select></label><button type="button" className="text-button remove-step" onClick={() => removeItem(index)} disabled={items.length === 1}>Remove</button></div>)}<button type="button" className="button button-ghost add-step" onClick={addItem}>＋ Add another step</button></div>{message && <div className="notice error">{message}</div>}<button disabled={busy || loading || !resources.length} className="button" type="submit">{busy ? 'Publishing…' : 'Create and publish path ↗'}</button></form></div>
}
