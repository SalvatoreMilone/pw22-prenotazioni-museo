const italianDateTime = new Intl.DateTimeFormat("it-IT", {
  dateStyle: "medium",
  timeStyle: "short",
  timeZone: "Europe/Rome",
});

/**
 * Format a UTC date in the local time zone of the museum.
 *
 * @param utcDate - A date string received from the API.
 * @returns The date and time in Italian.
 */
export function formatDateTime(utcDate: string): string {
  return italianDateTime.format(new Date(utcDate));
}
