"use client";

import Link from "next/link";
import { FormEvent, useCallback, useEffect, useMemo, useState } from "react";
import { useParams, useRouter } from "next/navigation";
import { api, ApiError, type WebUser } from "@/lib/api";

type Row = Record<string, unknown>;
type Field = { key: string; label: string; type?: string };

const titles: Record<string, { title: string; icon: string; description: string }> = {
  "mes-cohortes": { title: "Mes cohortes", icon: "◫", description: "Consultez vos groupes et apprenants associés." },
  candidatures: { title: "Candidatures", icon: "▣", description: "Consultez les dossiers et enregistrez les décisions." },
  formations: { title: "Formations", icon: "▤", description: "Consultez et gérez les programmes proposés." },
  cohortes: { title: "Cohortes", icon: "◫", description: "Organisez les groupes d’apprenants." },
  formateurs: { title: "Formateurs", icon: "◇", description: "Consultez et gérez l’équipe pédagogique." },
  apprenants: { title: "Apprenants", icon: "◎", description: "Consultez les dossiers et parcours des apprenants." },
  matieres: { title: "Matières", icon: "▧", description: "Consultez et gérez les matières des cohortes." },
  sessions: { title: "Sessions", icon: "◷", description: "Consultez les séances et leur planning." },
  presences: { title: "Présences", icon: "✓", description: "Faites l’appel pour vos séances." },
  notes: { title: "Notes", icon: "▤", description: "Consultez ou saisissez les résultats." },
  justificatifs: { title: "Justificatifs", icon: "▣", description: "Examinez les justificatifs d’absence." },
  cours: { title: "Mes cours", icon: "◫", description: "Consultez vos matières et supports disponibles." },
  "emploi-du-temps": { title: "Emploi du temps", icon: "◷", description: "Consultez vos prochaines séances." },
  absences: { title: "Mes absences", icon: "✓", description: "Consultez les absences et justificatifs." },
  paiements: { title: "Paiements", icon: "◈", description: "Consultez les règlements et soldes." },
  rapports: { title: "Rapports", icon: "▧", description: "Consultez le suivi des paiements." },
  certificats: { title: "Certificats", icon: "▧", description: "Consultez les certificats des apprenants." },
  audit: { title: "Journal d’audit", icon: "▤", description: "Consultez les ajouts, modifications et suppressions enregistrés." },
};

const forms: Record<string, Field[]> = {
  formations: [
    { key: "nom", label: "Nom" }, { key: "description", label: "Description" },
    { key: "dureeHeures", label: "Durée (heures)", type: "number" },
    { key: "prix", label: "Prix (FCFA)", type: "number" }, { key: "capacite", label: "Capacité", type: "number" },
  ],
  cohortes: [
    { key: "nom", label: "Nom de la cohorte" }, { key: "formationId", label: "ID de la formation", type: "number" },
    { key: "trainerId", label: "ID du formateur", type: "number" }, { key: "dateDebut", label: "Date de début", type: "date" },
    { key: "dateFin", label: "Date de fin", type: "date" },
  ],
  formateurs: [
    { key: "nom", label: "Nom" }, { key: "prenom", label: "Prénom" }, { key: "email", label: "E-mail", type: "email" },
    { key: "telephone", label: "Téléphone" }, { key: "specialite", label: "Spécialité" },
  ],
  apprenants: [
    { key: "matricule", label: "Matricule" }, { key: "nom", label: "Nom" }, { key: "prenom", label: "Prénom" },
    { key: "email", label: "E-mail", type: "email" }, { key: "telephone", label: "Téléphone" },
    { key: "cohortId", label: "ID de la cohorte", type: "number" },
  ],
  matieres: [
    { key: "cohortId", label: "ID de la cohorte", type: "number" }, { key: "nom", label: "Nom" },
    { key: "description", label: "Description" }, { key: "coefficient", label: "Coefficient", type: "number" },
    { key: "trainerId", label: "ID du formateur", type: "number" },
  ],
  sessions: [
    { key: "cohortId", label: "ID de la cohorte", type: "number" }, { key: "dateSession", label: "Date", type: "date" },
    { key: "heureDebut", label: "Début", type: "time" }, { key: "heureFin", label: "Fin", type: "time" },
    { key: "sujet", label: "Sujet" }, { key: "description", label: "Description" },
  ],
  notes: [
    { key: "studentId", label: "ID de l’apprenant", type: "number" }, { key: "matiere", label: "Matière" },
    { key: "note", label: "Note sur 20", type: "number" }, { key: "coefficient", label: "Coefficient", type: "number" },
  ],
};

