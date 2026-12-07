import { useEffect, useRef, useState } from "react";
import { Link, NavLink, Route, Routes, useLocation, useNavigate } from "react-router";
import { Button } from "./components/ui/button";
import { hasSession, logout } from "./services/auth";
import type { NavLinkRenderProps } from "react-router";
import { ProtectedRegister } from "./components/ProtectedRegister";
import { HomePage } from "./pages/HomePage";
import { LoginPage } from "./pages/LoginPage";
import { VisitsPage } from "./pages/VisitsPage";

/**
 * Show the navigation and the page for the current location.
 *
 * @returns The layout for the museum booking application.
 */
export function App() {
  const { pathname } = useLocation();
  const navigate = useNavigate();
  const [authenticated, setAuthenticated] = useState(false);
  const [leaving, setLeaving] = useState(false);
  const [logoutError, setLogoutError] = useState("");
  const pending = useRef(false);

  useEffect(() => {
    const request = new AbortController();
    void hasSession(request.signal).then((valid) => {
      if (!request.signal.aborted) setAuthenticated(valid);
    }).catch(() => { /* Preserve the current navigation on a network failure. */ });
    return () => request.abort();
  }, [pathname]);

  async function leave() {
    if (pending.current) return;
    pending.current = true;
    setLeaving(true);
    setLogoutError("");
    try {
      await logout();
      setAuthenticated(false);
      void navigate("/backoffice", { replace: true });
    } catch (error) {
      setLogoutError(error instanceof Error ? error.message : "Logout non confermato.");
    } finally {
      pending.current = false;
      setLeaving(false);
    }
  }
  return (
    <div className="flex min-h-screen flex-col">
      <a href="#contenuto" className="sr-only focus:not-sr-only focus:absolute focus:left-4 focus:top-2 focus:z-10 focus:bg-background focus:p-3">
        Vai al contenuto
      </a>
      <header className="border-b bg-background">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-x-8 gap-y-2 px-5 py-3 sm:px-8">
          <Link to="/" className="museum-wordmark" aria-label="Museo del Borgo, homepage">
            <span className="text-sm font-semibold leading-snug">
              Museo del Borgo
            </span>
          </Link>
          <nav aria-label="Navigazione principale" className="flex flex-wrap items-center gap-1">
            <NavLink to="/visite" end className={navigationClass}>Visite</NavLink>
            <NavLink to={authenticated ? "/prenotazioni" : "/backoffice"} className={navigationClass}>Backoffice</NavLink>
            {authenticated && <Button variant="ghost" onClick={leave} disabled={leaving} className="min-h-11">
              {leaving ? "Uscita…" : "Logout"}
            </Button>}
          </nav>
        </div>
      </header>
      <main id="contenuto" tabIndex={-1} className="mx-auto w-full max-w-6xl grow px-5 pb-12 pt-8 sm:px-8 sm:pt-12">
        {logoutError && <p role="alert" className="mb-6 text-destructive">{logoutError}</p>}
        <Routes>
          <Route path="/" element={<HomePage />} />
          <Route path="/visite" element={<VisitsPage />} />
          <Route path="/backoffice" element={<LoginPage />} />
          <Route path="/prenotazioni" element={<ProtectedRegister />} />
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </main>
      <MuseumFooter />
    </div>
  );
}

/**
 * Show local information for the museum demonstration.
 *
 * @returns The footer with static demonstration labels.
 */
function MuseumFooter() {
  return (
    <footer className="border-t bg-background">
      <div className="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-x-8 gap-y-3 px-5 py-6 text-sm sm:px-8">
          <div className="grid gap-1">
            <p className="font-medium">Museo del Borgo</p>
            <p className="text-muted-foreground">Progetto didattico con visite e dati fittizi.</p>
          </div>
          <Link to="/visite" className="museum-secondary">Organizza la tua visita</Link>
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
