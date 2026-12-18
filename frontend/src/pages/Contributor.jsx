import { useRef, useState } from 'react'
import { resourcesApi } from '../api/client'

const initialForm = { title: '', topic: '', language: 'en', level: 'BEGINNER', format: 'ARTICLE', durationMinutes: 15, url: '', fileSizeMb: '', lowBandwidth: true }
const initialAccess = { captions: false, keyboardNavigation: true, altText: true, contrast: true, documentFormat: true }
const fileFormats = ['PDF', 'DOC', 'DOCX', 'XLS', 'XLSX', 'CSV']
const extensionFormat = (filename = '') => ({ pdf: 'PDF', doc: 'DOC', docx: 'DOCX', xls: 'XLS', xlsx: 'XLSX', csv: 'CSV' }[filename.split('.').pop()?.toLowerCase()])

export default function Contributor() {
  const [form, setForm] = useState(initialForm)
  const [accessibility, setAccessibility] = useState(initialAccess)
  const [sourceType, setSourceType] = useState('LINK')
  const [file, setFile] = useState(null)
  const [message, setMessage] = useState('')
  const [busy, setBusy] = useState(false)
  const fileInput = useRef(null)

  const update = (event) => {
    const { name, value, type, checked } = event.target
    setForm((current) => ({ ...current, [name]: type === 'checkbox' ? checked : value }))
  }
  const chooseFile = (event) => {
    const selected = event.target.files?.[0] || null
    setFile(selected)
    const inferredFormat = extensionFormat(selected?.name)
    if (inferredFormat) setForm((current) => ({ ...current, format: inferredFormat, fileSizeMb: selected ? (selected.size / 1024 / 1024).toFixed(2) : '' }))
  }
  const submit = async (event) => {
    event.preventDefault(); setBusy(true); setMessage('')
    const accessibilityAttrs = JSON.stringify(accessibility)
    try {
      let response
      if (sourceType === 'UPLOAD') {
        if (!file) throw new Error('Choose a document before submitting.')
        const body = new FormData()
        Object.entries(form).forEach(([key, value]) => { if (key !== 'url' && key !== 'fileSizeMb') body.append(key, String(value)) })
        body.append('accessibilityAttrs', accessibilityAttrs); body.append('file', file)
        response = await resourcesApi.upload(body)
      } else {
        response = await resourcesApi.create({ ...form, durationMinutes: Number(form.durationMinutes), fileSizeMb: form.fileSizeMb ? Number(form.fileSizeMb) : null, accessibilityAttrs })
      }
      await resourcesApi.submit(response.data.id)
      setMessage('Resource saved and sent to the review queue.')
      setForm(initialForm); setAccessibility(initialAccess); setFile(null)
      if (fileInput.current) fileInput.current.value = ''
    } catch (error) { setMessage(error.response?.data?.message || error.message || 'Could not submit resource.') } finally { setBusy(false) }
  }

  return <div className="section-wrap form-page"><div className="section-heading"><div><p className="eyebrow">CONTRIBUTOR STUDIO</p><h1>Share a resource</h1><p className="muted">Give learners enough context to choose what fits.</p></div></div><form className="wide-form" onSubmit={submit}><div className="source-toggle" role="group" aria-label="Resource source"><button type="button" className={sourceType === 'LINK' ? 'source-option active' : 'source-option'} onClick={() => setSourceType('LINK')}>External link</button><button type="button" className={sourceType === 'UPLOAD' ? 'source-option active' : 'source-option'} onClick={() => setSourceType('UPLOAD')}>Upload document</button></div><p className="form-help">{sourceType === 'UPLOAD' ? 'Upload a PDF, Word, Excel, or CSV document. Files can be up to 25 MB.' : 'Share a public HTTP or HTTPS learning resource.'}</p><div className="form-grid"><Field label="Title" name="title" value={form.title} onChange={update} required /><Field label="Topic" name="topic" value={form.topic} onChange={update} required /><Field label="Language code" name="language" value={form.language} onChange={update} required /><Select label="Level" name="level" value={form.level} onChange={update} options={['BEGINNER', 'INTERMEDIATE', 'ADVANCED']} /><Select label="Format" name="format" value={form.format} onChange={update} options={sourceType === 'UPLOAD' ? fileFormats : ['ARTICLE', 'VIDEO', 'AUDIO', ...fileFormats]} /><Field label="Duration (minutes)" name="durationMinutes" type="number" min="1" value={form.durationMinutes} onChange={update} required />{sourceType === 'LINK' ? <Field label="External URL" name="url" type="url" value={form.url} onChange={update} required /> : <label className="field"><span>Document file</span><input ref={fileInput} type="file" accept=".pdf,.doc,.docx,.xls,.xlsx,.csv" onChange={chooseFile} required /><small>{file ? `${file.name} · ${(file.size / 1024 / 1024).toFixed(2)} MB` : 'PDF, DOC, DOCX, XLS, XLSX, or CSV'}</small></label>}{sourceType === 'LINK' && <Field label="File size (MB)" name="fileSizeMb" type="number" step="0.01" value={form.fileSizeMb} onChange={update} />}<label className="check-label form-check"><input type="checkbox" name="lowBandwidth" checked={form.lowBandwidth} onChange={update} /> Suitable for low bandwidth</label></div><fieldset className="accessibility-fieldset"><legend>Accessibility details</legend><p className="form-help">Tell reviewers what learners can expect. You can select more than one.</p><div className="accessibility-grid">{[['captions', 'Captions or transcript'], ['keyboardNavigation', 'Keyboard navigation'], ['altText', 'Alternative text'], ['contrast', 'Strong colour contrast'], ['documentFormat', 'Accessible document format']].map(([key, label]) => <label className="check-label" key={key}><input type="checkbox" checked={accessibility[key]} onChange={(event) => setAccessibility((current) => ({ ...current, [key]: event.target.checked }))} /> {label}</label>)}</div></fieldset>{message && <div className={message.includes('sent') ? 'notice' : 'notice error'}>{message}</div>}<button disabled={busy} className="button" type="submit">{busy ? 'Uploading…' : 'Submit for review ↗'}</button></form></div>
}

function Field({ label, ...props }) { return <label className="field"><span>{label}</span><input {...props} /></label> }
function Select({ label, options, ...props }) { return <label className="field"><span>{label}</span><select {...props}>{options.map((option) => <option key={option}>{option}</option>)}</select></label> }