function endpointFor(module: string, role: string): string | null {
  if (module === "audit") return role === "ADMINISTRATEUR" ? "audit" : null;
  if (role === "APPRENANT") {
    const studentRoutes: Record<string, string> = {
      cours: "student/cours", notes: "student/notes", "emploi-du-temps": "student/emploi-du-temps",
      absences: "student/absences", paiements: "student/paiements", certificats: "student/certificat",
    };
    return studentRoutes[module] ?? null;
  }
  if (role === "FORMATEUR") {
    const trainerRoutes: Record<string, string> = {
      "mes-cohortes": "trainer/cohortes", sessions: "trainer/sessions", presences: "trainer/sessions",
      matieres: "trainer/matieres", notes: "trainer/notes", justificatifs: "trainer/justificatifs",
    };
    return trainerRoutes[module] ?? null;
  }
  const managementRoutes: Record<string, string> = {
    candidatures: "manage/candidatures", formations: "manage/formations", cohortes: "manage/cohortes",
    formateurs: "manage/formateurs", apprenants: "manage/apprenants", matieres: "manage/matieres",
    sessions: "manage/sessions", notes: "manage/notes", certificats: "manage/certificats",
  };
  if (module === "paiements" || module === "rapports") return "payments/candidatures";
  return managementRoutes[module] ?? null;
}

function formatCell(value: unknown): string {
  if (value == null || value === "") return "—";
  if (typeof value === "object") return JSON.stringify(value);
  return String(value);
}

