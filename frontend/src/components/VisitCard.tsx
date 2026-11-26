import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { formatDateTime } from "@/lib/format-date";
import type { Visit } from "@/types/booking";

const visitImages: Record<string, string> = {
  "1": "/images/galleria-museo.webp",
  "2": "/images/sala-storica.jpg",
  "3": "/images/mostra-temporanea.jpg",
  "4": "/images/chiostro.jpg",
  "5": "/images/laboratorio.jpg",
  "6": "/images/galleria-serale.jpg",
};

/**
 * Show a visit. Mark the visit with a badge only when no places remain.
 *
 * @param props - The visit to show.
 * @returns The visit card.
 */
export function VisitCard({ visit }: { visit: Visit }) {
  const soldOut = visit.availablePlaces === 0;
  const titleId = `titolo-visita-${visit.id}`;
  const image = visitImages[visit.id] ?? visitImages["1"];

  return (
    <Card role="article" aria-labelledby={titleId} className="min-w-0 pt-0">
      <div className="relative aspect-[3/4] shrink-0 bg-background">
        <img src={image} alt="" loading="lazy" className="absolute inset-0 size-full object-cover" />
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
