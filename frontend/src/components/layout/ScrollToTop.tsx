import { ChevronUp } from 'lucide-react'
import { useEffect, useState } from 'react'

/** Floating "back to top" button, shown once the page has scrolled past the first screen. */
export function ScrollToTop() {
  const [visible, setVisible] = useState(false)

  useEffect(() => {
    const onScroll = () => setVisible(window.scrollY > 400)
    window.addEventListener('scroll', onScroll, { passive: true })
    return () => window.removeEventListener('scroll', onScroll)
  }, [])

  if (!visible) return null
  return (
    <button type="button" aria-label="Voltar ao topo" title="Voltar ao topo"
      onClick={() => window.scrollTo({ top: 0, behavior: 'smooth' })}
      className="fixed right-5 bottom-5 z-30 grid size-12 place-items-center rounded-full border bg-card text-title shadow-lg transition-transform hover:-translate-y-0.5 focus-visible:ring-2 focus-visible:ring-ring focus-visible:outline-none">
      <ChevronUp aria-hidden="true" className="size-6" />
    </button>
  )
}
