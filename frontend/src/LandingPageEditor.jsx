import { useState } from 'react'

const types = { ABOUT: 'About', SCHEDULE: 'Schedule', SPEAKERS: 'Speakers', SPONSORS: 'Sponsors', VENUE: 'Venue', FAQS: 'FAQs', CONTACT: 'Contact' }
const fonts = { SANS_SERIF: 'sans-serif', SERIF: 'serif', MONOSPACE: 'monospace' }
const blank = () => ({ heading: '', introduction: '', highlights: '', primaryColor: '#2563eb', fontChoice: 'SANS_SERIF', sections: [] })

export default function LandingPageEditor() {
  const [eventId, setEventId] = useState(new URLSearchParams(location.search).get('eventId') || '')
  const [token, setToken] = useState('')
  const [page, setPage] = useState(blank)
  const [activeEvent, setActiveEvent] = useState(null)
  const [busy, setBusy] = useState('')
  const [error, setError] = useState('')
  const [message, setMessage] = useState('')
  const [type, setType] = useState('ABOUT')

  async function request(path, options = {}) {
    const response = await fetch(`/api/events/${path}`, {
      ...options, headers: { Authorization: `Bearer ${token.trim()}`, 'Content-Type': 'application/json' },
    })
    if (response.status === 401) throw new Error('Your token is missing, invalid or expired. Enter a current login token.')
    return response
  }

  async function load(event) {
    event.preventDefault()
    setBusy('loading'); setError(''); setMessage(''); setActiveEvent(null)
    try {
      const owned = await request(eventId)
      if (!owned.ok) throw new Error(owned.status === 404 ? 'Event not found or unavailable to your organization.' : 'Could not verify event access.')
      const response = await request(`${eventId}/landing-page`)
      if (response.status === 404) {
        setPage(blank()); setMessage('No saved landing page yet. Start editing below.')
      } else {
        if (!response.ok) throw new Error('Could not load landing-page settings.')
        const data = await response.json()
        setPage({ ...data, sections: [...data.sections].sort((a, b) => a.displayOrder - b.displayOrder) })
      }
      setActiveEvent(eventId)
    } catch (failure) { setError(failure.message) }
    finally { setBusy('') }
  }

  async function save(event) {
    event.preventDefault()
    setBusy('saving'); setError(''); setMessage('')
    try {
      const payload = { ...page, sections: page.sections.map((section, displayOrder) => ({ ...section, displayOrder })) }
      const response = await request(`${activeEvent}/landing-page`, { method: 'PUT', body: JSON.stringify(payload) })
      if (!response.ok) throw new Error(response.status === 404 ? 'Event is no longer available.' : 'Save failed. Check your fields and try again.')
      setPage(await response.json()); setMessage('Landing page saved.')
    } catch (failure) { setError(failure.message) }
    finally { setBusy('') }
  }

  const change = (field, value) => setPage(current => ({ ...current, [field]: value }))
  function sectionChange(index, field, value) {
    change('sections', page.sections.map((section, i) => i === index ? { ...section, [field]: value } : section))
  }
  function move(index, offset) {
    const sections = [...page.sections]
    ;[sections[index], sections[index + offset]] = [sections[index + offset], sections[index]]
    change('sections', sections)
  }

  return <main className="mx-auto max-w-7xl p-4 text-slate-900 sm:p-8">
    <h1 className="text-3xl font-bold">Event page editor</h1>
    <form onSubmit={load} className="my-6 grid gap-4 rounded-xl border border-slate-200 bg-white p-5 sm:grid-cols-2">
      <label>Event ID<input required pattern="[1-9][0-9]*" value={eventId} onChange={e => { setEventId(e.target.value); setActiveEvent(null) }} /></label>
      <label>Organization JWT token<input required type="password" autoComplete="off" value={token} onChange={e => { setToken(e.target.value); setActiveEvent(null) }} /></label>
      <button disabled={!!busy} className="action sm:col-span-2">{busy === 'loading' ? 'Loading…' : 'Open event page'}</button>
      <p className="text-sm text-slate-500 sm:col-span-2">Use the token returned by organization login. It stays in memory for this session.</p>
    </form>
    {error && <p role="alert" className="mb-4 rounded bg-red-50 p-3 text-red-800">{error}</p>}
    {message && <p role="status" className="mb-4 rounded bg-blue-50 p-3 text-blue-800">{message}</p>}
    {activeEvent && <div className="grid items-start gap-6 lg:grid-cols-2">
      <form onSubmit={save} className="space-y-5 rounded-xl border border-slate-200 bg-white p-5">
        <fieldset disabled={!!busy} className="space-y-4">
          <legend className="mb-4 text-xl font-semibold">Page settings</legend>
          <label>Heading<input required maxLength={255} value={page.heading} onChange={e => change('heading', e.target.value)} /></label>
          <label>Introduction<textarea maxLength={2000} value={page.introduction || ''} onChange={e => change('introduction', e.target.value)} /></label>
          <label>Highlights<textarea maxLength={4000} value={page.highlights || ''} onChange={e => change('highlights', e.target.value)} /></label>
          <div className="grid grid-cols-2 gap-4">
            <label>Primary color<input type="color" value={page.primaryColor} onChange={e => change('primaryColor', e.target.value)} /></label>
            <label>Font<select value={page.fontChoice} onChange={e => change('fontChoice', e.target.value)}>{Object.entries(fonts).map(([key, label]) => <option key={key} value={key}>{label}</option>)}</select></label>
          </div>
          <h2 className="text-xl font-semibold">Sections</h2>
          {page.sections.length === 0 && <p className="text-slate-500">Add a section to start building your page.</p>}
          {page.sections.map((section, index) => <div key={index} className="space-y-3 rounded-lg border border-slate-200 p-4">
            <h3 className="font-semibold">{types[section.type]}</h3>
            <label>Section heading<input required maxLength={255} value={section.heading} onChange={e => sectionChange(index, 'heading', e.target.value)} /></label>
            <label>Content<textarea maxLength={10000} value={section.content || ''} onChange={e => sectionChange(index, 'content', e.target.value)} /></label>
            <label className="flex items-center gap-2"><input type="checkbox" checked={section.visible} onChange={e => sectionChange(index, 'visible', e.target.checked)} />Visible in preview</label>
            <div className="flex flex-wrap gap-2">
              <button type="button" disabled={index === 0} onClick={() => move(index, -1)}>Move up</button>
              <button type="button" disabled={index === page.sections.length - 1} onClick={() => move(index, 1)}>Move down</button>
              <button type="button" onClick={() => change('sections', page.sections.filter((_, i) => i !== index))}>Remove</button>
            </div>
          </div>)}
          <div className="flex gap-2"><select aria-label="New section type" value={type} onChange={e => setType(e.target.value)}>{Object.entries(types).map(([key, label]) => <option key={key} value={key}>{label}</option>)}</select>
            <button type="button" disabled={page.sections.length >= 50} onClick={() => change('sections', [...page.sections, { type, heading: types[type], content: '', visible: true, displayOrder: page.sections.length }])}>Add section</button></div>
          <button className="action w-full">{busy === 'saving' ? 'Saving…' : 'Save page'}</button>
        </fieldset>
      </form>
      <aside className="min-w-0 lg:sticky lg:top-6">
        <h2 className="mb-3 text-xl font-semibold">Preview</h2>
        <article className="overflow-hidden rounded-xl border border-slate-200 bg-white" style={{ fontFamily: fonts[page.fontChoice] }}>
          <header className="border-t-8 p-6" style={{ borderColor: page.primaryColor }}>
            <h2 className="break-words text-3xl font-bold" style={{ color: page.primaryColor }}>{page.heading || 'Your event heading'}</h2>
            <p className="mt-4 whitespace-pre-wrap break-words">{page.introduction}</p>
            {page.highlights && <p className="mt-4 whitespace-pre-wrap break-words rounded bg-slate-50 p-4">{page.highlights}</p>}
          </header>
          {page.sections.filter(section => section.visible).map((section, index) => <section key={index} className="border-t border-slate-100 p-6">
            <h3 className="break-words text-xl font-semibold" style={{ color: page.primaryColor }}>{section.heading}</h3>
            <p className="mt-3 whitespace-pre-wrap break-words">{section.content}</p>
          </section>)}
        </article>
      </aside>
    </div>}
  </main>
}
