import { useEffect, useId, useRef } from "react";
import type { MouseEvent, ReactNode } from "react";
import { XIcon } from "lucide-react";
import { Button } from "@/components/ui/button";

interface ModalProps {
  open: boolean;
  title: string;
  description?: string;
  onClose: () => void;
  children?: ReactNode;
  actions?: ReactNode;
}

/**
 * Show content in a native modal dialog that the user can close.
 *
 * The browser keeps focus inside the dialog and closes it with the Escape key.
 * A click on the backdrop also closes it.
 *
 * @param props - The open state, title, optional description, content, actions and close action.
 * @returns The dialog element. It is hidden while `open` is false.
 */
export function Modal({ open, title, description, onClose, children, actions }: ModalProps) {
  const dialog = useRef<HTMLDialogElement>(null);
  const titleId = useId();

  /** Keep the native dialog state equal to the `open` property. */
  useEffect(function syncDialog() {
    const element = dialog.current;
    if (!element) return;
    if (open && !element.open) element.showModal();
    if (!open && element.open) element.close();
  }, [open]);

  /**
   * Close the dialog when the user clicks the backdrop.
   *
   * @param event - The click on the dialog element or its content.
   */
  function closeFromBackdrop(event: MouseEvent<HTMLDialogElement>) {
    if (event.target === event.currentTarget) onClose();
  }

  return (
    <dialog
      ref={dialog}
      aria-labelledby={titleId}
      onClose={onClose}
      onClick={closeFromBackdrop}
      className="m-auto max-h-[calc(100dvh-2rem)] w-[calc(100%-2rem)] max-w-md overflow-y-auto rounded-xl border bg-background p-0 text-foreground shadow-lg backdrop:bg-black/60"
    >
      <div className="grid gap-4 p-5">
        <div className="flex items-start justify-between gap-4">
          <div className="grid gap-1">
            <h2 id={titleId} className="text-lg font-semibold leading-tight">{title}</h2>
            {description && <p className="text-sm text-muted-foreground">{description}</p>}
          </div>
          <Button type="button" variant="ghost" size="icon-sm" onClick={onClose} aria-label="Chiudi">
            <XIcon aria-hidden="true" />
          </Button>
        </div>
        {children}
        {actions && <div className="flex flex-wrap justify-end gap-2">{actions}</div>}
      </div>
    </dialog>
  );
}
