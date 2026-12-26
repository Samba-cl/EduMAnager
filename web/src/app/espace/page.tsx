"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { api, ApiError, type WebUser } from "@/lib/api";

type DashboardData = { metrics?: Record<string, number>; [key: string]: unknown };
type Module = { slug: string; title: string; icon: string; description: string; section: string };

const modulesByRole: Record<string, Module[]> = {
  ADMINISTRATEUR: [
    { slug: "candidatures", title: "Inscriptions", icon: "▣", description: "Candidatures et dossiers à traiter.", section: "Gestion" },
    { slug: "formations", title: "Formations", icon: "▤", description: "Programmes, tarifs et capacités.", section: "Gestion" },
    { slug: "cohortes", title: "Cohortes et cours", icon: "◫", description: "Groupes, matières et sessions.", section: "Pédagogie" },
    { slug: "apprenants", title: "Apprenants", icon: "◎", description: "Dossiers et parcours des apprenants.", section: "Pédagogie" },
    { slug: "formateurs", title: "Formateurs", icon: "◇", description: "Équipe et affectations pédagogiques.", section: "Pédagogie" },
    { slug: "notes", title: "Notes et présences", icon: "✓", description: "Résultats et suivi des cours.", section: "Pédagogie" },
    { slug: "paiements", title: "Paiements", icon: "◈", description: "Inscriptions et règlements.", section: "Finance" },
    { slug: "certificats", title: "Certificats", icon: "▧", description: "Suivi des certificats délivrés.", section: "Finance" },
    { slug: "audit", title: "Journal d’audit", icon: "▤", description: "Consulter les actions enregistrées.", section: "Administration" },
  ],
  GESTIONNAIRE_INSCRIPTIONS: [
    { slug: "candidatures", title: "Candidatures", icon: "▣", description: "Examiner les dossiers et statuts.", section: "Inscriptions" },
    { slug: "formations", title: "Formations", icon: "▤", description: "Programmes, tarifs et capacités.", section: "Inscriptions" },
    { slug: "cohortes", title: "Cohortes", icon: "◫", description: "Affecter les nouveaux apprenants.", section: "Inscriptions" },
    { slug: "apprenants", title: "Apprenants", icon: "◎", description: "Consulter les dossiers inscrits.", section: "Inscriptions" },
  ],
  DIRECTEUR_PEDAGOGIQUE: [
    { slug: "candidatures", title: "Candidatures", icon: "▣", description: "Examiner les dossiers et statuts.", section: "Inscriptions" },
    { slug: "formations", title: "Formations", icon: "▤", description: "Programmes, tarifs et capacités.", section: "Pédagogie" },
    { slug: "cohortes", title: "Cohortes et cours", icon: "◫", description: "Groupes, matières et sessions.", section: "Pédagogie" },
    { slug: "notes", title: "Notes et présences", icon: "✓", description: "Résultats et suivi des cours.", section: "Pédagogie" },
  ],
  COMPTABLE: [
    { slug: "paiements", title: "Paiements", icon: "◈", description: "Règlements, reçus et soldes.", section: "Comptabilité" },
    { slug: "rapports", title: "Rapports", icon: "▧", description: "Consulter les encaissements.", section: "Comptabilité" },
  ],
  FORMATEUR: [
    { slug: "mes-cohortes", title: "Mes cohortes", icon: "◫", description: "Groupes et apprenants associés.", section: "Mes cours" },
    { slug: "sessions", title: "Sessions", icon: "◷", description: "Planning et supports de cours.", section: "Mes cours" },
    { slug: "presences", title: "Présences", icon: "✓", description: "Appel et suivi des absences.", section: "Mes cours" },
    { slug: "notes", title: "Notes", icon: "▤", description: "Saisie des résultats.", section: "Mes cours" },
    { slug: "justificatifs", title: "Justificatifs", icon: "▣", description: "Examiner les absences signalées.", section: "Mes cours" },
  ],
  APPRENANT: [
    { slug: "cours", title: "Mes cours", icon: "◫", description: "Supports et séances à venir.", section: "Mon parcours" },
    { slug: "notes", title: "Mes notes", icon: "▤", description: "Résultats et moyenne.", section: "Mon parcours" },
    { slug: "emploi-du-temps", title: "Mon emploi du temps", icon: "◷", description: "Consulter les prochaines séances.", section: "Mon parcours" },
    { slug: "absences", title: "Mes absences", icon: "✓", description: "Absences et justificatifs.", section: "Mon parcours" },
    { slug: "paiements", title: "Mes paiements", icon: "◈", description: "Montants et règlements reçus.", section: "Mon parcours" },
  ],
};

