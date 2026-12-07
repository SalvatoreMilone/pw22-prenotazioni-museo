import { apiRoot, csrfHeaders } from "./http";

export async function hasSession(signal: AbortSignal): Promise<boolean> {
  const response = await fetch(`${apiRoot}/auth/session`, { signal, cache: "no-store" });
  if (response.status === 401) return false;
  if (!response.ok) throw new Error("Impossibile verificare l'accesso. Riprova.");
  const data: unknown = await response.json();
  if (!data || typeof data !== "object" || !("username" in data) || data.username !== "admin") {
    throw new Error("La risposta di accesso non è valida.");
  }
  return true;
}

export async function login(username: string, password: string): Promise<void> {
  const headers = await csrfHeaders();
  const response = await fetch(`${apiRoot}/auth/login`, {
    method: "POST", headers, body: new URLSearchParams({ username, password }),
  });
  if (response.status === 401) throw new Error("Nome utente o password non validi.");
  if (response.status !== 204) throw new Error("Accesso non confermato. Aggiorna la pagina e riprova.");
}

export async function logout(): Promise<void> {
  const headers = await csrfHeaders();
  const response = await fetch(`${apiRoot}/auth/logout`, { method: "POST", headers });
  if (response.status !== 204) throw new Error("Uscita non confermata. Riprova.");
}
