import { useEffect, useRef, useState } from "react";
import type { FormEvent } from "react";
import { useNavigate } from "react-router";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Field, FieldLabel } from "@/components/ui/field";
import { hasSession, login } from "@/services/auth";

export function LoginPage() {
  const navigate = useNavigate();
  const [error, setError] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const pending = useRef(false);

  useEffect(() => {
    const request = new AbortController();
    void hasSession(request.signal).then((authenticated) => {
      if (!request.signal.aborted && authenticated) void navigate("/prenotazioni", { replace: true });
    }).catch(() => {
      if (!request.signal.aborted) setError("Impossibile verificare la sessione. Puoi provare ad accedere.");
    });
    return () => request.abort();
  }, [navigate]);

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (pending.current) return;
    const fields = new FormData(event.currentTarget);
    pending.current = true;
    setSubmitting(true);
    setError("");
    try {
      await login(String(fields.get("username")), String(fields.get("password")));
      void navigate("/prenotazioni", { replace: true });
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : "Accesso non confermato. Riprova.");
    } finally {
      pending.current = false;
      setSubmitting(false);
    }
  }

  return (
    <section className="login-layout">
      <div><h1>Backoffice</h1><p className="mt-5 text-muted-foreground">Accedi per consultare e gestire le prenotazioni.</p></div>
      <form onSubmit={submit} className="grid gap-6" aria-label="Accesso amministratore">
        <Field><FieldLabel htmlFor="username">Nome utente</FieldLabel>
          <Input id="username" name="username" autoComplete="username" required maxLength={100} /></Field>
        <Field><FieldLabel htmlFor="password">Password</FieldLabel>
          <Input id="password" name="password" type="password" autoComplete="current-password" required maxLength={200} /></Field>
        {error && <p role="alert" className="text-destructive">{error}</p>}
        <Button type="submit" disabled={submitting} className="min-h-12">{submitting ? "Accesso in corso…" : "Accedi"}</Button>
      </form>
    </section>
  );
}
