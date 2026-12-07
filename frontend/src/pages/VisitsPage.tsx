import { useEffect, useRef, useState } from "react";
import type { ChangeEvent, FormEvent } from "react";
import { BookingQrCode } from "@/components/BookingQrCode";
import { CustomSelect } from "@/components/CustomSelect";
import { Modal } from "@/components/Modal";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { Empty, EmptyDescription, EmptyHeader, EmptyTitle } from "@/components/ui/empty";
import { Field, FieldError, FieldGroup, FieldLabel } from "@/components/ui/field";
import { Input } from "@/components/ui/input";
import { VisitCard } from "@/components/VisitCard";
import { formatDateTime } from "@/lib/format-date";
import { ApiError, BookingOutcomeUnknown, createBooking, isPositiveInt, listVisits } from "@/services/bookings";
import type { Booking, Visit } from "@/types/booking";

/**
 * Show future visits and the form that registers a guest booking.
 *
 * @returns The visits page.
 */
export function VisitsPage() {
  const [visits, setVisits] = useState<Visit[]>([]);
  const [loading, setLoading] = useState(true);
  const [refresh, setRefresh] = useState(0);
  const [loadError, setLoadError] = useState("");
  const [visitId, setVisitId] = useState("");
  const [participantCount, setParticipantCount] = useState("1");
  const [email, setEmail] = useState("");
  const [phone, setPhone] = useState("");
  const [visitError, setVisitError] = useState("");
  const [countError, setCountError] = useState("");
  const [emailError, setEmailError] = useState("");
  const [phoneError, setPhoneError] = useState("");
  const [submitError, setSubmitError] = useState("");
  const [confirmedBooking, setConfirmedBooking] = useState<Booking | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const submitPending = useRef(false);
  const bookableVisits = visits.filter((visit) => visit.availablePlaces > 0);
  const selectedVisit = bookableVisits.find((visit) => visit.id === visitId);
  const visitDataReady = !loading && !loadError;

  /** Load the visits when the page opens or the user requests a refresh. */
  useEffect(function loadOnRefresh() {
    const request = new AbortController();

    /** Read the visits and update the page if it still uses this request. */
    async function load() {
      try {
        const futureVisits = await listVisits(request.signal);
        if (!request.signal.aborted) {
          setVisits(futureVisits);
          setVisitId((currentVisitId) => futureVisits.some((visit) => visit.id === currentVisitId && visit.availablePlaces > 0)
            ? currentVisitId
            : "");
        }
      } catch (error) {
        if (!request.signal.aborted) {
          setLoadError(error instanceof ApiError ? error.message : "Non è stato possibile caricare le visite.");
        }
      } finally {
        if (!request.signal.aborted) setLoading(false);
      }
    }

    void load();

    /** Cancel this read when the page leaves or starts a new read. */
    return function cancelRead() {
      request.abort();
    };
  }, [refresh]);

  /** Request a new view of the available slots. */
  function refreshVisits() {
    setLoading(true);
    setLoadError("");
    setRefresh(refresh + 1);
  }

  /**
   * Store the visit that the user selects.
   *
   * @param value - The selected visit identifier.
   */
  function selectVisit(value: string) {
    setVisitId(value);
    const visit = bookableVisits.find((item) => item.id === value);
    if (visit && Number(participantCount) > visit.availablePlaces) {
      setParticipantCount(String(visit.availablePlaces));
    }
    setVisitError("");
    setCountError("");
  }

  /** Close the confirmation for the last booking. */
  function closeConfirmation() {
    setConfirmedBooking(null);
  }

  /**
   * Store the participant count as input text.
   *
   * @param event - The change in the participant count.
   */
  function changeParticipantCount(event: ChangeEvent<HTMLInputElement>) {
    const value = event.target.value;
    if (selectedVisit && Number(value) > selectedVisit.availablePlaces) {
      setParticipantCount(String(selectedVisit.availablePlaces));
      setCountError(`Puoi prenotare al massimo ${selectedVisit.availablePlaces} partecipanti.`);
      return;
    }
    setParticipantCount(value);
    setCountError("");
  }

  /**
   * Store the guest email and clear the previous field error.
   *
   * @param event - The change in the email field.
   */
  function changeEmail(event: ChangeEvent<HTMLInputElement>) {
    setEmail(event.target.value);
    setEmailError("");
  }

  /**
   * Store the phone number and clear the previous field error.
   *
   * @param event - The change in the phone field.
   */
  function changePhone(event: ChangeEvent<HTMLInputElement>) {
    setPhone(event.target.value);
    setPhoneError("");
  }

  /**
   * Validate the form and send one booking request.
   *
   * @param event - The booking form submit event.
   */
  async function submitBooking(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!visitDataReady || submitPending.current || bookableVisits.length === 0) return;

    setSubmitError("");
    if (!selectedVisit) {
      setVisitError("Seleziona una visita disponibile.");
      return;
    }
    const count = Number(participantCount);
    if (!isPositiveInt(count)) {
      setCountError("Inserisci un numero intero positivo di partecipanti.");
      return;
    }
    if (count > selectedVisit.availablePlaces) {
      setCountError("Il numero di partecipanti supera i posti disponibili.");
      return;
    }

    const guestEmail = email.trim();
    const guestPhone = phone.trim();
    const invalidEmail = guestEmail.length > 254 || !/^[^\s@]+@[^\s@]+$/.test(guestEmail);
    const invalidPhone = guestPhone.length > 32 || !/^\+?[0-9 ().-]+$/.test(guestPhone) ||
      guestPhone.replace(/\D/g, "").length < 6;
    setEmailError(invalidEmail ? "Inserisci un indirizzo e-mail valido." : "");
    setPhoneError(invalidPhone ? "Inserisci un numero con almeno sei cifre." : "");
    if (invalidEmail || invalidPhone) return;

    submitPending.current = true;
    setSubmitting(true);
    try {
      const booking = await createBooking({
        visitId: selectedVisit.id,
        participantCount: count,
        email: guestEmail,
        phone: guestPhone,
      });
      setConfirmedBooking(booking);
      setEmail("");
      setPhone("");
      refreshVisits();
    } catch (error) {
      if (error instanceof BookingOutcomeUnknown) {
        setSubmitError("La prenotazione potrebbe essere stata registrata. Il registro non consente di accertare l’esito di questo invio senza un riferimento.");
      } else if (error instanceof ApiError) {
        setSubmitError(error.message);
        if (error.status === 404 || error.status === 409) refreshVisits();
      } else {
        setSubmitError("Non è stato possibile completare la richiesta.");
      }
    } finally {
      submitPending.current = false;
      setSubmitting(false);
    }
  }

  const controlsDisabled = !visitDataReady || submitting || bookableVisits.length === 0;

  return (
    <div className="booking-page grid gap-8">
      <div>
        <h1 className="text-3xl font-semibold tracking-tight sm:text-4xl">Le visite del Museo del Borgo</h1>
        <p className="mt-2 max-w-2xl text-sm text-muted-foreground">
          Scegli un percorso e prenota la tua visita al museo.
        </p>
      </div>
      <div className="booking-layout">
        <section aria-labelledby="prenota" className="booking-sheet grid min-w-0 gap-6">
          <div className="grid gap-1">
            <h2 id="prenota" className="text-xl font-semibold">Prenota una visita</h2>
            <p className="text-sm text-muted-foreground">Scegli il percorso, indica i partecipanti e lascia i recapiti.</p>
            <p id="contatti-demo" className="text-sm text-muted-foreground">Usa recapiti fittizi. Non vengono inviate e-mail.</p>
          </div>
          {visitDataReady && visits.length > 0 && bookableVisits.length === 0 && (
            <p role="status" className="text-sm text-muted-foreground">Tutte le visite in programma sono esaurite.</p>
          )}
          <form noValidate onSubmit={submitBooking} className="grid gap-4">
            <FieldGroup className="booking-fields gap-4">
              <Field className="booking-visit-field" data-invalid={Boolean(visitError) || undefined} data-disabled={controlsDisabled || undefined}>
                <FieldLabel htmlFor="visita">Visita</FieldLabel>
                <CustomSelect
                  id="visita"
                  value={visitId}
                  placeholder="Scegli la tua visita"
                  onValueChange={selectVisit}
                  disabled={controlsDisabled}
                  invalid={Boolean(visitError)}
                  describedBy={visitError ? "visita-errore" : undefined}
                  options={bookableVisits.map((visit) => ({ value: visit.id, label: `${visit.title} · ${formatDateTime(visit.startsAt)}` }))}
                />
                {visitError && <FieldError id="visita-errore">{visitError}</FieldError>}
              </Field>
              <Field data-invalid={Boolean(countError) || undefined} data-disabled={controlsDisabled || undefined}>
                <FieldLabel htmlFor="partecipanti">Numero di partecipanti</FieldLabel>
                <Input
                  id="partecipanti"
                  type="number"
                  min={1}
                  max={selectedVisit?.availablePlaces}
                  step={1}
                  required
                  value={participantCount}
                  onChange={changeParticipantCount}
                  disabled={controlsDisabled}
                  aria-invalid={Boolean(countError)}
                  aria-describedby={countError ? "partecipanti-errore" : undefined}
                />
                {countError && <FieldError id="partecipanti-errore">{countError}</FieldError>}
              </Field>
              <Field data-invalid={Boolean(emailError) || undefined} data-disabled={controlsDisabled || undefined}>
                <FieldLabel htmlFor="email-ospite">E-mail</FieldLabel>
                <Input
                  id="email-ospite"
                  type="email"
                  maxLength={254}
                  placeholder="ospite@example.test"
                  autoComplete="off"
                  required
                  value={email}
                  onChange={changeEmail}
                  disabled={controlsDisabled}
                  aria-invalid={Boolean(emailError)}
                  aria-describedby={emailError ? "email-errore" : "contatti-demo"}
                />
                {emailError && <FieldError id="email-errore">{emailError}</FieldError>}
              </Field>
              <Field data-invalid={Boolean(phoneError) || undefined} data-disabled={controlsDisabled || undefined}>
                <FieldLabel htmlFor="telefono-ospite">Recapito telefonico</FieldLabel>
                <Input
                  id="telefono-ospite"
                  type="tel"
                  maxLength={32}
                  placeholder="+39 000 000 0000"
                  autoComplete="off"
                  required
                  value={phone}
                  onChange={changePhone}
                  disabled={controlsDisabled}
                  aria-invalid={Boolean(phoneError)}
                  aria-describedby={phoneError ? "telefono-errore" : "contatti-demo"}
                />
                {phoneError && <FieldError id="telefono-errore">{phoneError}</FieldError>}
              </Field>
            </FieldGroup>
            {selectedVisit && <div className="booking-summary" aria-live="polite">
              <p>{selectedVisit.title}</p>
              <time dateTime={selectedVisit.startsAt}>{formatDateTime(selectedVisit.startsAt)}</time>
              <p>Partecipanti: {participantCount || "Da indicare"}</p>
            </div>}
            <Button type="submit" disabled={controlsDisabled} className="min-h-12">
              {submitting ? "Invio in corso…" : "Conferma prenotazione"}
            </Button>
          </form>
          {submitError && (
            <Alert variant="destructive">
              <AlertTitle>Prenotazione non confermata</AlertTitle>
              <AlertDescription>{submitError}</AlertDescription>
            </Alert>
          )}
        </section>
        <section aria-labelledby="orari" className="grid min-w-0 gap-3">
          <h2 id="orari" className="text-xl font-semibold">Calendario delle visite</h2>
          {loading && <p role="status" className="text-sm text-muted-foreground">Caricamento delle visite…</p>}
          {loadError && (
            <Alert variant="destructive">
              <AlertTitle>Visite non disponibili</AlertTitle>
              <AlertDescription>
                <p>{loadError}</p>
                <Button type="button" variant="outline" onClick={refreshVisits} className="mt-2 w-fit">
                  Riprova
                </Button>
              </AlertDescription>
            </Alert>
          )}
          {visitDataReady && visits.length === 0 && (
            <Empty className="border bg-background">
              <EmptyHeader>
                <EmptyTitle>Nessuna visita in programma</EmptyTitle>
                <EmptyDescription>Al momento non ci sono visite future nel calendario.</EmptyDescription>
              </EmptyHeader>
            </Empty>
          )}
          {visitDataReady && visits.length > 0 && (
            <div className="visit-catalog grid min-w-0 gap-4 sm:grid-cols-2">
              {visits.map((visit) => (
                <VisitCard key={visit.id} visit={visit} />
              ))}
            </div>
          )}
        </section>
      </div>
      <Modal
        open={Boolean(confirmedBooking)}
        title="Prenotazione confermata"
        description="Conserva il riferimento o il codice QR per l’ingresso."
        onClose={closeConfirmation}
      >
        {confirmedBooking && (
          <div className="grid justify-items-center gap-5 text-center text-sm">
            <div className="grid gap-1">
              <span className="font-medium">{confirmedBooking.visitTitle}</span>
              <time dateTime={confirmedBooking.startsAt}>{formatDateTime(confirmedBooking.startsAt)}</time>
              <span>Partecipanti: {confirmedBooking.participantCount}</span>
              <span>Riferimento <strong className="break-all font-mono">{confirmedBooking.reference}</strong></span>
            </div>
            <BookingQrCode reference={confirmedBooking.reference} size={224} />
          </div>
        )}
      </Modal>
    </div>
  );
}

