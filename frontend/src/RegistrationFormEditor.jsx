import { useState } from 'react'

const types = ['TEXT', 'EMAIL', 'PHONE', 'NUMBER', 'DROPDOWN', 'RADIO', 'CHECKBOX', 'DATE']
const choice = type => ['DROPDOWN', 'RADIO', 'CHECKBOX'].includes(type)
const inputTypes = { TEXT: 'text', EMAIL: 'email', PHONE: 'tel', NUMBER: 'number', DATE: 'date' }

export default function RegistrationFormEditor() {
  const [eventId, setEventId] = useState(new URLSearchParams(location.search).get('eventId') || '')
  const [token, setToken] = useState('')
  const [activeEvent, setActiveEvent] = useState(null)
  const [fields, setFields] = useState([])
  const [busy, setBusy] = useState('')
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')

  async function request(id, options = {}) {
    const response = await fetch(`/api/events/${id}/registration-form`, {
      ...options, headers: { Authorization: `Bearer ${token.trim()}`, 'Content-Type': 'application/json' },
    })
    if (response.status === 401) throw new Error('Token is invalid or expired. Enter a current organization login token.')
    if (response.status === 403 || response.status === 404) throw new Error('Event not found or unavailable to your organization.')
    if (!response.ok) throw new Error('Could not save or load the form. Check the configuration and try again.')
    return response.json()
  }

  async function load(event) {
    event.preventDefault()
    setBusy('loading'); setError(''); setMessage(''); setActiveEvent(null)
    try {
      const data = await request(eventId)
      setFields([...data.fields].sort((a, b) => a.displayOrder - b.displayOrder))
      setActiveEvent(eventId)
      setMessage('Registration form loaded.')
    } catch (failure) { setError(failure.message) }
    finally { setBusy('') }
  }

  async function save(event) {
    event.preventDefault()
    setError(''); setMessage('')
    const ids = new Set()
    for (const field of fields) {
      if (!field.label.trim()) return setError('Each field needs a nonblank label.')
      if (!/^[a-zA-Z0-9_-]{1,64}$/.test(field.id) || ids.has(field.id)) return setError('Field IDs must be valid and unique.')
      ids.add(field.id)
      if (choice(field.fieldType)) {
        const options = field.options.map(option => option.trim().toLowerCase())
        if (!options.length || options.length > 100 || options.some(option => !option || option.length > 255) || new Set(options).size !== options.length) {
          return setError('Choice fields need 1–100 nonblank, unique options, each at most 255 characters.')
        }
      }
    }
    setBusy('saving')
    try {
      const payload = { fields: fields.map((field, displayOrder) => ({ ...field, label: field.label.trim(), displayOrder,
        options: choice(field.fieldType) ? field.options.map(option => option.trim()) : [] })) }
      const data = await request(activeEvent, { method: 'PUT', body: JSON.stringify(payload) })
      setFields(data.fields); setMessage('Registration form saved.')
    } catch (failure) { setError(failure.message) }
    finally { setBusy('') }
  }

  function update(id, changes) {
    setFields(current => current.map(field => field.id === id ? { ...field, ...changes } : field))
    setMessage('')
  }

  function move(index, direction) {
    const reordered = [...fields]
    const field = reordered.splice(index, 1)[0]
    reordered.splice(index + direction, 0, field)
    setFields(reordered); setMessage('')
  }

  return <main className="mx-auto max-w-7xl p-4 text-slate-900 sm:p-8">
    <h1 className="text-3xl font-bold">Registration form editor</h1>
    <form onSubmit={load} className="my-6 grid gap-4 rounded-xl border border-slate-200 bg-white p-5 sm:grid-cols-2">
      <fieldset disabled={!!busy} className="contents">
        <label>Event ID<input required pattern="[1-9][0-9]*" value={eventId} onChange={e => { setEventId(e.target.value); setActiveEvent(null) }} /></label>
        <label>Organization JWT token<input required type="password" autoComplete="off" value={token} onChange={e => { setToken(e.target.value); setActiveEvent(null) }} /></label>
        <button className="action sm:col-span-2">{busy === 'loading' ? 'Loading...' : 'Open registration form'}</button>
      </fieldset>
    </form>
    {error && <p role="alert" className="mb-4 rounded bg-red-50 p-3 text-red-800">{error}</p>}
    {message && <p role="status" className="mb-4 rounded bg-blue-50 p-3 text-blue-800">{message}</p>}
    {activeEvent && <div className="grid items-start gap-6 lg:grid-cols-2">
      <form onSubmit={save} className="rounded-xl border border-slate-200 bg-white p-5">
        <fieldset disabled={!!busy} className="space-y-4">
          <legend className="mb-4 text-xl font-semibold">Form fields</legend>
          {!fields.length && <p>No custom fields yet. Add a field to start.</p>}
          {fields.map((field, index) => <section key={field.id} className="space-y-3 rounded-lg border border-slate-200 p-4">
            <p className="break-all text-sm text-slate-500">ID: {field.id}</p>
            <label>Label<input required maxLength={255} value={field.label} onChange={e => update(field.id, { label: e.target.value })} /></label>
            <label>Type<select value={field.fieldType} onChange={e => update(field.id, { fieldType: e.target.value, options: choice(e.target.value) ? [''] : [] })}>{types.map(type => <option key={type}>{type}</option>)}</select></label>
            <label className="flex items-center gap-2"><input type="checkbox" checked={field.required} onChange={e => update(field.id, { required: e.target.checked })} />Required</label>
            {choice(field.fieldType) && <label>Options (one per line)<textarea required value={field.options.join('\n')} onChange={e => update(field.id, { options: e.target.value.split('\n') })} /></label>}
            <div className="flex flex-wrap gap-2">
              <button type="button" disabled={index === 0} onClick={() => move(index, -1)}>Move up</button>
              <button type="button" disabled={index === fields.length - 1} onClick={() => move(index, 1)}>Move down</button>
              <button type="button" onClick={() => { setFields(fields.filter(item => item.id !== field.id)); setMessage('') }}>Remove</button>
            </div>
          </section>)}
          <button type="button" disabled={fields.length >= 50} onClick={() => { setFields([...fields, { id: crypto.randomUUID(), label: '', fieldType: 'TEXT', required: false, displayOrder: fields.length, options: [] }]); setMessage('') }}>Add field</button>
          <button className="action w-full">{busy === 'saving' ? 'Saving...' : 'Save registration form'}</button>
        </fieldset>
      </form>
      <aside className="min-w-0 rounded-xl border border-slate-200 bg-white p-5 lg:sticky lg:top-6">
        <h2 className="mb-2 text-xl font-semibold">Live preview</h2>
        <p className="mb-5 text-sm text-slate-500">Preview only. Participant registration is not available here.</p>
        <div className="space-y-5">
          {fields.map(field => <PreviewField key={field.id} field={field} />)}
          {!fields.length && <p className="text-slate-500">Your fields will appear here.</p>}
        </div>
      </aside>
    </div>}
  </main>
}

function PreviewField({ field }) {
  const label = `${field.label || 'Untitled field'}${field.required ? ' *' : ''}`
  if (field.fieldType === 'RADIO' || field.fieldType === 'CHECKBOX') return <fieldset>
    <legend className="mb-2 text-sm font-medium">{label}</legend>
    {field.options.map((option, index) => <label key={index} className="flex items-center gap-2">
      <input type={field.fieldType === 'RADIO' ? 'radio' : 'checkbox'} name={`preview-${field.id}`} />{option || 'Option'}
    </label>)}
  </fieldset>
  return <label>{label}{field.fieldType === 'DROPDOWN'
    ? <select defaultValue=""><option value="" disabled>Select an option</option>{field.options.map((option, index) => <option key={index} value={index}>{option || 'Option'}</option>)}</select>
    : <input type={inputTypes[field.fieldType]} aria-required={field.required} />}</label>
}