const friendlyRole: Record<string, string> = {
  ADMINISTRATEUR: "Administrateur",
  GESTIONNAIRE_INSCRIPTIONS: "Gestionnaire des inscriptions",
  DIRECTEUR_PEDAGOGIQUE: "Direction pédagogique",
  COMPTABLE: "Comptable",
  FORMATEUR: "Formateur",
  APPRENANT: "Apprenant",
};

function displayMetric(value: number): string {
  return new Intl.NumberFormat("fr-FR", { maximumFractionDigits: 1 }).format(value);
}

export default function DashboardPage() {
  const router = useRouter();
  const [user, setUser] = useState<WebUser | null>(null);
  const [data, setData] = useState<DashboardData | null>(null);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(true);

  useEffect(() => {
    Promise.all([api<WebUser>("auth/me"), api<DashboardData>("dashboard")])
      .then(([currentUser, dashboard]) => { setUser(currentUser); setData(dashboard); })
      .catch((reason: unknown) => {
        if (reason instanceof ApiError && reason.status === 401) router.replace("/connexion");
        else setError(reason instanceof Error ? reason.message : "Le tableau de bord n’est pas disponible.");
      })
      .finally(() => setBusy(false));
  }, [router]);

  async function logout() {
    try { await api("auth/logout", { method: "POST" }); } finally { router.replace("/connexion"); }
  }

  if (busy) return <div className="loading"><span className="spinner" aria-label="Chargement" /></div>;
  if (!user) return <div className="loading"><div>{error || "Redirection vers la connexion…"}</div></div>;

  const modules = modulesByRole[user.role] ?? [];
  const metrics = data?.metrics ?? {};
  const sections = [...new Set(modules.map((module) => module.section))];
  const name = [user.prenom, user.nom].filter(Boolean).join(" ") || user.username;

  return (
    <main className="app-layout">
      <aside className="sidebar">
        <Link className="brand" href="/"><span className="brand-mark">E</span>EduManager</Link>
        <nav aria-label="Menu de votre espace">
          <div className="nav-caption">Espace de travail</div>
          <Link className="side-link active" href="/espace"><span className="side-icon">▦</span>Vue d’ensemble</Link>
          {sections.map((section) => <div key={section}>
            <div className="nav-caption">{section}</div>
            {modules.filter((module) => module.section === section).map((module) => <Link className="side-link" href={`/espace/${module.slug}`} key={module.slug}><span className="side-icon">{module.icon}</span>{module.title}</Link>)}
          </div>)}
        </nav>
        <div className="sidebar-user"><span className="user-avatar">{name.charAt(0).toUpperCase()}</span><span className="user-meta"><strong>{name}</strong><small>{friendlyRole[user.role] ?? user.role}</small></span><button className="icon-button" onClick={logout} aria-label="Se déconnecter" title="Se déconnecter">↪</button></div>
      </aside>

      <section className="main-area">
        <header className="app-topbar"><h1>Vue d’ensemble</h1><button className="button secondary small" onClick={logout}>Se déconnecter</button></header>
        <div className="app-content">
          <div className="welcome-row"><div><h2>Bonjour {user.prenom || name} 👋</h2><p>Voici les informations de votre espace EduManager.</p></div><span className="badge">{friendlyRole[user.role] ?? user.role}</span></div>
          {error && <div className="form-message" role="alert">{error}</div>}
          <div className="metric-grid">
            {Object.entries(metrics).map(([label, value]) => <article className="metric-card" key={label}><span>{label}</span><strong>{displayMetric(value)}</strong></article>)}
            {Object.keys(metrics).length === 0 && <div className="empty">Aucune statistique n’est disponible pour le moment.</div>}
          </div>
          <div className="panel" id="modules"><h3>Votre espace</h3><div className="module-grid">
            {modules.map((module) => <Link className="module-card" href={`/espace/${module.slug}`} key={module.slug}><span className="feature-icon">{module.icon}</span><strong>{module.title}</strong><p>{module.description}</p></Link>)}
          </div></div>
        </div>
      </section>
    </main>
  );
}
