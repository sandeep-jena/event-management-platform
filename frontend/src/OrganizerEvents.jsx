import { useState } from 'react'
import ParticipantsDashboard from './ParticipantsDashboard'

export default function OrganizerEvents() {
  const [session, setSession] = useState(null)
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [events, setEvents] = useState([])
  const [selected, setSelected] = useState(null)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  function expire() {
    setSession(null); setSelected(null); setEvents([])
    setError('Your session has expired. Please log in again.')
  }

  async function loadEvents(token) {
    const response = await fetch('/api/events', { headers: { Authorization: `Bearer ${token}` } })
    if (response.status === 401) { expire(); return }
    if (!response.ok) throw new Error('Could not load events. Please retry.')
    setEvents(await response.json())
  }

  async function login(e) {
    e.preventDefault(); setBusy(true); setError('')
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

  if (!session) return <main className="mx-auto max-w-lg p-4 sm:p-8">
    <h1 className="text-3xl font-bold">Organization login</h1>
    <p className="my-4">Log in to view your events and participants.</p>
    {error && <p role="alert" className="my-4 text-red-800">{error}</p>}
    <form onSubmit={login} className="space-y-4 rounded-xl border bg-white p-5">
      <fieldset disabled={busy} className="space-y-4">
        <label>Email<input required type="email" autoComplete="username" value={email} onChange={e => setEmail(e.target.value)} /></label>
        <label>Password<input required type="password" autoComplete="current-password" value={password} onChange={e => setPassword(e.target.value)} /></label>
        <button className="action">{busy ? 'Logging in...' : 'Log in'}</button>
      </fieldset>
    </form>
  </main>

  return <>
    <div className="mx-auto flex max-w-7xl flex-wrap items-center gap-3 px-4 pt-6 sm:px-8">
      <span>{session.organization.name}</span>
      <button onClick={() => { setSelected(null); setError('') }}>My events</button>
      <button onClick={() => { setSession(null); setSelected(null); setEvents([]); setError('') }}>Log out</button>
    </div>
    {selected ? <ParticipantsDashboard key={selected.id} eventId={selected.id} eventName={selected.name}
      token={session.token} onUnauthorized={expire} /> : <main className="mx-auto max-w-7xl p-4 sm:p-8">
      <h1 className="text-3xl font-bold">My events</h1>
      <button className="my-4" disabled={busy} onClick={refresh}>{busy ? 'Loading...' : 'Refresh events'}</button>
      {error && <p role="alert" className="mb-4 text-red-800">{error}</p>}
      {!busy && !events.length && !error && <p>You have no events yet.</p>}
      <ul className="grid gap-4 sm:grid-cols-2">{events.map(event => <li key={event.id} className="rounded-xl border bg-white p-5">
        <h2 className="text-xl font-semibold">{event.name}</h2><p className="my-3">{event.eventDate}</p>
        <button onClick={() => setSelected(event)}>Participants</button>
      </li>)}</ul>
    </main>}
  </>
}
