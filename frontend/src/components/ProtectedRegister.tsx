import { useEffect, useState } from "react";
import { useNavigate } from "react-router";
import { Button } from "@/components/ui/button";
import { BookingsPage } from "@/pages/BookingsPage";
import { hasSession } from "@/services/auth";

export function ProtectedRegister() {
  const navigate = useNavigate();
  const [authenticated, setAuthenticated] = useState(false);
  const [error, setError] = useState("");
  const [refresh, setRefresh] = useState(0);

  useEffect(() => {
    const request = new AbortController();
    void hasSession(request.signal).then((valid) => {
      if (request.signal.aborted) return;
      if (valid) setAuthenticated(true);
      else void navigate("/backoffice", { replace: true });
    }).catch(() => {
      if (!request.signal.aborted) setError("Impossibile verificare l'accesso. Riprova.");
    });
    return () => request.abort();
  }, [navigate, refresh]);

  return (
    <div className="grid gap-6">
      {error && <div role="alert"><p>{error}</p>{!authenticated &&
        <Button onClick={() => { setError(""); setRefresh(refresh + 1); }}>Riprova</Button>}</div>}
      {authenticated ? <>
        <BookingsPage />
      </> : !error && <p role="status">Verifica dell'accesso…</p>}
    </div>
  );
}
