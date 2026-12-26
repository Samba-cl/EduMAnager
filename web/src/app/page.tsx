"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { api, ApiError, type Formation } from "@/lib/api";

const features = [
  { icon: "◎", title: "Inscriptions simplifiées", text: "Recevez et suivez les candidatures depuis un espace unique." },
  { icon: "▤", title: "Suivi pédagogique", text: "Cours, présences, notes et progression accessibles en quelques clics." },
  { icon: "◈", title: "Gestion centralisée", text: "Coordonnez les apprenants, formateurs, cohortes et paiements." },
];

function formatPrice(value: number): string {
  return new Intl.NumberFormat("fr-FR", { maximumFractionDigits: 0 }).format(value) + " FCFA";
}

export default function HomePage() {
  const [formations, setFormations] = useState<Formation[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");

  useEffect(() => {
    api<Formation[]>("public/formations")
      .then(setFormations)
      .catch((reason: unknown) => setError(reason instanceof ApiError ? reason.message : "Les formations ne sont pas disponibles pour le moment."))
      .finally(() => setLoading(false));
  }, []);

  return (
    <main className="shell">
      <header className="topbar">
        <div className="container topbar-inner">
          <Link className="brand" href="/"><span className="brand-mark">E</span>EduManager</Link>
          <nav className="nav-links" aria-label="Navigation principale">
            <a href="#fonctionnalites">Fonctionnalités</a>
            <a href="#formations">Formations</a>
            <Link className="button secondary small" href="/connexion">Se connecter</Link>
          </nav>
        </div>
      </header>

      <section className="hero">
        <div className="container hero-grid">
          <div>
            <div className="eyebrow"><span className="eyebrow-dot" /> Votre centre de formation, en ligne</div>
            <h1>Apprendre mieux.<br /><span>Gérer simplement.</span></h1>
            <p className="hero-copy">EduManager réunit les inscriptions, les cours et le suivi des apprenants dans un seul espace clair et accessible.</p>
            <div className="hero-actions">
              <Link className="button" href="/candidature">Déposer une candidature <span aria-hidden="true">→</span></Link>
              <Link className="button secondary" href="/connexion">Accéder à mon espace</Link>
            </div>
            <p className="hero-note">Candidatures et suivi disponibles depuis ordinateur, tablette et téléphone.</p>
          </div>
          <div className="visual-card" aria-label="Aperçu du tableau de bord EduManager">
            <div className="visual-head"><strong>Vue d’ensemble</strong><span className="status-pill">Plateforme active</span></div>
            <div className="stat-grid">
              <div className="mini-stat"><span className="mini-label">Inscriptions</span><strong className="mini-value">Suivi</strong><div className="mini-trend">Dossiers centralisés</div></div>
              <div className="mini-stat"><span className="mini-label">Pédagogie</span><strong className="mini-value">Cours</strong><div className="mini-trend">Présences et résultats</div></div>
            </div>
            <div className="activity-card">
              <div className="activity-title"><span>Un espace pour chacun</span><span>•••</span></div>
              <div className="activity-line"><span className="activity-avatar">A</span><span>Administration et inscriptions</span><small>Gestion</small></div>
              <div className="activity-line"><span className="activity-avatar">F</span><span>Formateurs et apprenants</span><small>Pédagogie</small></div>
              <div className="activity-line"><span className="activity-avatar">C</span><span>Comptabilité et paiements</span><small>Suivi</small></div>
            </div>
          </div>
        </div>
      </section>

      <section className="section" id="fonctionnalites">
        <div className="container">
          <div className="section-heading"><div className="eyebrow">Tout au même endroit</div><h2>Une gestion qui suit votre rythme</h2><p>Les équipes et les apprenants accèdent aux informations utiles selon leur rôle.</p></div>
          <div className="feature-grid">
            {features.map((feature) => <article className="feature-card" key={feature.title}><div className="feature-icon">{feature.icon}</div><h3>{feature.title}</h3><p>{feature.text}</p></article>)}
          </div>
        </div>
      </section>

      <section className="section training-section" id="formations">
        <div className="container">
          <div className="section-heading"><div className="eyebrow">Choisissez votre parcours</div><h2>Nos formations</h2><p>Découvrez les parcours disponibles et déposez votre candidature en ligne.</p></div>
          <div className="training-grid">
            {loading && <div className="empty">Chargement des formations…</div>}
            {!loading && error && <div className="empty">{error}</div>}
            {!loading && !error && formations.length === 0 && <div className="empty">Aucune formation n’est disponible actuellement.</div>}
            {!loading && formations.map((formation) => <article className="training-card" key={formation.id}>
              <span className="badge">Parcours professionnel</span>
              <h3>{formation.nom}</h3>
              <p>{formation.description || "Un parcours conçu pour développer des compétences directement applicables."}</p>
              <div className="training-meta"><span>{formation.dureeHeures ? `${formation.dureeHeures} heures` : "Programme adapté"}</span><span className="training-price">{formatPrice(formation.prix)}</span></div>
              <Link className="back-link" href={`/candidature?formation=${formation.id}`}>Candidater →</Link>
            </article>)}
          </div>
        </div>
      </section>

      <footer className="footer"><div className="container footer-inner"><span>© {new Date().getFullYear()} EduManager</span><span>La formation, organisée et accessible.</span><Link href="/connexion">Espace réservé →</Link></div></footer>
    </main>
  );
}
