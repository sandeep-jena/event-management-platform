import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'
import LandingPageEditor from './LandingPageEditor'

function App() {
  return <LandingPageEditor />
}

createRoot(document.getElementById('root')).render(<StrictMode><App /></StrictMode>)
