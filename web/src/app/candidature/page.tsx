"use client";

import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { FormEvent, Suspense, useEffect, useState } from "react";
import { api, ApiError, type Formation } from "@/lib/api";

function ApplicationForm() {
  const router = useRouter();
  const search = useSearchParams();
  const [formations, setFormations] = useState<Formation[]>([]);
  const [formationId, setFormationId] = useState(search.get("formation") ?? "");
  const [form, setForm] = useState({ nom: "", prenom: "", email: "", telephone: "" });
  const [message, setMessage] = useState("");
  const [success, setSuccess] = useState(false);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    api<Formation[]>("public/formations").then((items) => {
      setFormations(items);
      if (!formationId && items[0]) setFormationId(String(items[0].id));
    }).catch((reason: unknown) => setMessage(reason instanceof Error ? reason.message : "Impossible de charger les formations."));
  }, []);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setBusy(true);
    setMessage("");
    try {
      await api("public/candidatures", { method: "POST", body: JSON.stringify({ ...form, formationId: Number(formationId) }) });
      setSuccess(true);
      setMessage("Votre candidature est enregistrée. L’équipe vous contactera après examen du dossier.");
    } catch (reason) {
      setMessage(reason instanceof ApiError ? reason.message : "L’envoi a échoué. Vérifiez les informations saisies.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-side">
        <Link className="brand" href="/"><span className="brand-mark">E</span>EduManager</Link>
        <div><div className="eyebrow"><span className="eyebrow-dot" /> Rejoignez-nous</div><h1>Votre prochain parcours commence ici.</h1><p>Complétez le formulaire. Votre dossier sera transmis à notre équipe des inscriptions.</p></div>
        <div className="auth-quote">Après l’envoi, vous pourrez suivre les prochaines étapes directement avec le centre de formation.</div>
      </section>
      <section className="auth-panel">
        <form className="auth-form" onSubmit={submit}>
          <div className="eyebrow">Candidature en ligne</div><h2>Déposer un dossier</h2><p>Les champs marqués sont requis.</p>
          <div className="field"><label htmlFor="prenom">Prénom</label><input id="prenom" autoComplete="given-name" required value={form.prenom} onChange={(e) => setForm({ ...form, prenom: e.target.value })} /></div>
          <div className="field"><label htmlFor="nom">Nom</label><input id="nom" autoComplete="family-name" required value={form.nom} onChange={(e) => setForm({ ...form, nom: e.target.value })} /></div>
          <div className="field"><label htmlFor="email">Adresse e-mail</label><input id="email" type="email" autoComplete="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} /></div>
          <div className="field"><label htmlFor="telephone">Téléphone</label><input id="telephone" type="tel" autoComplete="tel" required value={form.telephone} onChange={(e) => setForm({ ...form, telephone: e.target.value })} /></div>
          <div className="field"><label htmlFor="formation">Formation souhaitée</label><select id="formation" required value={formationId} onChange={(e) => setFormationId(e.target.value)}><option value="" disabled>Choisir une formation</option>{formations.map((formation) => <option key={formation.id} value={formation.id}>{formation.nom}</option>)}</select></div>
          {message && <div className={`form-message ${success ? "success" : ""}`} role="status">{message}</div>}
          <button className="button" type="submit" disabled={busy || success || formations.length === 0}>{busy ? "Envoi…" : success ? "Dossier transmis" : "Envoyer ma candidature"}</button>
          <Link className="back-link" href="/">← Retour à l’accueil</Link>
        </form>
      </section>
    </main>
  );
}

export default function CandidaturePage() {
  return <Suspense fallback={<div className="loading">Chargement…</div>}><ApplicationForm /></Suspense>;
}