export default function ModulePage() {
  const params = useParams<{ module: string }>();
  const router = useRouter();
  const module = params.module;
  const meta = titles[module] ?? { title: "Espace", icon: "▦", description: "Consultez les informations de votre espace." };
  const [user, setUser] = useState<WebUser | null>(null);
  const [rows, setRows] = useState<Row[]>([]);
  const [query, setQuery] = useState("");
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [busy, setBusy] = useState(true);
  const [saving, setSaving] = useState(false);
  const [form, setForm] = useState<Record<string, string>>({});
  const [attendanceSession, setAttendanceSession] = useState<number | null>(null);
  const [attendanceRows, setAttendanceRows] = useState<Row[]>([]);
  const endpoint = useMemo(() => endpointFor(module, user?.role ?? ""), [module, user?.role]);

  const load = useCallback(async (activeEndpoint: string) => {
    setBusy(true);
    setError("");
    try {
      const suffix = query.trim() ? `?q=${encodeURIComponent(query.trim())}` : "";
      const result = await api<unknown>(`${activeEndpoint}${suffix}`);
      setRows(Array.isArray(result) ? result as Row[] : result && typeof result === "object" ? [result as Row] : []);
    } catch (reason) {
      if (reason instanceof ApiError && reason.status === 401) router.replace("/connexion");
      else setError(reason instanceof Error ? reason.message : "Impossible de charger ces informations.");
    } finally { setBusy(false); }
  }, [query, router]);

  useEffect(() => {
    api<WebUser>("auth/me").then((current) => setUser(current)).catch(() => router.replace("/connexion"));
  }, [router]);

  useEffect(() => { if (endpoint) void load(endpoint); }, [endpoint, load]);

  // Les webhooks mettent à jour la base côté serveur ; l'écran comptable recharge
  // discrètement les statuts afin que le versement apparaisse sans action manuelle.
  useEffect(() => {
    if (module !== "paiements" || !endpoint || !["ADMINISTRATEUR", "COMPTABLE"].includes(user?.role ?? "")) return;
    const refresh = async () => {
      if (document.visibilityState !== "visible") return;
      try {
        const suffix = query.trim() ? `?q=${encodeURIComponent(query.trim())}` : "";
        const result = await api<unknown>(`${endpoint}${suffix}`);
        setRows(Array.isArray(result) ? result as Row[] : result && typeof result === "object" ? [result as Row] : []);
      } catch {
        // L'actualisation périodique ne remplace pas les erreurs du chargement initial.
      }
    };
    const timer = window.setInterval(() => { void refresh(); }, 15000);
    return () => window.clearInterval(timer);
  }, [endpoint, module, query, user?.role]);

  const fields = forms[module] ?? [];
  const columns = rows.length ? Object.keys(rows[0]).filter((key) => !["chemin", "supportChemin"].includes(key)).slice(0, 7) : [];

  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!endpoint) return;
    setSaving(true);
    setNotice("");
    try {
      const payload: Row = { id: 0 };
      fields.forEach((field) => {
        const value = form[field.key] ?? "";
        payload[field.key] = field.type === "number" ? (value === "" ? null : Number(value)) : value || null;
      });
      await api(endpoint, { method: "POST", body: JSON.stringify(payload) });
      setForm({});
      setNotice("Enregistrement effectué.");
      await load(endpoint);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "L’enregistrement a échoué.");
    } finally { setSaving(false); }
  }

  async function decide(row: Row, acceptee: boolean) {
    if (!row.id || !endpoint) return;
    const amount = acceptee ? Number(window.prompt("Montant à payer (FCFA)", String(row.prixFormation ?? row.montant ?? ""))) : 0;
    if (acceptee && (!Number.isFinite(amount) || amount <= 0)) return;
    const motif = acceptee ? "" : (window.prompt("Motif du rejet") ?? "").trim();
    if (!acceptee && !motif) return;
    try {
      const result = await api<{ message: string }>(`manage/candidatures/${row.id}/decision`, {
        method: "POST", body: JSON.stringify({ acceptee, montant: amount, motif }),
      });
      setNotice(result.message);
      await load(endpoint);
    } catch (reason) { setError(reason instanceof Error ? reason.message : "La décision n’a pas pu être enregistrée."); }
  }

  async function openAttendance(row: Row) {
    const sessionId = Number(row.id);
    if (!Number.isInteger(sessionId) || sessionId <= 0) return;
    try {
      const result = await api<{ sessionId: number; students: Row[] }>(`trainer/sessions/${sessionId}/presences`);
      setAttendanceSession(result.sessionId);
      setAttendanceRows(result.students);
    } catch (reason) { setError(reason instanceof Error ? reason.message : "Impossible de charger l’appel."); }
  }

  async function saveAttendance() {
    if (!attendanceSession) return;
    try {
      await api(`trainer/sessions/${attendanceSession}/presences`, {
        method: "POST",
        body: JSON.stringify({ students: attendanceRows.map((student) => ({ studentId: student.studentId, present: student.present })) }),
      });
      setNotice("Les présences ont été enregistrées.");
      setAttendanceSession(null);
    } catch (reason) { setError(reason instanceof Error ? reason.message : "Impossible d’enregistrer les présences."); }
  }

  if (!user || busy && rows.length === 0) return <div className="loading"><span className="spinner" /></div>;
  if (!endpoint) return <main className="app-layout"><section className="main-area"><div className="app-content"><div className="panel"><h2>{meta.title}</h2><p>Ce module n’est pas disponible pour votre rôle.</p><Link className="back-link" href="/espace">← Retour au tableau de bord</Link></div></div></section></main>;

  return (
    <main className="app-layout">
      <aside className="sidebar"><Link className="brand" href="/espace"><span className="brand-mark">E</span>EduManager</Link><nav><div className="nav-caption">Navigation</div><Link className="side-link" href="/espace">▦ Vue d’ensemble</Link><span className="side-link active">{meta.icon} {meta.title}</span></nav></aside>
      <section className="main-area">
        <header className="app-topbar"><h1>{meta.title}</h1><Link className="button secondary small" href="/espace">Retour au tableau de bord</Link></header>
        <div className="app-content">
          <div className="welcome-row"><div><h2>{meta.title}</h2><p>{meta.description}</p></div><button className="button secondary small" onClick={() => void load(endpoint)}>Actualiser</button></div>
          {(error || notice) && <div className={`form-message ${notice ? "success" : ""}`} role="status">{notice || error}</div>}
          {module !== "presences" && <div className="field"><label htmlFor="search">Rechercher</label><input id="search" value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Nom, e-mail ou référence…" /></div>}
          {fields.length > 0 && !["APPRENANT", "FORMATEUR"].includes(user.role) && <form className="panel form-grid" onSubmit={save}><h3>Ajouter un élément</h3><div className="module-form-grid">{fields.map((field) => <div className="field" key={field.key}><label htmlFor={field.key}>{field.label}</label><input id={field.key} required={field.key !== "description" && field.key !== "capacite" && field.key !== "specialite"} type={field.type ?? "text"} value={form[field.key] ?? ""} onChange={(event) => setForm({ ...form, [field.key]: event.target.value })} /></div>)}</div><button className="button small" type="submit" disabled={saving}>{saving ? "Enregistrement…" : "Enregistrer"}</button></form>}
                    {attendanceSession !== null && <div className="panel"><div className="welcome-row"><div><h3>Appel de la séance #{attendanceSession}</h3><p>Cochez les apprenants présents puis enregistrez.</p></div><button className="button small" onClick={() => void saveAttendance()}>Enregistrer l’appel</button></div><div className="table-wrap"><table><thead><tr><th>Matricule</th><th>Apprenant</th><th>Présent</th></tr></thead><tbody>{attendanceRows.map((student) => <tr key={String(student.studentId)}><td>{formatCell(student.matricule)}</td><td>{formatCell(`${student.prenom ?? ""} ${student.nom ?? ""}`.trim())}</td><td><input aria-label="Présence" type="checkbox" checked={Boolean(student.present)} onChange={(event) => setAttendanceRows((current) => current.map((item) => item.studentId === student.studentId ? { ...item, present: event.target.checked } : item))} /></td></tr>)}</tbody></table></div></div>}
          <div className="panel table-panel"><h3>Résultats <span className="muted-count">{rows.length}</span></h3>{busy ? <div className="empty">Chargement…</div> : rows.length === 0 ? <div className="empty">Aucun résultat à afficher.</div> : <div className="table-wrap"><table><thead><tr>{columns.map((column) => <th key={column}>{column}</th>)}{(module === "candidatures" || module === "presences") && <th>Action</th>}</tr></thead><tbody>{rows.map((row, index) => <tr key={String(row.id ?? index)}>{columns.map((column) => <td key={column}>{formatCell(row[column])}</td>)}{module === "candidatures" && <td className="row-actions"><button className="button small" onClick={() => void decide(row, true)}>Accepter</button><button className="button secondary small" onClick={() => void decide(row, false)}>Rejeter</button></td>}{module === "presences" && <td><button className="button small" onClick={() => void openAttendance(row)}>Faire appel</button></td>}</tr>)}</tbody></table></div>}</div>
        </div>
      </section>
    </main>
  );
}
