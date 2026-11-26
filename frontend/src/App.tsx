import { Link, NavLink, Route, Routes } from "react-router";
import type { NavLinkRenderProps } from "react-router";
import { BookingsPage } from "./pages/BookingsPage";
import { VisitsPage } from "./pages/VisitsPage";

/**
 * Show the navigation and the page for the current location.
 *
 * @returns The layout for the museum booking application.
 */
export function App() {
  return (
    <div className="flex min-h-screen flex-col">
      <a href="#contenuto" className="sr-only focus:not-sr-only focus:absolute focus:left-4 focus:top-2 focus:z-10 focus:bg-background focus:p-3">
        Vai al contenuto
      </a>
      <header className="border-b bg-background">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-x-8 gap-y-2 px-5 py-3 sm:px-8">
          <Link to="/" className="flex min-w-0 items-center gap-3" aria-label="Museo del Borgo, demo didattica, torna alle visite">
            <span className="text-sm font-semibold leading-snug">
              Museo del Borgo
              <span className="block text-xs font-normal text-muted-foreground">Demo didattica</span>
            </span>
          </Link>
          <nav aria-label="Navigazione principale" className="flex flex-wrap items-center gap-1">
            <NavLink to="/" end className={navigationClass}>Visite</NavLink>
            <NavLink to="/prenotazioni" end className={navigationClass}>Prenotazioni</NavLink>
          </nav>
        </div>
      </header>
      <main id="contenuto" tabIndex={-1} className="mx-auto w-full max-w-6xl grow px-5 pb-12 pt-8 sm:px-8 sm:pt-12">
        <Routes>
          <Route path="/" element={<VisitsPage />} />
          <Route path="/prenotazioni" element={<BookingsPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </main>
      <DemoFooter />
    </div>
  );
}

/**
 * Show local information for the museum demonstration.
 *
 * @returns The footer with static demonstration labels.
 */
function DemoFooter() {
  return (
    <footer className="border-t bg-background">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-x-8 gap-y-3 px-5 py-6 text-sm sm:px-8">
          <div className="grid gap-1">
            <p className="font-medium">Museo del Borgo <span className="font-normal text-muted-foreground">· Demo didattica</span></p>
          </div>
          <ul className="flex flex-wrap gap-x-5 gap-y-2 text-muted-foreground">
            <li>Privacy</li>
            <li>Note legali</li>
            <li>Accessibilità</li>
          </ul>
      </div>
    </footer>
  );
}

/**
 * Select the style of a navigation link.
 *
 * @param state - The status of the link for the current location.
 * @returns The CSS classes for the link.
 */
function navigationClass(state: NavLinkRenderProps): string {
  const baseClass = "inline-flex min-h-11 items-center rounded-md px-3 text-sm font-medium";
  if (state.isActive) return `${baseClass} bg-accent text-accent-foreground`;
  return `${baseClass} text-muted-foreground hover:bg-accent hover:text-accent-foreground`;
}

/**
 * Show an explanation and a return link for an unknown location.
 *
 * @returns The fallback page.
 */
function NotFoundPage() {
  return (
    <section className="grid gap-3">
      <h1 className="text-3xl font-semibold tracking-tight">Pagina non trovata</h1>
      <p className="text-muted-foreground">L'indirizzo richiesto non corrisponde a una pagina del museo.</p>
      <Link className="w-fit text-primary underline underline-offset-4" to="/">Torna alle visite</Link>
    </section>
  );
}
