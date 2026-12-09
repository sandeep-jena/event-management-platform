import { useState } from 'react'

const withKeys = categories => categories.map(category => ({ ...category, key: crypto.randomUUID() }))

export default function TicketCategoryEditor() {
  const [eventId, setEventId] = useState(new URLSearchParams(location.search).get('eventId') || '')
  const [token, setToken] = useState('')
  const [activeEvent, setActiveEvent] = useState(null)
  const [categories, setCategories] = useState([])
  const [busy, setBusy] = useState('')
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const allocated = categories.reduce((sum, category) => sum + (Number(category.capacity) || 0), 0)

  async function request(path, options = {}) {
    const response = await fetch(`/api/events/${path}`, {
      ...options, headers: { Authorization: `Bearer ${token.trim()}`, 'Content-Type': 'application/json' },
    })
    if (response.status === 401) throw new Error('Token is missing, invalid or expired. Enter a current login token.')
    if (response.status === 403 || response.status === 404) throw new Error('Event not found or unavailable to your organization.')
    if (!response.ok) throw new Error('Could not load or save ticket categories. Check capacities and reload the event if its settings changed.')
    return response.json()
  }

  async function load(event) {
    event.preventDefault()
    setBusy('loading'); setError(''); setMessage(''); setActiveEvent(null)
    try {
      const selected = await request(eventId)
      const data = await request(`${eventId}/tickets`)
      setCategories(withKeys(data.categories))
      setActiveEvent({ ...selected, id: eventId })
      setMessage('Ticket categories loaded.')
    } catch (failure) { setError(failure.message) }
    finally { setBusy('') }
  }

  async function save(event) {
    event.preventDefault()
    setError(''); setMessage('')
    const names = new Set()
    for (const category of categories) {
      const name = category.name.trim().toLowerCase()
      if (!name || names.has(name)) return setError('Category names must be nonblank and unique.')
      names.add(name)
      const capacity = Number(category.capacity)
      if (!Number.isInteger(capacity) || capacity < 1 || capacity > 2147483647) return setError('Each capacity must be a positive integer up to 2147483647.')
      if (Number(category.price) !== 0) return setError('Only free tickets with price 0 are supported.')
    }
    if (activeEvent.totalCapacity != null && allocated > activeEvent.totalCapacity) return setError('Allocated seats exceed the event total capacity.')
    setBusy('saving')
    try {
      const payload = { categories: categories.map(category => ({
        ...(category.id != null ? { id: category.id } : {}), name: category.name.trim(),
        description: category.description || '', capacity: Number(category.capacity), price: 0,
      })) }
      const data = await request(`${activeEvent.id}/tickets`, { method: 'PUT', body: JSON.stringify(payload) })
      setCategories(withKeys(data.categories)); setMessage('Ticket categories saved.')
    } catch (failure) { setError(failure.message) }
    finally { setBusy('') }
  }

  function update(key, changes) {
    setCategories(current => current.map(category => category.key === key ? { ...category, ...changes } : category))
    setMessage('')
  }

  return <main className="mx-auto max-w-7xl p-4 text-slate-900 sm:p-8">
    <h1 className="text-3xl font-bold">Ticket categories</h1>
    <form onSubmit={load} className="my-6 grid gap-4 rounded-xl border border-slate-200 bg-white p-5 sm:grid-cols-2">
      <fieldset disabled={!!busy} className="contents">
        <label>Event ID<input required pattern="[1-9][0-9]*" value={eventId} onChange={e => { setEventId(e.target.value); setActiveEvent(null); setMessage(''); setError('') }} /></label>
        <label>Organization JWT token<input required type="password" autoComplete="off" value={token} onChange={e => { setToken(e.target.value); setActiveEvent(null); setMessage(''); setError('') }} /></label>
        <button className="action sm:col-span-2">{busy === 'loading' ? 'Loading...' : 'Open ticket categories'}</button>
      </fieldset>
    </form>
    {error && <p role="alert" className="mb-4 rounded bg-red-50 p-3 text-red-800">{error}</p>}
    {message && <p role="status" className="mb-4 rounded bg-blue-50 p-3 text-blue-800">{message}</p>}
    {activeEvent && <div className="grid items-start gap-6 lg:grid-cols-3">
      <form onSubmit={save} className="rounded-xl border border-slate-200 bg-white p-5 lg:col-span-2">
        <fieldset disabled={!!busy} className="space-y-4">
          <legend className="mb-4 text-xl font-semibold">{activeEvent.name}</legend>
          {!categories.length && <p>No ticket categories yet. Add a category to allocate seats.</p>}
          {categories.map((category, index) => <section key={category.key} className="space-y-3 rounded-lg border border-slate-200 p-4">
            <h2 className="font-semibold">Category {index + 1}</h2>
            <label>Name<input required maxLength={255} value={category.name} onChange={e => update(category.key, { name: e.target.value })} /></label>
            <label>Description (optional)<textarea maxLength={2000} value={category.description || ''} onChange={e => update(category.key, { description: e.target.value })} /></label>
            <div className="grid gap-4 sm:grid-cols-2">
              <label>Capacity<input type="number" required min="1" max="2147483647" step="1" value={category.capacity} onChange={e => update(category.key, { capacity: e.target.value })} /></label>
              <label>Price (free)<input type="number" readOnly value={0} /></label>
            </div>
            <button type="button" onClick={() => { setCategories(categories.filter(item => item.key !== category.key)); setMessage('') }}>Remove category</button>
          </section>)}
          <button type="button" disabled={categories.length >= 50} onClick={() => { setCategories([...categories, { key: crypto.randomUUID(), name: '', description: '', capacity: 1, price: 0 }]); setMessage('') }}>Add category</button>
          <button className="action w-full">{busy === 'saving' ? 'Saving...' : 'Save ticket categories'}</button>
        </fieldset>
      </form>
      <aside className="space-y-3 rounded-xl border border-slate-200 bg-white p-5 lg:sticky lg:top-6">
        <h2 className="text-xl font-semibold">Capacity allocation</h2>
        <p>Event total capacity: {activeEvent.totalCapacity ?? 'Not configured'}</p>
        <p>Total allocated seats: {allocated}</p>
        <p>Remaining unallocated capacity: {activeEvent.totalCapacity == null ? 'No event limit configured' : activeEvent.totalCapacity - allocated}</p>
        {activeEvent.totalCapacity != null && allocated > activeEvent.totalCapacity && <p role="alert" className="text-red-800">Allocation exceeds the event capacity.</p>}
        <p className="text-sm text-slate-500">These figures describe category allocation. Remaining registration seats require participant counts.</p>
      </aside>
    </div>}
  </main>
}
