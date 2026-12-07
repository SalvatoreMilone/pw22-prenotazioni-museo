export const apiRoot = "/api";

/** Read a fresh token because login and logout rotate the session's CSRF token. */
export async function csrfHeaders(): Promise<Record<string, string>> {
  const response = await fetch(`${apiRoot}/auth/csrf`, { cache: "no-store" });
  if (!response.ok) throw new Error("Impossibile preparare la richiesta. Aggiorna la pagina e riprova.");
  const data: unknown = await response.json();
  if (!data || typeof data !== "object" || !("token" in data) || typeof data.token !== "string" ||
      !("headerName" in data) || data.headerName !== "X-CSRF-TOKEN") {
    throw new Error("La risposta di sicurezza non è valida.");
  }
  return { [data.headerName]: data.token };
}
