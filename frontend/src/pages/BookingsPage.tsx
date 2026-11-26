import { useEffect, useState } from "react";
import type { ChangeEvent } from "react";
import { QrCodeIcon, Trash2Icon } from "lucide-react";
import { BookingQrCode } from "@/components/BookingQrCode";
import { CustomSelect } from "@/components/CustomSelect";
import { Modal } from "@/components/Modal";
import { VisitMultiCombobox } from "@/components/VisitMultiCombobox";
import { Alert, AlertDescription, AlertTitle } from "@/components/ui/alert";
import { Button } from "@/components/ui/button";
import { Empty, EmptyDescription, EmptyHeader, EmptyTitle } from "@/components/ui/empty";
import { Input } from "@/components/ui/input";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { formatDateTime } from "@/lib/format-date";
import { ApiError, deleteBooking, listBookings } from "@/services/bookings";
import type { Booking } from "@/types/booking";

type BookingOrder = "registration" | "visit";

/**
 * Show and manage the bookings in the local museum register.
 *
 * @returns The register page.
 */
export function BookingsPage() {
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState("");
  const [refresh, setRefresh] = useState(0);
  const [deletingReference, setDeletingReference] = useState("");
  const [confirmationReference, setConfirmationReference] = useState("");
  const [deleteMessage, setDeleteMessage] = useState("");
  const [searchText, setSearchText] = useState("");
  const [order, setOrder] = useState<BookingOrder>("registration");
  const [selectedVisitTitles, setSelectedVisitTitles] = useState<string[]>([]);
  const [qrReference, setQrReference] = useState("");
  const visitTitles = [...new Set(bookings.map((booking) => booking.visitTitle))].sort((left, right) => left.localeCompare(right, "it"));
  const normalizedSearch = searchText.trim().toLocaleLowerCase("it");
  const visibleBookings = bookings
    .filter((booking) => selectedVisitTitles.length === 0 || selectedVisitTitles.includes(booking.visitTitle))
    .filter((booking) => !normalizedSearch || `${booking.reference} ${booking.visitTitle}`.toLocaleLowerCase("it").includes(normalizedSearch))
    .sort((left, right) => {
      const leftDate = order === "registration" ? left.createdAt : left.startsAt;
      const rightDate = order === "registration" ? right.createdAt : right.startsAt;
      return Date.parse(rightDate) - Date.parse(leftDate);
    });
  const bookingToDelete = bookings.find((booking) => booking.reference === confirmationReference);

  /** Load the register when the page opens or the user tries again. */
  useEffect(function loadOnRefresh() {
    const request = new AbortController();

    /** Read the register and update the page if the request is current. */
    async function load() {
      try {
        const register = await listBookings(request.signal);
        if (!request.signal.aborted) setBookings(register);
      } catch (error) {
        if (!request.signal.aborted) {
          setLoadError(error instanceof ApiError ? error.message : "Non è stato possibile caricare le prenotazioni.");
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

  /** Request another read of the register after an error. */
  function retryRead() {
    setLoading(true);
    setLoadError("");
    setRefresh((currentRefresh) => currentRefresh + 1);
  }

  /** Store the search text used to filter the loaded register. */
  function changeSearch(event: ChangeEvent<HTMLInputElement>) {
    setSearchText(event.target.value);
  }

  /** Store the selected date field used to order the loaded register. */
  function changeOrder(value: string) {
    setOrder(value === "visit" ? "visit" : "registration");
  }

  /** Store all visit titles selected in the local filter. */
  function changeVisitTitles(titles: string[]) {
    setSelectedVisitTitles(titles);
  }

  /** Open the confirmation dialog for one booking. */
  function requestDelete(reference: string) {
    setConfirmationReference(reference);
  }

  /** Close the deletion confirmation dialog. */
  function closeDeleteConfirmation() {
    if (!deletingReference) setConfirmationReference("");
  }

  /** Open the QR dialog for one booking. */
  function showQrCode(reference: string) {
    setQrReference(reference);
  }

  /** Close the QR dialog. */
  function closeQrCode() {
    setQrReference("");
  }

  /** Confirm deletion of the selected booking. */
  function deleteSelectedBooking() {
    void confirmDelete();
  }

  /** Delete the confirmed booking and report the actual result. */
  async function confirmDelete() {
    const reference = confirmationReference;
    if (!reference || deletingReference) return;

    setDeletingReference(reference);
    setDeleteMessage("");
    try {
      await deleteBooking(reference);
      setBookings((currentBookings) => currentBookings.filter((booking) => booking.reference !== reference));
      if (qrReference === reference) setQrReference("");
      setDeleteMessage("Prenotazione eliminata.");
      setConfirmationReference("");
    } catch (error) {
      if (error instanceof ApiError && error.status === 404) {
        setBookings((currentBookings) => currentBookings.filter((booking) => booking.reference !== reference));
        setDeleteMessage("La prenotazione era già assente. Il registro è stato aggiornato.");
        setConfirmationReference("");
        setRefresh((currentRefresh) => currentRefresh + 1);
      } else if (error instanceof ApiError) {
        setDeleteMessage(error.message);
        setConfirmationReference("");
      } else {
        setDeleteMessage(error instanceof Error ? error.message : "Non è stato possibile confermare l'eliminazione.");
        setConfirmationReference("");
      }
    } finally {
      setDeletingReference("");
    }
  }

  return (
    <section aria-labelledby="registro" className="grid min-w-0 gap-6">
      <div>
        <h1 id="registro" className="text-3xl font-semibold tracking-tight sm:text-4xl">Registro prenotazioni</h1>
        <p className="mt-2 max-w-xl text-muted-foreground">
          Consulta le prenotazioni registrate per le visite del museo.
        </p>
      </div>
      {loading && <p role="status" className="text-sm text-muted-foreground">Caricamento delle prenotazioni…</p>}
      {loadError && (
        <Alert variant="destructive">
          <AlertTitle>Registro non disponibile</AlertTitle>
          <AlertDescription>
            <p>{loadError}</p>
            <Button type="button" variant="outline" onClick={retryRead} className="mt-2 w-fit">
              Riprova
            </Button>
          </AlertDescription>
        </Alert>
      )}
      {deleteMessage && <p role="status" aria-live="polite" className="text-sm text-muted-foreground">{deleteMessage}</p>}
      {!loading && !loadError && bookings.length === 0 && (
        <Empty className="border bg-background">
          <EmptyHeader>
            <EmptyTitle>Nessuna prenotazione registrata</EmptyTitle>
            <EmptyDescription>Le prenotazioni confermate appariranno qui.</EmptyDescription>
          </EmptyHeader>
        </Empty>
      )}
      {!loading && !loadError && bookings.length > 0 && (
        <>
          <section aria-label="Filtri del registro" className="grid gap-4 rounded-lg border bg-background p-4 sm:grid-cols-2 lg:grid-cols-[minmax(12rem,1fr)_14rem_minmax(14rem,1fr)]">
            <label className="grid gap-1.5 text-sm font-medium" htmlFor="ricerca-prenotazioni">
              Cerca riferimento o visita
              <Input id="ricerca-prenotazioni" type="search" value={searchText} onChange={changeSearch} />
            </label>
            <div className="grid gap-1.5 text-sm font-medium">
              <label htmlFor="ordinamento-prenotazioni">Ordina per</label>
              <CustomSelect id="ordinamento-prenotazioni" value={order} onValueChange={changeOrder} options={[
                { value: "registration", label: "Data di registrazione" },
                { value: "visit", label: "Data della visita" },
              ]} />
            </div>
            <div className="grid gap-1.5 text-sm font-medium">
              <label htmlFor="filtro-visite">Tipologie di visita</label>
              <VisitMultiCombobox id="filtro-visite" options={visitTitles} value={selectedVisitTitles} onValueChange={changeVisitTitles} />
            </div>
          </section>
          {visibleBookings.length === 0 ? (
            <Empty className="border bg-background">
              <EmptyHeader>
                <EmptyTitle>Nessun risultato</EmptyTitle>
                <EmptyDescription>Modifica la ricerca o le tipologie selezionate.</EmptyDescription>
              </EmptyHeader>
            </Empty>
          ) : (
            <div className="min-w-0 overflow-x-auto rounded-lg border bg-background">
              <Table aria-labelledby="registro">
                <TableHeader>
                  <TableRow>
                    <TableHead scope="col">Riferimento</TableHead>
                    <TableHead scope="col">Visita</TableHead>
                    <TableHead scope="col">Data e ora della visita</TableHead>
                    <TableHead scope="col" className="text-right">Partecipanti</TableHead>
                    <TableHead scope="col">Data e ora di registrazione</TableHead>
                    <TableHead scope="col"><span className="sr-only">Azioni</span></TableHead>
                  </TableRow>
                </TableHeader>
                <TableBody>{visibleBookings.map((booking) => (
                  <TableRow key={booking.reference}>
                    <TableCell>
                      <div className="flex min-w-36 flex-col items-center gap-2">
                        <div className="flex items-center justify-center gap-2">
                          <span className="break-all font-mono text-xs">{booking.reference}</span>
                          <Button
                            type="button"
                            variant="outline"
                            size="icon-sm"
                            aria-label={`Mostra QR per la prenotazione ${booking.reference}`}
                            onClick={() => showQrCode(booking.reference)}
                          >
                            <QrCodeIcon aria-hidden="true" />
                          </Button>
                        </div>
                      </div>
                    </TableCell>
                    <TableCell className="whitespace-normal font-medium">{booking.visitTitle}</TableCell>
                    <TableCell><time dateTime={booking.startsAt}>{formatDateTime(booking.startsAt)}</time></TableCell>
                    <TableCell className="text-right tabular-nums">{booking.participantCount}</TableCell>
                    <TableCell><time dateTime={booking.createdAt}>{formatDateTime(booking.createdAt)}</time></TableCell>
                    <TableCell>
                      <Button
                        type="button"
                        variant="destructive"
                        size="icon-sm"
                        aria-label={`Elimina prenotazione ${booking.reference}`}
                        disabled={Boolean(deletingReference)}
                        onClick={() => requestDelete(booking.reference)}
                      >
                        <Trash2Icon aria-hidden="true" />
                      </Button>
                    </TableCell>
                  </TableRow>
                ))}</TableBody>
              </Table>
            </div>
          )}
        </>
      )}
      <Modal
        open={Boolean(bookingToDelete)}
        title="Eliminare la prenotazione?"
        description={bookingToDelete ? `La prenotazione ${bookingToDelete.reference} verrà rimossa dal registro.` : undefined}
        onClose={closeDeleteConfirmation}
        actions={(
          <>
            <Button type="button" variant="outline" onClick={closeDeleteConfirmation} disabled={Boolean(deletingReference)}>
              Annulla
            </Button>
            <Button type="button" variant="destructive" onClick={deleteSelectedBooking} disabled={Boolean(deletingReference)}>
              {deletingReference ? "Eliminazione…" : "Elimina"}
            </Button>
          </>
        )}
      />
      <Modal
        open={Boolean(qrReference)}
        title="Codice QR della prenotazione"
        description={qrReference}
        onClose={closeQrCode}
      >
        {qrReference && <div className="grid justify-items-center"><BookingQrCode reference={qrReference} size={280} /></div>}
      </Modal>
    </section>
  );
}
