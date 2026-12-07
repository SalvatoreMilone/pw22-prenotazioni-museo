import type { Booking, CreateBookingRequest, Visit } from "@/types/booking";
import { apiRoot, csrfHeaders } from "./http";

const maxInt32 = 2_147_483_647;
const maxVisitId = "9223372036854775807";
const uuidPattern = /^[a-f\d]{8}-[a-f\d]{4}-[a-f\d]{4}-[a-f\d]{4}-[a-f\d]{12}$/i;

export class ApiError extends Error {
  /**
   * Store the message and status of an unsuccessful HTTP response.
   *
   * @param message - The message for the user.
   * @param status - The status received from the server.
   */
  constructor(message: string, readonly status: number) {
    super(message);
  }
}

export class BookingOutcomeUnknown extends Error {}

/**
 * Get the future visit slots, including sold-out visits.
 *
 * @param signal - The signal that cancels the request.
 * @returns The visit slots from the server.
 * @throws An error if the request or the response fails.
 */
export async function listVisits(signal: AbortSignal): Promise<Visit[]> {
  const response = await fetch(`${apiRoot}/visits`, { signal });
  const data = await readResponse(response);
  if (!Array.isArray(data) || !data.every(isVisit)) {
    throw new Error("La risposta con le visite non è valida.");
  }
  return data;
}

/**
 * Get the local booking register.
 *
 * @param signal - The signal that cancels the request.
 * @returns The bookings from the server.
 * @throws An error if the request or the response fails.
 */
export async function listBookings(signal: AbortSignal): Promise<Booking[]> {
  const response = await fetch(`${apiRoot}/bookings`, { signal });
  const data = await readResponse(response);
  if (!Array.isArray(data) || !data.every(isBooking)) {
    throw new Error("La risposta con le prenotazioni non è valida.");
  }
  return data;
}

/**
 * Send one request to create a booking.
 *
 * @param booking - The selected visit, participant count and guest contacts.
 * @returns The confirmed booking from an HTTP 201 response.
 * @throws ApiError if the server rejects the request with a client error.
 * @throws BookingOutcomeUnknown if the server cannot confirm the result.
 */
export async function createBooking(booking: CreateBookingRequest): Promise<Booking> {
  const headers = await csrfHeaders();
  let response: Response;
  try {
    response = await fetch(`${apiRoot}/bookings`, {
      method: "POST",
      headers: { ...headers, "Content-Type": "application/json" },
      body: JSON.stringify(booking),
    });
  } catch {
    throw new BookingOutcomeUnknown();
  }

  let data: unknown;
  try {
    data = await readResponse(response);
  } catch (error) {
    if (error instanceof ApiError && error.status >= 400 && error.status < 500) throw error;
    throw new BookingOutcomeUnknown();
  }

  if (response.status !== 201 || !isBooking(data)) {
    throw new BookingOutcomeUnknown();
  }
  return data;
}

/**
 * Delete one booking from the local register.
 *
 * @param reference - The booking reference to delete.
 * @returns Nothing after the server confirms HTTP 204.
 * @throws ApiError if the server rejects the request with an HTTP error.
 * @throws Error if the network fails or the server returns an unexpected success status.
 */
export async function deleteBooking(reference: string): Promise<void> {
  const headers = await csrfHeaders();
  let response: Response;
  try {
    response = await fetch(`${apiRoot}/bookings/${encodeURIComponent(reference)}`, {
      method: "DELETE",
      headers,
    });
  } catch {
    throw new Error("La rete non ha confermato l'eliminazione. Aggiorna il registro prima di riprovare.");
  }

  if (!response.ok) {
    throw new ApiError(await readErrorMessage(response), response.status);
  }
  if (response.status !== 204) {
    throw new Error("Il server non ha confermato l'eliminazione. Aggiorna il registro prima di riprovare.");
  }
}

/**
 * Read JSON only from a successful response.
 *
 * @param response - The response from Fetch.
 * @returns The JSON value.
 * @throws ApiError if the server returns an unsuccessful status.
 * @throws Error if a successful response does not contain JSON.
 */
async function readResponse(response: Response): Promise<unknown> {
  if (!response.ok) {
    throw new ApiError(await readErrorMessage(response), response.status);
  }
  if (response.status === 204) {
    throw new Error("Il server ha inviato una risposta senza dati.");
  }
  return response.json();
}

/**
 * Read an error detail when the response contains Problem Details.
 *
 * @param response - The unsuccessful response.
 * @returns A message for the user.
 */
async function readErrorMessage(response: Response): Promise<string> {
  const fallback = "Il server non ha completato la richiesta.";
  try {
    const data: unknown = await response.json();
    if (data && typeof data === "object" && "detail" in data &&
        typeof data.detail === "string" && data.detail.length > 0) {
      return data.detail;
    }
  } catch {
    return fallback;
  }
  return fallback;
}

/**
 * Check the fields of a visit returned by the server.
 *
 * @param data - An item from the visit response.
 * @returns True when the item has the required visit fields.
 */
function isVisit(data: unknown): data is Visit {
  return Boolean(data && typeof data === "object" &&
    "id" in data && isVisitId(data.id) &&
    "title" in data && typeof data.title === "string" && data.title.length > 0 &&
    "description" in data && typeof data.description === "string" && data.description.trim().length > 0 &&
    "startsAt" in data && isUtcDate(data.startsAt) &&
    "availablePlaces" in data && (data.availablePlaces === 0 || isPositiveInt(data.availablePlaces)));
}

/**
 * Check the fields of a booking returned by the server.
 *
 * @param data - An item from the booking response.
 * @returns True when the item has the required booking fields.
 */
function isBooking(data: unknown): data is Booking {
  return Boolean(data && typeof data === "object" &&
    "reference" in data && typeof data.reference === "string" && uuidPattern.test(data.reference) &&
    "visitId" in data && isVisitId(data.visitId) &&
    "visitTitle" in data && typeof data.visitTitle === "string" && data.visitTitle.length > 0 &&
    "startsAt" in data && isUtcDate(data.startsAt) &&
    "participantCount" in data && isPositiveInt(data.participantCount) &&
    "createdAt" in data && isUtcDate(data.createdAt));
}

/**
 * Check the decimal form of a visit identifier.
 *
 * @param value - The identifier returned by the server.
 * @returns True when the identifier has the expected format.
 */
function isVisitId(value: unknown): value is string {
  return typeof value === "string" && /^[1-9][0-9]{0,18}$/.test(value) &&
    (value.length < maxVisitId.length || value <= maxVisitId);
}

/**
 * Check that the UTC date can be shown in the interface.
 *
 * @param value - The date returned by the server.
 * @returns True when the date is a valid UTC string.
 */
function isUtcDate(value: unknown): value is string {
  return typeof value === "string" && value.endsWith("Z") && Number.isFinite(Date.parse(value));
}

/**
 * Check for a positive integer in the API range.
 *
 * @param value - The number returned by the server.
 * @returns True when the number is valid.
 */
export function isPositiveInt(value: unknown): value is number {
  return typeof value === "number" && Number.isInteger(value) && value > 0 && value <= maxInt32;
}
