import { useState } from 'react'
import ParticipantsDashboard from './ParticipantsDashboard'
import EventForm from './EventForm'
import LandingPageEditor from './LandingPageEditor'
import RegistrationFormEditor from './RegistrationFormEditor'
import TicketCategoryEditor from './TicketCategoryEditor'

export default function OrganizerEvents() {
  const [session, setSession] = useState(null)
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [events, setEvents] = useState([])
  const [selected, setSelected] = useState(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const [section, setSection] = useState('edit')
  const [creating, setCreating] = useState(false)
  const [message, setMessage] = useState('')
  const [signUp, setSignUp] = useState(false)
  const [organizationName, setOrganizationName] = useState('')
  const [phone, setPhone] = useState('')

  function switchAuth() {
    setSignUp(current => !current); setPassword(''); setError(''); setMessage('')
  }

  async function register(e) {
    e.preventDefault(); setError(''); setMessage('')
    if (!organizationName.trim()) return setError('Organization name cannot be blank.')
    if (!/^[+0-9() .-]{7,25}$/.test(phone) || !/[0-9]/.test(phone)) return setError('Enter a valid phone number using 7–25 characters.')
    if (!password.trim() || password.length < 8 || password.length > 72) return setError('Password must contain 8–72 characters.')
    setBusy(true)
    try {
      const response = await fetch('/api/organizations/register', { method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name: organizationName.trim(), email: email.trim(), phone, password }) })
      const data = await response.json().catch(() => ({}))
      if (!response.ok) throw new Error(response.status === 409 ? 'This email is already registered. Log in or use a different email.'
        : data.error || 'Could not create your account. Please try again.')
      setEmail(data.email || email.trim()); setPassword(''); setSignUp(false)
      setOrganizationName(''); setPhone('')
      setMessage('Account created successfully. Log in using your new credentials.')
    } catch (failure) { setError(failure.message) }
    finally { setBusy(false) }
  }

  function saved(event) {
    setEvents(current => [event, ...current.filter(item => item.id !== event.id)])
    setSelected(event); setCreating(false); setMessage('Event saved.')
  }

  async function publish() {
    setBusy(true); setError(''); setMessage('')
    try {
      const response = await fetch(`/api/events/${selected.id}/${selected.published ? 'unpublish' : 'publish'}`, {
        method: 'POST', headers: { Authorization: `Bearer ${session.token}` },
      })
      if (response.status === 401) { expire(); return }
      const data = await response.json().catch(() => ({}))
      if (!response.ok) throw new Error(data.error || 'Could not change publication status.')
      saved(data); setMessage(data.published ? 'Event published.' : 'Event unpublished.')
    } catch (failure) { setError(failure.message) }
    finally { setBusy(false) }
  }

  function expire() {
    setSession(null); setSelected(null); setEvents([]); setCreating(false); setMessage('')
    setError('Your session has expired. Please log in again.')
  }

  async function loadEvents(token) {
    const response = await fetch('/api/events', { headers: { Authorization: `Bearer ${token}` } })
    if (response.status === 401) { expire(); return }
    if (!response.ok) throw new Error('Could not load events. Please retry.')
    setEvents(await response.json())
  }

  async function login(e) {
    e.preventDefault(); setBusy(true); setError(''); setMessage('')
    try {
      const response = await fetch('/api/organizations/login', { method: 'POST',
        headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ email, password }) })
      if (!response.ok) throw new Error(response.status === 401 ? 'Invalid email or password.' : 'Login failed. Please retry.')
      const data = await response.json()
      setSession(data); setPassword('')
      await loadEvents(data.token)
    } catch (failure) { setError(failure.message) }
    finally { setBusy(false) }
  }

  async function refresh() {
    setBusy(true); setError('')
    try { await loadEvents(session.token) }
    catch (failure) { setError(failure.message) }
    finally { setBusy(false) }
  }

  if (!session) return <main className="login-page mx-auto max-w-lg p-4 sm:p-8">
    <h1 className="text-3xl font-bold">{signUp ? 'Create organization account' : 'Organization login'}</h1>
    <p className="my-4">{signUp ? 'Register your organization to start managing events.' : 'Log in to view your events and participants.'}</p>
    {error && <p role="alert" className="my-4 text-red-800">{error}</p>}
    {message && <p role="status" className="my-4">{message}</p>}
    <form onSubmit={signUp ? register : login} className="space-y-4 rounded-xl border bg-white p-5">
      <fieldset disabled={busy} className="space-y-4">
        {signUp && <label>Organization name<input required maxLength={255} autoComplete="organization" value={organizationName} onChange={e => setOrganizationName(e.target.value)} /></label>}
        <label>Email<input required type="email" maxLength={255} autoComplete="username" value={email} onChange={e => setEmail(e.target.value)} /></label>
        {signUp && <label>Phone<input required type="tel" minLength={7} maxLength={25} autoComplete="tel" value={phone} onChange={e => setPhone(e.target.value)} /></label>}
        <label>Password<input required type="password" minLength={signUp ? 8 : undefined} maxLength={signUp ? 72 : undefined} autoComplete={signUp ? 'new-password' : 'current-password'} value={password} onChange={e => setPassword(e.target.value)} /></label>
        {signUp && <p className="text-sm text-slate-500">Use 8–72 characters for your password.</p>}
        <button className="action w-full">{busy ? signUp ? 'Creating account...' : 'Logging in...' : signUp ? 'Create account' : 'Log in'}</button>
        <button type="button" className="w-full" onClick={switchAuth}>{signUp ? 'Already have an account? Log in' : 'New organization? Create account'}</button>
      </fieldset>
    </form>
  </main>

  return <>
    <div className="mx-auto flex max-w-7xl flex-wrap items-center gap-3 px-4 pt-6 sm:px-8">
      <div className="flex min-w-0 max-w-full items-center gap-3 rounded-xl border border-indigo-200 bg-indigo-50 px-4 py-3 max-sm:w-full sm:mr-auto">
        <span aria-hidden="true" className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-indigo-100 text-lg font-bold text-indigo-700">
          {session.organization.name?.trim().charAt(0).toUpperCase() || 'O'}
        </span>
        <div className="min-w-0">
          <p className="text-xs font-semibold tracking-wider text-indigo-600">ORGANIZATION</p>
          <p className="break-words text-base font-bold text-indigo-950">{session.organization.name}</p>
        </div>
      </div>
      <button onClick={() => { setSelected(null); setCreating(false); setError(''); setMessage('') }}>My events</button>
      <button onClick={() => { setSelected(null); setCreating(true); setSection('edit'); setMessage(''); setError('') }}>Create event</button>
      <button className="logout-action" onClick={() => { setSession(null); setSelected(null); setEvents([]); setCreating(false); setMessage(''); setError('') }}>Log out</button>
    </div>
    {message && <p role="status" className="mx-auto my-4 max-w-7xl">{message}</p>}
    {selected && <div className="mx-auto max-w-7xl px-4 pt-5 sm:px-8">
      <h2 className="mb-3 text-xl font-semibold">Manage {selected.name}</h2>
      <nav aria-label="Manage event" className="workspace-nav flex flex-wrap gap-2">
        {Object.entries({ edit: 'Edit event', landing: 'Landing page', registration: 'Registration form', tickets: 'Tickets', participants: 'Participants' }).map(([key, label]) => <button key={key} aria-pressed={section === key} onClick={() => setSection(key)}>{label}</button>)}
        <button className={selected.published ? 'unpublish-action' : 'publish-action'} disabled={busy} onClick={publish}>{busy ? 'Updating...' : selected.published ? 'Unpublish event' : 'Publish event'}</button>
        {selected.published && <a className="self-center px-3 text-indigo-700 underline" href={`/event/${selected.slug}`} target="_blank" rel="noreferrer">View public page</a>}
      </nav>
      {error && <p role="alert" className="mt-4">{error}</p>}
    </div>}
    {creating ? <EventForm key="new" token={session.token} onSaved={saved} onUnauthorized={expire} /> : selected ? <>
      <div hidden={section !== 'edit'}><EventForm key={selected.id} event={selected} token={session.token} onSaved={saved} onUnauthorized={expire} /></div>
      <div hidden={section !== 'landing'}><LandingPageEditor key={selected.id} eventId={selected.id} eventDescription={selected.description} token={session.token} onUnauthorized={expire} /></div>
      <div hidden={section !== 'registration'}><RegistrationFormEditor key={selected.id} eventId={selected.id} token={session.token} onUnauthorized={expire} /></div>
      <div hidden={section !== 'tickets'}><TicketCategoryEditor key={selected.id} eventId={selected.id} token={session.token} onUnauthorized={expire} /></div>
      <div hidden={section !== 'participants'}><ParticipantsDashboard key={selected.id} eventId={selected.id} eventName={selected.name} token={session.token} onUnauthorized={expire} /></div>
    </> : <main className="mx-auto max-w-7xl p-4 sm:p-8">
      <h1 className="text-3xl font-bold">My events</h1>
      <button className="my-4" disabled={busy} onClick={refresh}>{busy ? 'Loading...' : 'Refresh events'}</button>
      {error && <p role="alert" className="mb-4 text-red-800">{error}</p>}
      {!busy && !events.length && !error && <p>You have no events yet.</p>}
      <ul className="grid gap-5 sm:grid-cols-2 lg:grid-cols-3">{events.map(event => <li key={event.id} className="event-card rounded-xl border bg-white p-5">
        <div className="mb-4 flex items-center justify-between gap-3"><span className="event-date">{event.eventDate}</span><span className={event.published ? 'event-status published' : 'event-status'}>{event.published ? 'Published' : 'Draft'}</span></div>
        <h2 className="break-words text-xl font-semibold">{event.name}</h2>
        <p className="mb-6 mt-3 text-sm text-slate-500">{event.mode === 'ONLINE' ? 'Online event' : event.venue || event.location || 'In-person event'}</p>
        <div className="mt-auto flex flex-wrap gap-2">
          <button className="action" onClick={() => { setSelected(event); setSection('landing'); setMessage(''); setError('') }}>Manage event</button>
          <button onClick={() => { setSelected(event); setSection('edit'); setMessage(''); setError('') }}>Edit event</button>
          <button onClick={() => { setSelected(event); setSection('participants'); setMessage(''); setError('') }}>Participants</button>
        </div>
      </li>)}</ul>
    </main>}
  </>
}
