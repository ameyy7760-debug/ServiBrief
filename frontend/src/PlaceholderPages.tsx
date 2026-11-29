import { Link } from 'react-router-dom'
import { ArrowLeft, ShieldAlert } from 'lucide-react'
import { Button, Card } from './ui'

export function NotFoundPage() {
  return <div className="grid min-h-[65vh] place-items-center px-5"><Card className="w-full max-w-md p-8 text-center"><span className="mx-auto grid h-14 w-14 place-items-center rounded-2xl bg-brand-50 text-brand-700"><ShieldAlert className="h-6 w-6" /></span><p className="mt-5 text-xs font-bold uppercase tracking-widest text-muted">404</p><h1 className="mt-2 text-2xl font-bold">This page isn’t in the workspace</h1><p className="mt-2 text-sm text-muted">Check the link or return to your ServiBrief dashboard.</p><Link to="/dashboard"><Button className="mt-6"><ArrowLeft className="h-4 w-4" />Back to dashboard</Button></Link></Card></div>
}
