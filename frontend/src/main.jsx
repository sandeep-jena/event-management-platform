import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './index.css'

function App() {
  return <main className="min-h-screen bg-slate-50 p-8 text-slate-900"><h1 className="text-3xl font-bold">Event Management Platform</h1><p className="mt-2 text-slate-600">Foundation setup complete.</p></main>
}

createRoot(document.getElementById('root')).render(<StrictMode><App /></StrictMode>)
