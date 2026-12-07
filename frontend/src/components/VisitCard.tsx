import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { formatDateTime } from "@/lib/format-date";
import type { Visit } from "@/types/booking";

/**
 * Show a visit. Mark the visit with a badge only when no places remain.
 *
 * @param props - The visit to show.
 * @returns The visit card.
 */
export function VisitCard({ visit }: { visit: Visit }) {
  const soldOut = visit.availablePlaces === 0;
  const titleId = `titolo-visita-${visit.id}`;

  return (
    <Card role="article" aria-labelledby={titleId} className="min-w-0 pt-0">
      <div className="visit-art relative aspect-[4/3] shrink-0">
        <div className="visit-geometry" aria-hidden="true" />
        {soldOut && (
          <span className="absolute right-3 top-3 rounded-full bg-background px-2.5 py-0.5 text-xs font-medium text-foreground shadow-sm">
            Esaurita
          </span>
        )}
      </div>
      <CardHeader>
        <CardTitle>
          <h3 id={titleId} className="max-w-full break-words text-2xl font-semibold leading-tight">{visit.title}</h3>
        </CardTitle>
      </CardHeader>
      <CardContent className="grid gap-2">
        <time dateTime={visit.startsAt} className="font-medium">{formatDateTime(visit.startsAt)}</time>
        <CardDescription className="break-words">{visit.description}</CardDescription>
      </CardContent>
    </Card>
  );
}
