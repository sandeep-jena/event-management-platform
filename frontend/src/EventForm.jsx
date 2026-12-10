import { useState } from 'react'

const empty = { name: '', description: '', category: '', eventDate: '', startTime: '', endTime: '', venue: '', location: '', mode: 'OFFLINE', organizerName: '', organizerEmail: '', organizerPhone: '', bannerUrl: '', totalCapacity: '', registrationStart: '', registrationEnd: '' }
function localTime(value) {
  if (!value) return ''
  const date = new Date(value)
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16)
}

export default function EventForm({ event, token, onSaved, onUnauthorized }) {
  const [values, setValues] = useState(() => ({ ...empty, ...event,
    registrationStart: localTime(event?.registrationStart), registrationEnd: localTime(event?.registrationEnd) }))
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const change = (key, value) => setValues(current => ({ ...current, [key]: value }))

  async function save(e) {
    e.preventDefault(); setError('')
    if (!values.name.trim() || !values.category.trim()) return setError('Name and category cannot be blank.')
    if (values.endTime <= values.startTime) return setError('End time must follow start time.')
    if (values.registrationStart && values.registrationEnd && values.registrationEnd <= values.registrationStart) return setError('Registration end must follow registration start.')
    setBusy(true)
    try {
      const payload = Object.fromEntries(Object.keys(empty).map(key => [key, values[key] ?? '']))
      payload.totalCapacity = values.totalCapacity === '' || values.totalCapacity == null ? null : Number(values.totalCapacity)
      payload.registrationStart = values.registrationStart ? new Date(values.registrationStart).toISOString() : null
      payload.registrationEnd = values.registrationEnd ? new Date(values.registrationEnd).toISOString() : null
      const response = await fetch(`/api/events${event ? '/' + event.id : ''}`, { method: event ? 'PUT' : 'POST',
        headers: { Authorization: `Bearer ${token}`, 'Content-Type': 'application/json' }, body: JSON.stringify(payload) })
      if (response.status === 401) { onUnauthorized(); return }
      const data = await response.json().catch(() => ({}))
      if (!response.ok) throw new Error(data.error || 'Could not save event. Check your fields and retry.')
      onSaved(data)
    } catch (failure) { setError(failure.message) }
    finally { setBusy(false) }
  }

  return <main className="mx-auto max-w-4xl p-4 sm:p-8">
    <h1 className="text-3xl font-bold">{event ? 'Edit event' : 'Create event'}</h1>
    {error && <p role="alert" className="my-4">{error}</p>}
    <form onSubmit={save} className="my-6 rounded-xl border bg-white p-5">
      <fieldset disabled={busy} className="grid gap-5 sm:grid-cols-2">
        <label>Name<input required maxLength={255} value={values.name} onChange={e => change('name', e.target.value)} /></label>
        <label>Category<input required maxLength={100} value={values.category} onChange={e => change('category', e.target.value)} /></label>
        <label className="sm:col-span-2">Description<textarea maxLength={4000} value={values.description || ''} onChange={e => change('description', e.target.value)} /></label>
        <label>Date<input required type="date" value={values.eventDate} onChange={e => change('eventDate', e.target.value)} /></label>
        <label>Mode<select value={values.mode} onChange={e => change('mode', e.target.value)}><option value="OFFLINE">In person</option><option value="ONLINE">Online</option></select></label>
        <label>Start time<input required type="time" step="1" value={values.startTime} onChange={e => change('startTime', e.target.value)} /></label>
        <label>End time<input required type="time" step="1" value={values.endTime} onChange={e => change('endTime', e.target.value)} /></label>
        {['venue', 'location', 'organizerName', 'organizerEmail', 'organizerPhone', 'bannerUrl'].map(key => <label key={key}>{({ venue: 'Venue', location: 'Location / online details', organizerName: 'Organizer name', organizerEmail: 'Contact email', organizerPhone: 'Contact phone', bannerUrl: 'Banner URL' })[key]}
          <input type={key === 'organizerEmail' ? 'email' : 'text'} maxLength={key === 'organizerPhone' ? 25 : ['location', 'bannerUrl'].includes(key) ? 500 : 255} value={values[key] || ''} onChange={e => change(key, e.target.value)} /></label>)}
        <label>Total capacity (optional)<input type="number" min="1" max="2147483647" step="1" value={values.totalCapacity ?? ''} onChange={e => change('totalCapacity', e.target.value)} /></label>
        <p className="self-center text-sm text-slate-500">Registration dates use your local timezone and are saved as UTC.</p>
        <label>Registration opens<input type="datetime-local" value={values.registrationStart} onChange={e => change('registrationStart', e.target.value)} /></label>
        <label>Registration closes<input type="datetime-local" value={values.registrationEnd} onChange={e => change('registrationEnd', e.target.value)} /></label>
        <button className="action sm:col-span-2">{busy ? 'Saving...' : 'Save event'}</button>
      </fieldset>
    </form>
  </main>
}
