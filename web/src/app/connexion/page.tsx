"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { FormEvent, useState } from "react";
import { api, ApiError, type WebUser } from "@/lib/api";

export default function LoginPage() {
  const router = useRouter();
  const [identifier, setIdentifier] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    setBusy(true);
    try {
      await api<WebUser>("auth/login", { method: "POST", body: JSON.stringify({ identifier, password }) });
      router.replace("/espace");
    } catch (reason) {
      setError(reason instanceof ApiError ? reason.message : "Connexion impossible. Vérifiez vos identifiants et réessayez.");
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="auth-page">
      <section className="auth-side">
        <Link className="brand" href="/"><span className="brand-mark">E</span>EduManager</Link>
        <div><div className="eyebrow"><span className="eyebrow-dot" /> Votre espace de formation</div><h1>Bienvenue dans votre espace.</h1><p>Retrouvez vos cours, vos démarches et les informations utiles à votre parcours.</p></div>
        <div className="auth-quote">Une plateforme pensée pour simplifier le quotidien des équipes et des apprenants.<strong>EduManager · Centre de formation</strong></div>
      </section>
      <section className="auth-panel">
        <form className="auth-form" onSubmit={submit}>
          <div className="eyebrow">Connexion sécurisée</div>
          <h2>Se connecter</h2>
          <p>Utilisez votre identifiant ou votre adresse e-mail.</p>
          <div className="field"><label htmlFor="identifier">Identifiant ou adresse e-mail</label><input id="identifier" autoComplete="username" required value={identifier} onChange={(event) => setIdentifier(event.target.value)} placeholder="nom@exemple.com" /></div>
          <div className="field"><label htmlFor="password">Mot de passe</label><input id="password" type="password" autoComplete="current-password" required value={password} onChange={(event) => setPassword(event.target.value)} placeholder="Votre mot de passe" /></div>
          {error && <div className="form-message" role="alert">{error}</div>}
          <button className="button" type="submit" disabled={busy}>{busy ? "Connexion…" : "Se connecter"}</button>
          <Link className="back-link" href="/">← Retour à l’accueil</Link>
        </form>
      </section>
    </main>
  );
}
