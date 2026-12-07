import { AlertTriangle, X } from "lucide-react";
import { useEffect, useRef } from "react";

interface BookingErrorDialogProps {
  title: string;
  message: string;
  tips: string[];
  onClose: () => void;
}

export function BookingErrorDialog({ title, message, tips, onClose }: BookingErrorDialogProps) {
  const closeButtonRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    closeButtonRef.current?.focus();

    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        onClose();
      }
    }

    window.addEventListener("keydown", handleKeyDown);

    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [onClose]);

  return (
    <section className="modal-backdrop booking-error-backdrop">
      <div
        className="modal booking-error-dialog"
        role="alertdialog"
        aria-modal="true"
        aria-labelledby="booking-error-title"
        aria-describedby="booking-error-description"
      >
        <button
          ref={closeButtonRef}
          type="button"
          className="icon-button booking-error-dialog__close"
          aria-label="Закрыть окно с ошибкой"
          onClick={onClose}
        >
          <X size={18} />
        </button>
        <div className="booking-error-dialog__header">
          <span className="booking-error-dialog__icon">
            <AlertTriangle size={26} />
          </span>
          <div>
            <h2 id="booking-error-title">{title}</h2>
            <p id="booking-error-description">{message}</p>
          </div>
        </div>
        {tips.length > 0 && (
          <div className="booking-error-dialog__tips">
            <strong>Как избежать ошибки</strong>
            <ul>
              {tips.map((tip) => (
                <li key={tip}>{tip}</li>
              ))}
            </ul>
          </div>
        )}
        <div className="modal-actions">
          <button type="button" className="primary-button" onClick={onClose}>
            Понятно, закрыть
          </button>
        </div>
      </div>
    </section>
  );
}
