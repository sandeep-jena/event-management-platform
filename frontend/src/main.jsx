import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import PublicEventPage from './PublicEventPage'
import OrganizerEvents from './OrganizerEvents'

function App() {
  return <div className="organizer-app">
    <header className="workspace-header">
      <div className="mx-auto flex max-w-7xl items-center gap-3 px-4 py-5 sm:px-8">
        <span className="brand-mark" aria-hidden="true">E</span>
        <span className="font-semibold tracking-tight">Event Management <span className="ml-2 hidden text-sm font-normal text-slate-500 sm:inline">Organizer workspace</span></span>
      </div>
    </header>
    <OrganizerEvents />
  </div>
}

const publicPath = window.location.pathname.match(/^\/event\/([^/]+)\/?$/)
createRoot(document.getElementById('root')).render(
  <StrictMode>{publicPath ? <PublicEventPage slug={publicPath[1]} /> : <App />}</StrictMode>
)
