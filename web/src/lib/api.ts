export type WebUser = {
  id: number;
  username: string;
  nom: string | null;
  prenom: string | null;
  genre: string | null;
  email: string | null;
  telephone: string | null;
  role: string;
};

export type Formation = {
  id: number;
  nom: string;
  description: string | null;
  dureeHeures: number;
  prix: number;
  capacite: number | null;
};

export class ApiError extends Error {
  constructor(message: string, readonly status: number) {
    super(message);
    this.name = "ApiError";
  }
}

type CsrfResponse = { headerName: string; token: string };
let csrfToken: Promise<CsrfResponse> | undefined;

async function readCsrfToken(): Promise<CsrfResponse> {
  csrfToken ??= fetch("/api/csrf", { credentials: "include", cache: "no-store" })
    .then(async (response) => {
      if (!response.ok) throw new ApiError("Impossible de sécuriser la session.", response.status);
      return response.json() as Promise<CsrfResponse>;
    })
    .catch((error: unknown) => {
      csrfToken = undefined;
      throw error;
    });
  return csrfToken;
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<T> {
  const method = (init.method ?? "GET").toUpperCase();
  const headers = new Headers(init.headers);
  if (init.body && !headers.has("Content-Type")) headers.set("Content-Type", "application/json");
  if (!["GET", "HEAD", "OPTIONS"].includes(method)) {
    const csrf = await readCsrfToken();
    headers.set(csrf.headerName, csrf.token);
  }

  const response = await fetch(`/api/${path.replace(/^\/+/, "")}`, {
    ...init,
    method,
    headers,
    credentials: "include",
    cache: "no-store",
  });
  if (response.status === 204) return undefined as T;
  const data = await response.json().catch(() => null) as { message?: string } | null;
  if (!response.ok) {
    if (response.status === 403 && method !== "GET") csrfToken = undefined;
    throw new ApiError(data?.message ?? "Une erreur est survenue.", response.status);
  }
  return data as T;
}
