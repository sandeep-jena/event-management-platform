import { useEffect, useState } from 'react'

const fonts = { SANS_SERIF: 'sans-serif', SERIF: 'serif', MONOSPACE: 'monospace' }

export default function PublicEventPage({ slug }) {
  const [data, setData] = useState(null)
  const [status, setStatus] = useState('loading')

  useEffect(() => {
    const controller = new AbortController()
    setStatus('loading')
    fetch(`/api/public/events/${slug}`, { signal: controller.signal, credentials: 'omit' })
      .then(async response => {
        if (response.status === 404) { setStatus('missing'); return }
        if (!response.ok) throw new Error('Could not load event')
        setData(await response.json())
        setStatus('ready')
      })
      .catch(error => { if (error.name !== 'AbortError') setStatus('error') })
    return () => controller.abort()
  }, [slug])

  if (status !== 'ready') return <main className="mx-auto max-w-3xl p-8">
    <h1 className="text-3xl font-bold">{status === 'loading' ? 'Loading event...' : status === 'missing' ? 'Event not available' : 'Unable to load event'}</h1>
    <p role={status === 'loading' ? 'status' : 'alert'} className="mt-4 text-slate-600">
      {status === 'loading' ? 'Please wait while we load the event details.' : status === 'missing'
        ? 'This event may be unpublished, or the link may be incorrect.' : 'Please try refreshing the page in a moment.'}
    </p>
  </main>

  const { event, landingPage: page } = data
  const color = /^#[0-9a-fA-F]{6}$/.test(page?.primaryColor || '') ? page.primaryColor : '#2563eb'
  const sections = [...(page?.sections || [])].filter(section => section.visible)
    .sort((a, b) => a.displayOrder - b.displayOrder)
  const date = event.eventDate ? new Date(`${event.eventDate}T00:00:00`) : null
  const formattedDate = date && !Number.isNaN(date.getTime()) ? date.toLocaleDateString(undefined,
    { year: 'numeric', month: 'long', day: 'numeric' }) : event.eventDate

  return <main className="mx-auto max-w-5xl p-4 text-slate-900 sm:p-8" style={{ fontFamily: fonts[page?.fontChoice] || 'sans-serif' }}>
    <article className="overflow-hidden rounded-xl border border-slate-200 bg-white">
      <header className="border-t-8 p-6 sm:p-10" style={{ borderColor: color }}>
        {event.name !== page?.heading && <p className="mb-3 break-words text-lg text-slate-600">{event.name}</p>}
        <h1 className="break-words text-3xl font-bold sm:text-4xl" style={{ color }}>{page?.heading || event.name}</h1>
        {page?.introduction && <p className="mt-5 whitespace-pre-wrap break-words text-lg">{page.introduction}</p>}
        {event.description && <p className="mt-5 whitespace-pre-wrap break-words text-slate-700">{event.description}</p>}
        {page?.highlights && <p className="mt-6 whitespace-pre-wrap break-words rounded-lg bg-slate-50 p-5">{page.highlights}</p>}
      </header>
      <section aria-label="Event details" className="border-t border-slate-100 p-6 sm:p-10">
        <dl className="grid gap-6 sm:grid-cols-2">
          {formattedDate && <div><dt className="font-semibold">Date</dt><dd className="mt-1"><time dateTime={event.eventDate}>{formattedDate}</time></dd></div>}
          {(event.startTime || event.endTime) && <div><dt className="font-semibold">Time</dt><dd className="mt-1">{event.startTime?.slice(0, 5)}{event.startTime && event.endTime ? ' – ' : ''}{event.endTime?.slice(0, 5)}</dd></div>}
          {event.mode && <div><dt className="font-semibold">Format</dt><dd className="mt-1">{event.mode === 'ONLINE' ? 'Online' : 'In person'}</dd></div>}
          {(event.venue || event.location) && <div><dt className="font-semibold">Venue / location</dt><dd className="mt-1 whitespace-pre-wrap break-words">{[event.venue, event.location].filter(Boolean).join('\n')}</dd></div>}
          {event.organizerName && <div><dt className="font-semibold">Organizer</dt><dd className="mt-1 break-words">{event.organizerName}</dd></div>}
          {(event.organizerEmail || event.organizerPhone) && <div><dt className="font-semibold">Contact</dt><dd className="mt-1 space-y-1 break-words">
            {event.organizerEmail && <p>{event.organizerEmail}</p>}
            {event.organizerPhone && <p>{event.organizerPhone}</p>}
          </dd></div>}
        </dl>
      </section>
      {sections.map((section, index) => <section key={index} className="border-t border-slate-100 p-6 sm:p-10">
        <h2 className="break-words text-2xl font-semibold" style={{ color }}>{section.heading || section.type}</h2>
        {section.content && <p className="mt-4 whitespace-pre-wrap break-words">{section.content}</p>}
      </section>)}
      <section className="border-t border-slate-100 bg-slate-50 p-6 sm:p-10" aria-labelledby="registration-heading">
        <h2 id="registration-heading" className="text-2xl font-semibold">Registration</h2>
        <p id="registration-status" className="my-4 text-slate-600">Registration is coming soon and is not yet available.</p>
        <button disabled aria-describedby="registration-status">Register — coming soon</button>
      </section>
    </article>
  </main>
}
