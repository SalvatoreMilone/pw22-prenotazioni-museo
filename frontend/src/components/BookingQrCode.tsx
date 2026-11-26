import { QRCodeSVG } from "qrcode.react";

/**
 * Show a scannable code for the booking reference.
 *
 * @param props - The saved booking reference and optional size in pixels.
 * @returns The QR code without guest contact data.
 */
export function BookingQrCode({ reference, size = 112 }: { reference: string; size?: number }) {
  return (
    <QRCodeSVG
      value={reference}
      size={size}
      marginSize={4}
      fgColor="#000000"
      bgColor="#ffffff"
      title="Codice QR della prenotazione"
      className="h-auto max-w-full rounded border"
    />
  );
}
