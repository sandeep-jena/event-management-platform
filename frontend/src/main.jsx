import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import LandingPageEditor from './LandingPageEditor'
import RegistrationFormEditor from './RegistrationFormEditor'
import { useState } from 'react'

function App() {
  const [editor, setEditor] = useState('landing')
  return <>
    <nav aria-label="Event editors" className="mx-auto flex max-w-7xl gap-3 px-4 pt-6 sm:px-8">
      <button aria-pressed={editor === 'landing'} onClick={() => setEditor('landing')}>Landing page</button>
      <button aria-pressed={editor === 'registration'} onClick={() => setEditor('registration')}>Registration form</button>
    </nav>
    <div hidden={editor !== 'landing'}><LandingPageEditor /></div>
    <div hidden={editor !== 'registration'}><RegistrationFormEditor /></div>
  </>
}

createRoot(document.getElementById('root')).render(<StrictMode><App /></StrictMode>)
