import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import LandingPageEditor from './LandingPageEditor'
import RegistrationFormEditor from './RegistrationFormEditor'
import TicketCategoryEditor from './TicketCategoryEditor'
import PublicEventPage from './PublicEventPage'
import OrganizerEvents from './OrganizerEvents'
import { useState } from 'react'

function App() {
  const [editor, setEditor] = useState('events')
  return <>
    <nav aria-label="Event editors" className="mx-auto flex max-w-7xl flex-wrap gap-3 px-4 pt-6 sm:px-8">
      <button aria-pressed={editor === 'events'} onClick={() => setEditor('events')}>My events / Participants</button>
      <button aria-pressed={editor === 'landing'} onClick={() => setEditor('landing')}>Landing page</button>
      <button aria-pressed={editor === 'registration'} onClick={() => setEditor('registration')}>Registration form</button>
      <button aria-pressed={editor === 'tickets'} onClick={() => setEditor('tickets')}>Ticket categories</button>
    </nav>
    <div hidden={editor !== 'landing'}><LandingPageEditor /></div>
    <div hidden={editor !== 'registration'}><RegistrationFormEditor /></div>
    <div hidden={editor !== 'tickets'}><TicketCategoryEditor /></div>
    <div hidden={editor !== 'events'}><OrganizerEvents /></div>
  </>
}

const publicPath = window.location.pathname.match(/^\/event\/([^/]+)\/?$/)
createRoot(document.getElementById('root')).render(
  <StrictMode>{publicPath ? <PublicEventPage slug={publicPath[1]} /> : <App />}</StrictMode>
)
