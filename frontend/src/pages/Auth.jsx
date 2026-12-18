import { useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'

const errorMessage = (error, fallback) => {
  if (!error.response) return 'OpenPath API is unavailable. Start the backend on port 8081 and try again.'
  return error.response.data?.message || fallback
}

export function Login() {
  const { login } = useAuth()
  const nav = useNavigate()
  const location = useLocation()
  const [form, setForm] = useState({ email: '', password: '' })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async (event) => {
    event.preventDefault()
    setBusy(true)
    setError('')
    try { await login(form); nav(location.state?.from || '/dashboard') }
    catch (err) { setError(errorMessage(err, 'Sign in failed')) }
    finally { setBusy(false) }
  }

  return <AuthLayout title="Welcome back" subtitle="Continue your learning journey.">
    <form onSubmit={submit} className="auth-form">
      <Field label="Email" type="email" value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} />
      <Field label="Password" type="password" value={form.password} onChange={(event) => setForm({ ...form, password: event.target.value })} />
      {error && <div className="notice error">{error}</div>}
      <button disabled={busy} className="button full">{busy ? 'Signing in…' : 'Sign in'}</button>
    </form>
    <p className="auth-switch">New to OpenPath? <Link to="/register">Create an account</Link></p>
  </AuthLayout>
}

export function Register() {
  const { register } = useAuth()
  const nav = useNavigate()
  const [form, setForm] = useState({ name: '', email: '', password: '', role: 'LEARNER', preferredLanguage: 'en', reminderOptIn: false })
  const [error, setError] = useState('')
  const [busy, setBusy] = useState(false)

  const submit = async (event) => {
    event.preventDefault()
    setBusy(true)
    setError('')
    try { await register(form); nav('/dashboard') }
    catch (err) { setError(errorMessage(err, 'Registration failed')) }
    finally { setBusy(false) }
  }

  return <AuthLayout title="Open a new path" subtitle="Create a free account to save and complete resources.">
    <form onSubmit={submit} className="auth-form">
      <Field label="Name" value={form.name} onChange={(event) => setForm({ ...form, name: event.target.value })} />
      <Field label="Email" type="email" value={form.email} onChange={(event) => setForm({ ...form, email: event.target.value })} />
      <Field label="Password" type="password" value={form.password} onChange={(event) => setForm({ ...form, password: event.target.value })} hint="At least 8 characters" />
      <div className="field"><label htmlFor="role">I am joining as</label><select id="role" value={form.role} onChange={(event) => setForm({ ...form, role: event.target.value })}><option value="LEARNER">Learner</option><option value="CONTRIBUTOR">Content contributor</option><option value="REVIEWER">Content reviewer</option></select></div>
      {form.role === 'REVIEWER' && <Field label="Reviewer invite code" type="password" value={form.reviewerInviteCode || ''} onChange={(event) => setForm({ ...form, reviewerInviteCode: event.target.value })} />}
      {error && <div className="notice error">{error}</div>}
      <button disabled={busy} className="button full">{busy ? 'Creating…' : 'Create account'}</button>
    </form>
    <p className="auth-switch">Reviewer access requires an administrator-issued invite code.</p>
    <p className="auth-switch">Already have an account? <Link to="/login">Sign in</Link></p>
  </AuthLayout>
}

function AuthLayout({ title, subtitle, children }) {
  return <div className="auth-page"><section className="auth-panel"><div className="auth-heading"><p className="eyebrow">OPENPATH ACCESS</p><h1>{title}</h1><p>{subtitle}</p></div>{children}</section><aside className="auth-aside"><span className="quote-mark">“</span><p>Learning should meet you where you are.</p><span className="aside-caption">OpenPath · accessible learning discovery</span></aside></div>
}

function Field({ label, hint, ...props }) {
  return <label className="field"><span>{label}</span><input {...props} />{hint && <small>{hint}</small>}</label>
}
