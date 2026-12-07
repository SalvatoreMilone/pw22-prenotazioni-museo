import { Link } from "react-router";
import { buttonVariants } from "@/components/ui/button";

export function HomePage() {
  return (
    <div className="museum-home">
      <section className="museum-hero" aria-labelledby="home-title">
        <div className="hero-copy">
          <h1 id="home-title">L’arte di<br />prendersi tempo.</h1>
          <p>Collezioni, spazi e storie da scoprire, una visita alla volta.</p>
          <div className="hero-actions">
            <Link to="/visite" className={buttonVariants({ className: "museum-cta" })}>Prenota una visita</Link>
            <Link to="/backoffice" className="museum-secondary">Backoffice</Link>
          </div>
        </div>
        <div className="museum-composition" aria-hidden="true"><span>Museo del Borgo</span></div>
      </section>
      <section className="museum-collection" aria-labelledby="collection-title">
        <div className="collection-intro"><h2 id="collection-title">Ogni spazio,<br />una scoperta.</h2>
          <p>Esplora i percorsi del Museo del Borgo.</p></div>
        <div className="collection-index">
          <Link to="/visite"><h3>La collezione permanente</h3><span>Opere e oggetti, storie da ritrovare.</span></Link>
          <Link to="/visite"><h3>La sala storica</h3><span>Gli ambienti e le storie che custodiscono.</span></Link>
          <Link to="/visite"><h3>Il chiostro e il giardino</h3><span>Architettura e natura, nello stesso percorso.</span></Link>
        </div>
      </section>
      <section className="museum-invitation" aria-labelledby="invitation-title">
        <h2 id="invitation-title">La prossima visita<br />comincia da qui.</h2>
        <div><p>Scegli un percorso e consulta le date disponibili.</p>
          <Link to="/visite" className={buttonVariants({ className: "museum-cta" })}>Prenota una visita</Link></div>
      </section>
    </div>
  );
}
