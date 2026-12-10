import { useEffect, useState } from 'react'

export default function ParticipantsDashboard({ eventId, eventName, token, onUnauthorized }) {
  const [data, setData] = useState(null)
  const [search, setSearch] = useState('')
  const [ticket, setTicket] = useState('')
  const [busy, setBusy] = useState('')
  const [error, setError] = useState('')

  useEffect(() => {
    if (!token || !eventId) return
    const controller = new AbortController()
    setBusy('loading')
    fetch(`/api/events/${eventId}/participants`, {
      headers: { Authorization: `Bearer ${token}` }, signal: controller.signal,
    }).then(async response => {
      if (response.status === 401) { onUnauthorized(); return }
      if (!response.ok) throw new Error('Event not found or unavailable to your organization.')
      setData(await response.json())
    }).catch(failure => { if (failure.name !== 'AbortError') setError(failure.message) })
      .finally(() => { if (!controller.signal.aborted) setBusy('') })
    return () => controller.abort()
  }, [eventId, token, onUnauthorized])

  async function request(csv = false) {
    const query = new URLSearchParams({ search })
    if (ticket) query.set('ticketCategoryId', ticket)
    const response = await fetch(`/api/events/${eventId}/participants${csv ? '/csv' : ''}?${query}`, {
      headers: { Authorization: `Bearer ${token.trim()}` },
    })
    if (response.status === 401) onUnauthorized()
    if (!response.ok) throw new Error(response.status === 401 ? 'Please log in again.'
      : response.status === 404 ? 'Event not found or unavailable to your organization.' : 'Could not load participants. Please retry.')
    return response
  }

  async function load(e) {
    e.preventDefault(); setBusy('loading'); setError('')
    try { setData(await (await request()).json()) }
    catch (failure) { setError(failure.message); setData(null) }
    finally { setBusy('') }
  }

  async function download() {
    setBusy('export'); setError('')
    try {
      const response = await request(true)
      const url = URL.createObjectURL(await response.blob())
      const link = document.createElement('a')
      link.href = url; link.download = `participants-${eventId}.csv`; link.click()
      setTimeout(() => URL.revokeObjectURL(url), 1000)
    } catch (failure) { setError(failure.message) }
    finally { setBusy('') }
  }

  return <main className="mx-auto max-w-7xl p-4 sm:p-8">
    <h1 className="text-3xl font-bold">Participants — {eventName}</h1>
    <form onSubmit={load} className="my-6 rounded-xl border border-slate-200 bg-white p-5">
      <fieldset disabled={!!busy} className="grid gap-4 sm:grid-cols-2">
        <label>Search email<input type="search" value={search} onChange={e => setSearch(e.target.value)} /></label>
        <label>Ticket category<select value={ticket} onChange={e => setTicket(e.target.value)}><option value="">All categories</option>
          {data?.ticketCounts.map(item => <option key={item.ticketCategoryId} value={item.ticketCategoryId}>{item.name}</option>)}
        </select></label>
        <button className="action">{busy === 'loading' ? 'Loading...' : 'Load / apply filters'}</button>
        <button type="button" disabled={!data} onClick={download}>{busy === 'export' ? 'Downloading...' : 'Download CSV'}</button>
      </fieldset>
    </form>
    {error && <p role="alert" className="mb-4 rounded bg-red-50 p-3 text-red-800">{error}</p>}
    {busy && <p role="status">{busy === 'export' ? 'Preparing CSV...' : 'Loading participants...'}</p>}
    {data && <>
      <section className="mb-6 rounded-xl border border-slate-200 bg-white p-5">
        <h2 className="text-xl font-semibold">Total registrations: {data.totalRegistrations}</h2>
        <ul className="mt-3 flex flex-wrap gap-5">{data.ticketCounts.map(item => <li key={item.ticketCategoryId}>{item.name}: {item.count}</li>)}</ul>
        <p className="mt-3 text-sm text-slate-500">Counts cover the whole event. Table and CSV use the selected filters.</p>
      </section>
      {!data.participants.length ? <p>No participants match these filters, or this event has no registrations yet.</p>
        : <div className="overflow-x-auto rounded-xl border border-slate-200 bg-white"><table className="w-full text-left text-sm">
          <caption className="p-4 text-left font-semibold">{data.participants.length} matching registrations</caption>
          <thead><tr>{['Email', 'Ticket', 'Registration ID', 'Registered at', 'Answers'].map(label => <th key={label} className="border-b p-4">{label}</th>)}</tr></thead>
          <tbody>{data.participants.map(item => <tr key={item.registrationId}>
            <td className="border-b p-4">{item.email}</td><td className="border-b p-4">{item.ticketCategoryName}</td>
            <td className="break-all border-b p-4">{item.registrationId}</td><td className="whitespace-nowrap border-b p-4">{new Date(item.createdAt).toLocaleString()}</td>
            <td className="border-b p-4"><details><summary>View answers</summary>{Object.entries(item.answers || {}).map(([id, answers]) => <p key={id} className="mt-2 break-words">{id}: {answers.join(', ')}</p>)}</details></td>
          </tr>)}</tbody>
        </table></div>}
    </>}
  </main>
}
