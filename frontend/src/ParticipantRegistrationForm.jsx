import { useEffect, useState } from 'react'

const inputTypes = { TEXT: 'text', EMAIL: 'email', PHONE: 'tel', NUMBER: 'number', DATE: 'date' }

export default function ParticipantRegistrationForm({ slug, event }) {
  const [fields, setFields] = useState([])
  const [tickets, setTickets] = useState([])
  const [answers, setAnswers] = useState({})
  const [email, setEmail] = useState('')
  const [ticketId, setTicketId] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [confirmation, setConfirmation] = useState(null)

  useEffect(() => {
    const controller = new AbortController()
    setLoading(true); setError('')
    Promise.all(['registration-form', 'tickets'].map(async path => {
      const response = await fetch(`/api/public/events/${slug}/${path}`, { credentials: 'omit', signal: controller.signal })
      if (!response.ok) throw new Error(response.status === 404 ? 'This event is no longer available.' : 'Could not load registration options. Please refresh to retry.')
      return response.json()
    })).then(([form, categories]) => {
      setFields([...form.fields].sort((a, b) => a.displayOrder - b.displayOrder))
      setTickets(categories.categories)
    }).catch(failure => { if (failure.name !== 'AbortError') setError(failure.message) })
      .finally(() => { if (!controller.signal.aborted) setLoading(false) })
    return () => controller.abort()
  }, [slug])

  const update = (id, values) => setAnswers(current => ({ ...current, [id]: values }))
  const closed = event.registrationClosed || (event.registrationStart && Date.now() < Date.parse(event.registrationStart))
    || (event.registrationEnd && Date.now() >= Date.parse(event.registrationEnd))

  async function submit(e) {
    e.preventDefault(); setError('')
    for (const field of fields) {
      if (field.label.trim().toLowerCase() === 'phone number'
          && (field.required || (answers[field.id] || []).length)
          && !/^[0-9]{10}$/.test((answers[field.id] || [])[0] || '')) {
        return setError('Phone number must contain exactly 10 digits.')
      }
      if (field.required && !(answers[field.id] || []).some(value => value.trim())) return setError(`Please answer ${field.label}.`)
    }
    setSaving(true)
    try {
      const payload = { ticketCategoryId: Number(ticketId), email, answers: Object.fromEntries(fields.map(field => [field.id, answers[field.id] || []])) }
      const response = await fetch(`/api/public/events/${slug}/registrations`, {
        method: 'POST', credentials: 'omit', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload),
      })
      const data = await response.json().catch(() => ({}))
      if (!response.ok) throw new Error(data.error || (response.status === 409 ? 'Registration is closed, full, or this email is already registered.' : response.status === 404 ? 'This event is no longer available.' : 'Registration failed. Please check your answers and retry.'))
      setConfirmation(data)
    } catch (failure) { setError(failure.message) }
    finally { setSaving(false) }
  }

  if (confirmation) return <div role="status" className="mt-4 space-y-3 break-words">
    <h3 className="text-xl font-semibold">Registration confirmed</h3>
    <p>Registration ID: <strong>{confirmation.registrationId}</strong></p>
    <p>Event: {confirmation.eventName}</p><p>Ticket: {confirmation.ticketCategoryName}</p>
    <p>Keep your registration ID for reference.</p>
  </div>
  if (loading) return <p role="status" className="mt-4">Loading registration options...</p>

  return <form onSubmit={submit} className="mt-5 max-w-xl space-y-5">
    {error && <p role="alert" className="rounded bg-red-50 p-3 text-red-800">{error}</p>}
    {closed && <p role="status">Registration is currently closed or outside its registration window.</p>}
    {!tickets.length && <p>No ticket categories are currently available. Please check back later.</p>}
    <fieldset disabled={saving || !!closed || !tickets.length} className="space-y-5">
      <label>Participant email<input required type="email" maxLength={255} autoComplete="email" value={email} onChange={e => setEmail(e.target.value)} /></label>
      <label>Ticket category<select required value={ticketId} onChange={e => setTicketId(e.target.value)}>
        <option value="">Select a free ticket</option>
        {tickets.map(ticket => <option key={ticket.id} value={ticket.id}>{ticket.name} — Free</option>)}
      </select></label>
      {tickets.find(ticket => String(ticket.id) === ticketId)?.description && <p className="text-sm text-slate-600">{tickets.find(ticket => String(ticket.id) === ticketId).description}</p>}
      {fields.map(field => {
        const label = `${field.label}${field.required ? ' *' : ''}`
        const values = answers[field.id] || []
        if (field.label.trim().toLowerCase() === 'phone number') return <label key={field.id}>{label}
          <input type="tel" inputMode="numeric" maxLength={10} pattern="[0-9]{10}" required={field.required}
            aria-describedby={`phone-help-${field.id}`} value={values[0] || ''}
            onInvalid={e => e.target.setCustomValidity('Phone number must contain exactly 10 digits.')}
            onChange={e => {
              e.target.setCustomValidity('')
              const value = e.target.value.replace(/[^0-9]/g, '').slice(0, 10)
              update(field.id, value ? [value] : [])
            }} />
          <span id={`phone-help-${field.id}`} className="mt-1 block text-sm font-normal text-slate-500">Phone number must contain exactly 10 digits.</span>
        </label>
        if (field.fieldType === 'CHECKBOX' || field.fieldType === 'RADIO') return <fieldset key={field.id}>
          <legend className="mb-2 text-sm font-medium">{label}</legend>
          {field.options.map(option => <label key={option} className="flex items-center gap-2">
            <input type={field.fieldType === 'RADIO' ? 'radio' : 'checkbox'} name={`answer-${field.id}`}
              required={field.required && field.fieldType === 'RADIO'} checked={values.includes(option)}
              onChange={e => update(field.id, field.fieldType === 'RADIO' ? [option] : e.target.checked ? [...values, option] : values.filter(value => value !== option))} />{option}
          </label>)}
        </fieldset>
        return <label key={field.id}>{label}{field.fieldType === 'DROPDOWN'
          ? <select required={field.required} value={values[0] || ''} onChange={e => update(field.id, e.target.value ? [e.target.value] : [])}>
              <option value="">Select an option</option>{field.options.map(option => <option key={option}>{option}</option>)}
            </select>
          : <input required={field.required} type={inputTypes[field.fieldType]} step={field.fieldType === 'NUMBER' ? 'any' : undefined}
              pattern={field.fieldType === 'PHONE' ? '[+0-9() .\\-]{7,25}' : undefined} maxLength={4000}
              value={values[0] || ''} onChange={e => update(field.id, e.target.value ? [e.target.value] : [])} />}</label>
      })}
      <button className="action w-full">{saving ? 'Registering...' : 'Register for free'}</button>
    </fieldset>
  </form>
}
