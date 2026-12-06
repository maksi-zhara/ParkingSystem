import { CalendarClock, ClockPlus, Pencil, RefreshCw, XCircle } from "lucide-react";
import { useEffect, useState } from "react";
import { api, ApiClientError } from "../api/client";
import { StatusMessage } from "../components/StatusMessage";
import type { Reservation } from "../types";
import {
  formatDateTime,
  minimumReservationDateTimeLocal,
  reservationPeriodError,
  toDateTimeLocalValue,
  toOffsetDateTime
} from "../utils/date";
import { reservationStatusLabel } from "../utils/labels";

interface ReservationsPageProps {
  token: string;
  onUnauthorized: () => void;
}

type ReservationTab = "active" | "history";
type PeriodDialogMode = "move" | "extend";

interface PeriodDialogState {
  reservation: Reservation;
  mode: PeriodDialogMode;
}

export function ReservationsPage({ token, onUnauthorized }: ReservationsPageProps) {
  const [tab, setTab] = useState<ReservationTab>("active");
  const [active, setActive] = useState<Reservation[]>([]);
  const [history, setHistory] = useState<Reservation[]>([]);
  const [cancelId, setCancelId] = useState<string>();
  const [cancelReason, setCancelReason] = useState("");
  const [periodDialog, setPeriodDialog] = useState<PeriodDialogState>();
  const [periodStartsAt, setPeriodStartsAt] = useState("");
  const [periodEndsAt, setPeriodEndsAt] = useState("");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState<string>();
  const [messageTone, setMessageTone] = useState<"error" | "success">("error");

  async function loadReservations() {
    setLoading(true);
    setMessage(undefined);

    try {
      const [activeReservations, reservationHistory] = await Promise.all([
        api.activeReservations(token),
        api.reservationHistory(token)
      ]);
      setActive(activeReservations);
      setHistory(reservationHistory);
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadReservations();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token]);

  async function cancelReservation() {
    if (!cancelId) {
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      await api.cancelReservation(token, cancelId, cancelReason);
      setCancelId(undefined);
      setCancelReason("");
      setMessageTone("success");
      setMessage("Бронь отменена");
      await loadReservations();
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  function openPeriodDialog(reservation: Reservation, mode: PeriodDialogMode) {
    setPeriodDialog({ reservation, mode });
    setPeriodStartsAt(toDateTimeLocalValue(reservation.startsAt));
    setPeriodEndsAt(toDateTimeLocalValue(reservation.endsAt));
    setMessage(undefined);
  }

  function closePeriodDialog() {
    setPeriodDialog(undefined);
    setPeriodStartsAt("");
    setPeriodEndsAt("");
  }

  async function updateReservationPeriod() {
    if (!periodDialog) {
      return;
    }
    const periodError = reservationPeriodError(periodStartsAt, periodEndsAt, {
      unchangedPastStartsAt: toDateTimeLocalValue(periodDialog.reservation.startsAt)
    });
    if (periodError) {
      setMessageTone("error");
      setMessage(periodError);
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      await api.updateReservationPeriod(token, periodDialog.reservation.id, {
        startsAt: toOffsetDateTime(periodStartsAt),
        endsAt: toOffsetDateTime(periodEndsAt)
      });
      const successMessage = periodDialog.mode === "move" ? "Бронь перенесена" : "Бронь продлена";
      closePeriodDialog();
      setMessageTone("success");
      setMessage(successMessage);
      await loadReservations();
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  function handleError(error: unknown) {
    if (error instanceof ApiClientError && error.status === 401) {
      onUnauthorized();
      return;
    }

    setMessageTone("error");
    setMessage(error instanceof ApiClientError ? error.message : "Не удалось выполнить запрос");
  }

  const items = tab === "active" ? active : history;
  const minimumReservationDateTime = minimumReservationDateTimeLocal();
  const originalPeriodStartsAt = periodDialog ? toDateTimeLocalValue(periodDialog.reservation.startsAt) : "";
  const periodStartsAtMin =
    originalPeriodStartsAt && new Date(originalPeriodStartsAt) < new Date()
      ? originalPeriodStartsAt
      : minimumReservationDateTime;
  const currentPeriodError = periodDialog
    ? reservationPeriodError(periodStartsAt, periodEndsAt, { unchangedPastStartsAt: originalPeriodStartsAt })
    : undefined;

  return (
    <section className="page-stack">
      <header className="page-header">
        <div>
          <h1>Бронирования</h1>
          <p>{active.length} активных</p>
        </div>
        <button type="button" className="secondary-button" onClick={loadReservations} disabled={loading}>
          <RefreshCw size={16} />
          <span>Обновить</span>
        </button>
      </header>

      <StatusMessage message={message} tone={messageTone} />

      <div className="segmented-control segmented-control--compact" role="tablist" aria-label="Бронирования">
        <button
          type="button"
          className={tab === "active" ? "segment segment--active" : "segment"}
          onClick={() => setTab("active")}
        >
          <CalendarClock size={16} />
          <span>Активные</span>
        </button>
        <button
          type="button"
          className={tab === "history" ? "segment segment--active" : "segment"}
          onClick={() => setTab("history")}
        >
          <RefreshCw size={16} />
          <span>История</span>
        </button>
      </div>

      <section className="panel">
        <div className="reservation-table">
          <div className="table-header">
            <span>Парковка и место</span>
            <span>Автомобиль</span>
            <span>Период</span>
            <span>Статус</span>
            <span></span>
          </div>

          {items.map((reservation) => (
            <div key={reservation.id} className="table-row">
              <span className="reservation-place">
                <strong>{reservation.parkingLotName ?? reservation.parkingLotCode ?? "Парковка"}</strong>
                <small>
                  {reservation.parkingLevelCode} / {reservation.parkingSpotCode}
                </small>
              </span>
              <span>
                {reservation.vehicleLicensePlate}
                <small>
                  {[reservation.vehicleBrand, reservation.vehicleModel].filter(Boolean).join(" ")}
                </small>
              </span>
              <span>
                {formatDateTime(reservation.startsAt)} - {formatDateTime(reservation.endsAt)}
              </span>
              <span>
                <span className={`status-pill status-pill--${reservation.status.toLowerCase()}`}>
                  {reservationStatusLabel(reservation.status)}
                </span>
              </span>
              <span>
                {reservation.status === "RESERVED" && (
                  <span className="table-actions">
                    <button
                      type="button"
                      className="icon-button"
                      title="Перенести"
                      onClick={() => openPeriodDialog(reservation, "move")}
                    >
                      <Pencil size={16} />
                    </button>
                    <button
                      type="button"
                      className="icon-button"
                      title="Продлить"
                      onClick={() => openPeriodDialog(reservation, "extend")}
                    >
                      <ClockPlus size={16} />
                    </button>
                    <button
                      type="button"
                      className="icon-button icon-button--danger"
                      title="Отменить"
                      onClick={() => setCancelId(reservation.id)}
                    >
                      <XCircle size={16} />
                    </button>
                  </span>
                )}
              </span>
            </div>
          ))}

          {items.length === 0 && <div className="empty-state">Бронирований нет</div>}
        </div>
      </section>

      {cancelId && (
        <section className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal">
            <h2>Отмена брони</h2>
            <label>
              <span>Причина</span>
              <textarea
                value={cancelReason}
                onChange={(event) => setCancelReason(event.target.value)}
                maxLength={500}
                rows={4}
              />
            </label>
            <div className="modal-actions">
              <button type="button" className="secondary-button" onClick={() => setCancelId(undefined)}>
                Закрыть
              </button>
              <button type="button" className="danger-button" onClick={() => void cancelReservation()}>
                <XCircle size={16} />
                <span>Отменить</span>
              </button>
            </div>
          </div>
        </section>
      )}

      {periodDialog && (
        <section className="modal-backdrop" role="dialog" aria-modal="true">
          <div className="modal">
            <h2>{periodDialog.mode === "move" ? "Перенос брони" : "Продление брони"}</h2>
            <label>
              <span>Начало</span>
              <input
                type="datetime-local"
                value={periodStartsAt}
                min={periodStartsAtMin}
                aria-invalid={currentPeriodError ? "true" : "false"}
                onChange={(event) => setPeriodStartsAt(event.target.value)}
              />
            </label>
            <label>
              <span>Окончание</span>
              <input
                type="datetime-local"
                value={periodEndsAt}
                min={periodStartsAt || minimumReservationDateTime}
                aria-invalid={currentPeriodError ? "true" : "false"}
                onChange={(event) => setPeriodEndsAt(event.target.value)}
              />
              {currentPeriodError && <span className="field-error">{currentPeriodError}</span>}
            </label>
            <div className="modal-actions">
              <button type="button" className="secondary-button" onClick={closePeriodDialog}>
                Закрыть
              </button>
              <button type="button" className="primary-button" onClick={() => void updateReservationPeriod()} disabled={loading || Boolean(currentPeriodError)}>
                {periodDialog.mode === "move" ? <Pencil size={16} /> : <ClockPlus size={16} />}
                <span>{periodDialog.mode === "move" ? "Перенести" : "Продлить"}</span>
              </button>
            </div>
          </div>
        </section>
      )}
    </section>
  );
}
