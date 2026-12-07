import { Select } from "@base-ui/react/select";
import { CheckIcon, ChevronDownIcon } from "lucide-react";

/**
 * Render a styled select trigger and popup using Base UI.
 * @param props - The select options and controlled value.
 * @returns The custom select control.
 */
export function CustomSelect({
  id,
  value,
  onValueChange,
  options,
  className = "",
  disabled = false,
  invalid = false,
  describedBy,
  placeholder = "Seleziona un’opzione",
}: {
  id: string;
  value: string;
  onValueChange: (value: string) => void;
  options: Array<{ value: string; label: string }>;
  className?: string;
  disabled?: boolean;
  invalid?: boolean;
  describedBy?: string;
  placeholder?: string;
}) {
  const selectedLabel = options.find((option) => option.value === value)?.label;
  /** Store the selected option when the value is not empty. */
  function selectValue(nextValue: string | null) {
    if (nextValue !== null) onValueChange(nextValue);
  }

  return (
    <Select.Root items={options} value={value || null} onValueChange={selectValue}>
      <Select.Trigger id={id} disabled={disabled} aria-invalid={invalid} aria-describedby={describedBy} className={`flex h-9 w-full items-center justify-between rounded-md border border-input bg-background px-3 text-sm outline-none focus-visible:ring-2 focus-visible:ring-ring disabled:opacity-50 aria-invalid:border-destructive aria-invalid:ring-2 aria-invalid:ring-destructive/20 ${className}`}>
        <Select.Value className="min-w-0 whitespace-normal text-left">{selectedLabel ?? placeholder}</Select.Value>
        <ChevronDownIcon aria-hidden="true" className="size-4 text-muted-foreground" />
      </Select.Trigger>
      <Select.Portal>
        <Select.Positioner alignItemWithTrigger={false} side="bottom" align="start" sideOffset={4} className="z-50 outline-none">
          <Select.Popup className="max-h-64 min-w-[var(--anchor-width)] overflow-y-auto rounded-md border bg-popover p-1 text-popover-foreground shadow-md">
            <Select.List>
              {options.map((option) => (
                <Select.Item key={option.value} value={option.value} className="flex cursor-pointer items-center justify-between rounded-sm px-2 py-2 text-sm outline-none data-[highlighted]:bg-accent data-[highlighted]:text-accent-foreground">
                  <Select.ItemText>{option.label}</Select.ItemText>
                  <Select.ItemIndicator><CheckIcon aria-hidden="true" className="size-4" /></Select.ItemIndicator>
                </Select.Item>
              ))}
            </Select.List>
          </Select.Popup>
        </Select.Positioner>
      </Select.Portal>
    </Select.Root>
  );
}
