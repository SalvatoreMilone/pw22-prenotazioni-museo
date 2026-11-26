import { Combobox } from "@base-ui/react/combobox";
import { CheckIcon, XIcon } from "lucide-react";

/**
 * Render a searchable multi-select for visit titles.
 * @param props - Visit titles and their selected values.
 * @returns The visit filter combobox.
 */
export function VisitMultiCombobox({
  id,
  options,
  value,
  onValueChange,
}: {
  id: string;
  options: string[];
  value: string[];
  onValueChange: (value: string[]) => void;
}) {
  return (
    <Combobox.Root<string, true> multiple items={options} value={value} onValueChange={onValueChange} autoHighlight>
      <Combobox.Chips className="flex min-h-9 flex-wrap items-center gap-1 rounded-md border border-input bg-background px-2 py-1 focus-within:ring-2 focus-within:ring-ring">
        {value.map((title) => (
          <Combobox.Chip key={title} className="inline-flex items-center gap-1 rounded bg-secondary px-2 py-0.5 text-xs">
            {title}
            <Combobox.ChipRemove aria-label={`Rimuovi ${title}`}><XIcon aria-hidden="true" className="size-3" /></Combobox.ChipRemove>
          </Combobox.Chip>
        ))}
        <Combobox.Input id={id} aria-label="Cerca tipologie di visita" placeholder={value.length === 0 ? "Tutte le visite" : "Cerca una visita"} className="min-w-28 flex-1 bg-background py-1 text-sm outline-none placeholder:text-muted-foreground" />
      </Combobox.Chips>
      <Combobox.Portal>
        <Combobox.Positioner className="z-50 outline-none">
          <Combobox.Popup className="max-h-64 min-w-[var(--anchor-width)] overflow-y-auto rounded-md border bg-popover p-1 text-popover-foreground shadow-md">
            <Combobox.List>
              {(title: string) => (
                <Combobox.Item key={title} value={title} className="flex cursor-pointer items-center justify-between rounded-sm px-2 py-2 text-sm outline-none data-[highlighted]:bg-accent data-[highlighted]:text-accent-foreground">
                  {title}
                  <Combobox.ItemIndicator><CheckIcon aria-hidden="true" className="size-4" /></Combobox.ItemIndicator>
                </Combobox.Item>
              )}
            </Combobox.List>
            <Combobox.Empty className="px-2 py-2 text-sm text-muted-foreground">Nessuna visita trovata</Combobox.Empty>
          </Combobox.Popup>
        </Combobox.Positioner>
      </Combobox.Portal>
    </Combobox.Root>
  );
}
