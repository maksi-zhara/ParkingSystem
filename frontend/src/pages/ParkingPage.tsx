import { CalendarClock, CheckCircle2, Loader2, ParkingSquare, RefreshCw, Search, UserRound, XCircle } from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import { api, ApiClientError } from "../api/client";
import { BookingErrorDialog } from "../components/BookingErrorDialog";
import { StatusMessage } from "../components/StatusMessage";
import type {
  AdminParkingSpotReservationDetails,
  AdminUser,
  AvailabilityStatus,
  ParkingLayout,
  ParkingLayoutElement,
  ParkingLevel,
  ParkingLevelAvailability,
  ParkingLot,
  ParkingSpot,
  ParkingSpotAvailability,
  Vehicle
} from "../types";
import {
  defaultPeriod,
  formatDateTime,
  minimumReservationDateTimeLocal,
  reservationPeriodError,
  toOffsetDateTime
} from "../utils/date";
import { availabilityLabel, layoutElementTypeLabel } from "../utils/labels";

interface ParkingPageProps {
  token: string;
  isAdmin: boolean;
  onUnauthorized: () => void;
}

interface BookingErrorDialogState {
  title: string;
  message: string;
  tips: string[];
}

export function ParkingPage({ token, isAdmin, onUnauthorized }: ParkingPageProps) {
  const period = useMemo(defaultPeriod, []);
  const [parkingLots, setParkingLots] = useState<ParkingLot[]>([]);
  const [layout, setLayout] = useState<ParkingLayout>();
  const [selectedParkingLotId, setSelectedParkingLotId] = useState("");
  const [vehicles, setVehicles] = useState<Vehicle[]>([]);
  const [adminUsers, setAdminUsers] = useState<AdminUser[]>([]);
  const [adminSelectedUserId, setAdminSelectedUserId] = useState("");
  const [adminVehicles, setAdminVehicles] = useState<Vehicle[]>([]);
  const [adminSelectedVehicleId, setAdminSelectedVehicleId] = useState("");
  const [adminVehiclesLoading, setAdminVehiclesLoading] = useState(false);
  const [selectedLevelId, setSelectedLevelId] = useState("");
  const [selectedVehicleId, setSelectedVehicleId] = useState("");
  const [startsAt, setStartsAt] = useState(period.startsAt);
  const [endsAt, setEndsAt] = useState(period.endsAt);
  const [availability, setAvailability] = useState<ParkingLevelAvailability>();
  const [selectedSpotId, setSelectedSpotId] = useState("");
  const [spotReservationDetails, setSpotReservationDetails] = useState<AdminParkingSpotReservationDetails>();
  const [spotDetailsLoading, setSpotDetailsLoading] = useState(false);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState<string>();
  const [messageTone, setMessageTone] = useState<"error" | "success" | "info">("info");
  const [periodErrorVisible, setPeriodErrorVisible] = useState(false);
  const [bookingErrorDialog, setBookingErrorDialog] = useState<BookingErrorDialogState>();

  const selectedLevel = layout?.levels.find((level) => level.id === selectedLevelId);
  const selectedParkingLot = parkingLots.find((parkingLot) => parkingLot.id === selectedParkingLotId);
  const activeAdminVehicles = adminVehicles.filter((vehicle) => vehicle.active);
  const minimumReservationDateTime = minimumReservationDateTimeLocal();
  const currentPeriodError = reservationPeriodError(startsAt, endsAt);
  const visiblePeriodError = periodErrorVisible ? currentPeriodError : undefined;
  const mapSpots = availability?.parkingLevelId === selectedLevelId
    ? availability.spots
    : selectedLevel?.spots.map(toPendingSpot) ?? [];
  const selectedSpot = mapSpots.find((spot) => spot.id === selectedSpotId);

  async function loadInitialData() {
    setLoading(true);
    setMessage(undefined);

    try {
      const [parkingLotsResponse, vehiclesResponse, adminUsersResponse] = await Promise.all([
        api.availableParkingLots(token),
        api.vehicles(token),
        isAdmin ? api.adminUsers(token) : Promise.resolve([])
      ]);
      const activeVehicles = vehiclesResponse.filter((vehicle) => vehicle.active);
      const nextAdminUserId =
        adminUsersResponse.find((user) => user.id === adminSelectedUserId)?.id
        ?? adminUsersResponse[0]?.id
        ?? "";
      const nextParkingLot =
        parkingLotsResponse.find((parkingLot) => parkingLot.id === selectedParkingLotId)
        ?? parkingLotsResponse.find((parkingLot) => parkingLot.defaultLot)
        ?? parkingLotsResponse[0];

      setParkingLots(parkingLotsResponse);
      setVehicles(vehiclesResponse);
      setAdminUsers(adminUsersResponse);
      setAdminSelectedUserId(nextAdminUserId);
      setSelectedVehicleId((current) => current || activeVehicles[0]?.id || "");

      if (!nextParkingLot) {
        setSelectedParkingLotId("");
        setLayout(undefined);
        setSelectedLevelId("");
        setAvailability(undefined);
        setSelectedSpotId("");
        setMessageTone("info");
        setMessage("Администратор еще не предоставил доступ к парковкам");
        return;
      }

      setSelectedParkingLotId(nextParkingLot.id);
      await loadParkingLotLayout(nextParkingLot.id, selectedLevelId, false);
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadInitialData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token]);

  useEffect(() => {
    if (!isAdmin) {
      return;
    }
    if (!adminSelectedUserId) {
      setAdminVehicles([]);
      setAdminSelectedVehicleId("");
      return;
    }

    void loadAdminUserVehicles(adminSelectedUserId);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [adminSelectedUserId, isAdmin, token]);

  async function loadAdminUserVehicles(userId: string) {
    setAdminVehiclesLoading(true);

    try {
      const response = await api.adminUserVehicles(token, userId);
      const activeVehicles = response.filter((vehicle) => vehicle.active);

      setAdminVehicles(response);
      setAdminSelectedVehicleId((current) =>
        activeVehicles.some((vehicle) => vehicle.id === current)
          ? current
          : activeVehicles[0]?.id ?? ""
      );
    } catch (error) {
      handleError(error);
    } finally {
      setAdminVehiclesLoading(false);
    }
  }

  function resetParkingSelection() {
    setAvailability(undefined);
    setSelectedSpotId("");
    setSpotReservationDetails(undefined);
    setPeriodErrorVisible(false);
  }

  async function loadParkingLotLayout(
    parkingLotId: string,
    nextLevelId = selectedLevelId,
    manageLoading = true
  ) {
    if (!parkingLotId) {
      setLayout(undefined);
      setSelectedLevelId("");
      resetParkingSelection();
      return;
    }

    if (manageLoading) {
      setLoading(true);
      setMessage(undefined);
    }

    try {
      const response = await api.parkingLotLayout(token, parkingLotId);
      const activeLevels = response.levels.filter((level) => level.active);
      const nextLevel = activeLevels.find((level) => level.id === nextLevelId) ?? activeLevels[0];

      setLayout(response);
      setSelectedLevelId(nextLevel?.id ?? "");
      resetParkingSelection();
    } catch (error) {
      handleError(error);
    } finally {
      if (manageLoading) {
        setLoading(false);
      }
    }
  }

  async function chooseParkingLot(parkingLotId: string) {
    setSelectedParkingLotId(parkingLotId);
    await loadParkingLotLayout(parkingLotId, "");
  }

  async function checkAvailability() {
    if (!selectedParkingLotId || !selectedLevelId || (!isAdmin && !selectedVehicleId)) {
      showBookingError(isAdmin ? "Выберите парковку и уровень" : "Выберите парковку, уровень и автомобиль");
      return;
    }
    const periodError = reservationPeriodError(startsAt, endsAt);
    if (periodError) {
      setPeriodErrorVisible(true);
      showBookingError(periodError);
      return;
    }
    setPeriodErrorVisible(false);

    setLoading(true);
    setMessage(undefined);
    setSelectedSpotId("");
    setSpotReservationDetails(undefined);

    try {
      const response = await api.levelAvailability(
        token,
        selectedLevelId,
        selectedVehicleId || undefined,
        toOffsetDateTime(startsAt),
        toOffsetDateTime(endsAt)
      );
      setAvailability(response);
      setMessageTone("success");
      setMessage("Доступность обновлена");
    } catch (error) {
      handleBookingError(error);
    } finally {
      setLoading(false);
    }
  }

  async function createReservation() {
    if (!selectedSpot || selectedSpot.availabilityStatus !== "AVAILABLE") {
      return;
    }
    if (!selectedVehicleId) {
      showBookingError("Для бронирования выберите автомобиль");
      return;
    }
    const periodError = reservationPeriodError(startsAt, endsAt);
    if (periodError) {
      setPeriodErrorVisible(true);
      showBookingError(periodError);
      return;
    }
    setPeriodErrorVisible(false);

    setLoading(true);
    setMessage(undefined);

    try {
      await api.createReservation(token, {
        vehicleId: selectedVehicleId,
        parkingSpotId: selectedSpot.id,
        startsAt: toOffsetDateTime(startsAt),
        endsAt: toOffsetDateTime(endsAt)
      });
      setSelectedSpotId("");
      setMessageTone("success");
      setMessage(`Место ${selectedSpot.code} забронировано`);
      await checkAvailability();
    } catch (error) {
      handleBookingError(error);
    } finally {
      setLoading(false);
    }
  }

  async function loadSpotReservationDetails(parkingSpotId: string) {
    if (!isAdmin) {
      return;
    }

    const periodError = reservationPeriodError(startsAt, endsAt);
    if (periodError) {
      setPeriodErrorVisible(true);
      showBookingError(periodError);
      return;
    }
    setPeriodErrorVisible(false);

    setSpotDetailsLoading(true);
    setSpotReservationDetails(undefined);

    try {
      const response = await api.adminParkingSpotReservation(
        token,
        parkingSpotId,
        toOffsetDateTime(startsAt),
        toOffsetDateTime(endsAt)
      );
      setSpotReservationDetails(response);
    } catch (error) {
      handleBookingError(error);
    } finally {
      setSpotDetailsLoading(false);
    }
  }

  async function selectSpot(spot: ParkingSpotAvailability) {
    const selectable = spot.availabilityStatus === "AVAILABLE" || (isAdmin && spot.availabilityStatus !== "INACTIVE");

    if (!selectable) {
      return;
    }

    setSelectedSpotId(spot.id);
    if (isAdmin) {
      await loadSpotReservationDetails(spot.id);
    } else {
      setSpotReservationDetails(undefined);
    }
  }

  async function createAdminReservation() {
    if (
      !selectedSpot
      || selectedSpot.availabilityStatus === "OCCUPIED"
      || selectedSpot.availabilityStatus === "INACTIVE"
      || spotReservationDetails?.reservation
    ) {
      return;
    }
    if (!adminSelectedUserId || !adminSelectedVehicleId) {
      showBookingError("Выберите пользователя и автомобиль");
      return;
    }
    const periodError = reservationPeriodError(startsAt, endsAt);
    if (periodError) {
      setPeriodErrorVisible(true);
      showBookingError(periodError);
      return;
    }
    setPeriodErrorVisible(false);

    setLoading(true);
    setMessage(undefined);

    try {
      await api.adminCreateUserReservation(token, adminSelectedUserId, {
        vehicleId: adminSelectedVehicleId,
        parkingSpotId: selectedSpot.id,
        startsAt: toOffsetDateTime(startsAt),
        endsAt: toOffsetDateTime(endsAt)
      });
      const spotCode = selectedSpot.code;
      setSelectedSpotId("");
      setSpotReservationDetails(undefined);
      await checkAvailability();
      setMessageTone("success");
      setMessage(`Место ${spotCode} забронировано`);
    } catch (error) {
      handleBookingError(error);
    } finally {
      setLoading(false);
    }
  }

  async function cancelAdminReservation() {
    const reservation = spotReservationDetails?.reservation;
    if (!reservation) {
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      await api.adminCancelUserReservation(
        token,
        reservation.userId,
        reservation.reservationId,
        "Отменено администратором через схему парковки"
      );
      const spotCode = reservation.parkingSpotCode;
      setSelectedSpotId("");
      setSpotReservationDetails(undefined);
      await checkAvailability();
      setMessageTone("success");
      setMessage(`Бронь места ${spotCode} отменена`);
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

  function handleBookingError(error: unknown) {
    if (error instanceof ApiClientError && error.status === 401) {
      onUnauthorized();
      return;
    }

    showBookingError(error instanceof ApiClientError ? error.message : "Не удалось выполнить запрос");
  }

  function showBookingError(messageText: string) {
    const normalizedMessage = normalizeBookingErrorMessage(messageText);

    setMessageTone("error");
    setMessage(normalizedMessage);
    setBookingErrorDialog(createBookingErrorDialog(normalizedMessage));
  }

  function chooseLevel(levelId: string) {
    setSelectedLevelId(levelId);
    resetParkingSelection();
  }

  return (
    <section className="page-stack">
      <header className="page-header">
        <div>
          <h1>{layout?.parkingLotName ?? selectedParkingLot?.name ?? "Парковка"}</h1>
          <p>{layout?.address ?? selectedParkingLot?.address ?? "Доступ к парковкам выдает администратор"}</p>
        </div>
        <button type="button" className="secondary-button" onClick={loadInitialData} disabled={loading}>
          <RefreshCw size={16} />
          <span>Обновить</span>
        </button>
      </header>

      <StatusMessage message={message} tone={messageTone} />

      {bookingErrorDialog && (
        <BookingErrorDialog
          title={bookingErrorDialog.title}
          message={bookingErrorDialog.message}
          tips={bookingErrorDialog.tips}
          onClose={() => setBookingErrorDialog(undefined)}
        />
      )}

      <section className="toolbar-panel">
        <label>
          <span>Парковка</span>
          <select
            value={selectedParkingLotId}
            onChange={(event) => void chooseParkingLot(event.target.value)}
            disabled={parkingLots.length === 0 || loading}
          >
            <option value="">Не выбрана</option>
            {parkingLots.map((parkingLot) => (
              <option key={parkingLot.id} value={parkingLot.id}>
                {parkingLot.code} · {parkingLot.name}
              </option>
            ))}
          </select>
        </label>

        <label>
          <span>{isAdmin ? "Автомобиль для проверки" : "Автомобиль"}</span>
          <select
            value={selectedVehicleId}
            onChange={(event) => {
              setSelectedVehicleId(event.target.value);
              resetParkingSelection();
            }}
          >
            <option value="">{isAdmin ? "Без автомобиля: только доступность" : "Не выбран"}</option>
            {vehicles.filter((vehicle) => vehicle.active).map((vehicle) => (
              <option key={vehicle.id} value={vehicle.id}>
                {vehicle.licensePlate}
              </option>
            ))}
          </select>
        </label>

        <label>
          <span>Начало</span>
          <input
            type="datetime-local"
            value={startsAt}
            min={minimumReservationDateTime}
            aria-invalid={visiblePeriodError ? "true" : "false"}
            onChange={(event) => {
              setStartsAt(event.target.value);
              resetParkingSelection();
            }}
          />
        </label>

        <label>
          <span>Окончание</span>
          <input
            type="datetime-local"
            value={endsAt}
            min={startsAt || minimumReservationDateTime}
            aria-invalid={visiblePeriodError ? "true" : "false"}
            onChange={(event) => {
              setEndsAt(event.target.value);
              resetParkingSelection();
            }}
          />
          {visiblePeriodError && <span className="field-error">{visiblePeriodError}</span>}
        </label>

        <button type="button" className="primary-button" onClick={() => void checkAvailability()} disabled={loading}>
          {loading ? <Loader2 size={18} className="spin" /> : <Search size={18} />}
          <span>Проверить</span>
        </button>
      </section>

      {layout && (
        <div className="level-tabs" role="tablist" aria-label="Уровни парковки">
          {layout.levels.map((level) => (
            <button
              key={level.id}
              type="button"
              className={selectedLevelId === level.id ? "level-tab level-tab--active" : "level-tab"}
              onClick={() => chooseLevel(level.id)}
              disabled={!level.active}
            >
              {level.name}
            </button>
          ))}
        </div>
      )}

      <div className="parking-layout-grid">
        <section className="parking-map-panel">
          {selectedLevel ? (
            <ParkingMap
              level={selectedLevel}
              spots={mapSpots}
              elements={selectedLevel.elements ?? []}
              selectedSpotId={selectedSpotId}
              canSelectSpot={(spot) => spot.availabilityStatus === "AVAILABLE" || (isAdmin && spot.availabilityStatus !== "INACTIVE")}
              onSpotSelect={(spot) => void selectSpot(spot)}
            />
          ) : (
            <div className="empty-state">
              {parkingLots.length === 0 ? "Нет доступных парковок" : "Уровень парковки не выбран"}
            </div>
          )}
        </section>

        <aside className="panel">
          <div className="panel-title">
            <ParkingSquare size={18} />
            <h2>Выбранное место</h2>
          </div>

          {selectedSpot ? (
            <div className="spot-summary">
              <strong>{selectedSpot.code}</strong>
              <span>{availabilityLabel(selectedSpot.availabilityStatus)}</span>
              <small>
                {selectedSpot.widthMeters} x {selectedSpot.lengthMeters} м
              </small>
              {selectedSpot.reason && <small>{selectedSpot.reason}</small>}
              {isAdmin ? (
                <div className="spot-admin-card">
                  {spotDetailsLoading && <span className="muted-text">Загрузка данных брони...</span>}

                  {spotReservationDetails?.reservation ? (
                    <>
                      <div className="panel-title">
                        <CalendarClock size={18} />
                        <h3>Текущая бронь</h3>
                      </div>
                      <dl className="details-list">
                        <div>
                          <dt>Пользователь</dt>
                          <dd>{spotReservationDetails.reservation.userFullName}</dd>
                          <small>{spotReservationDetails.reservation.userEmail}</small>
                        </div>
                        <div>
                          <dt>Автомобиль</dt>
                          <dd>{spotReservationDetails.reservation.vehicleLicensePlate}</dd>
                        </div>
                        <div>
                          <dt>Период</dt>
                          <dd>
                            {formatDateTime(spotReservationDetails.reservation.startsAt)} -{" "}
                            {formatDateTime(spotReservationDetails.reservation.endsAt)}
                          </dd>
                        </div>
                      </dl>
                      <button
                        type="button"
                        className="danger-button"
                        onClick={() => void cancelAdminReservation()}
                        disabled={loading || spotDetailsLoading}
                      >
                        <XCircle size={18} />
                        <span>Отменить бронь</span>
                      </button>
                    </>
                  ) : (
                    <>
                      <div className="panel-title">
                        <UserRound size={18} />
                        <h3>Бронь за пользователя</h3>
                      </div>
                      <label>
                        <span>Пользователь</span>
                        <select
                          value={adminSelectedUserId}
                          onChange={(event) => {
                            setAdminSelectedUserId(event.target.value);
                            setAdminVehicles([]);
                            setAdminSelectedVehicleId("");
                          }}
                          disabled={adminUsers.length === 0 || loading}
                        >
                          <option value="">Не выбран</option>
                          {adminUsers.map((user) => (
                            <option key={user.id} value={user.id}>
                              {user.fullName} · {user.email}
                            </option>
                          ))}
                        </select>
                      </label>
                      <label>
                        <span>Автомобиль пользователя</span>
                        <select
                          value={adminSelectedVehicleId}
                          onChange={(event) => setAdminSelectedVehicleId(event.target.value)}
                          disabled={!adminSelectedUserId || adminVehiclesLoading || loading}
                        >
                          <option value="">Не выбран</option>
                          {activeAdminVehicles.map((vehicle) => (
                            <option key={vehicle.id} value={vehicle.id}>
                              {vehicle.licensePlate}
                            </option>
                          ))}
                        </select>
                      </label>
                      <button
                        type="button"
                        className="primary-button"
                        onClick={() => void createAdminReservation()}
                        disabled={
                          loading
                          || spotDetailsLoading
                          || selectedSpot.availabilityStatus === "OCCUPIED"
                          || selectedSpot.availabilityStatus === "INACTIVE"
                          || !adminSelectedUserId
                          || !adminSelectedVehicleId
                        }
                      >
                        <CheckCircle2 size={18} />
                        <span>Забронировать на пользователя</span>
                      </button>
                    </>
                  )}
                </div>
              ) : (
                <button
                  type="button"
                  className="primary-button"
                  onClick={() => void createReservation()}
                  disabled={loading || selectedSpot.availabilityStatus !== "AVAILABLE" || !selectedVehicleId}
                >
                  <CheckCircle2 size={18} />
                  <span>{selectedVehicleId ? "Забронировать" : "Выберите автомобиль"}</span>
                </button>
              )}
            </div>
          ) : (
            <div className="empty-state">
              {parkingLots.length === 0 ? "Доступ к парковкам не назначен" : "Место не выбрано"}
            </div>
          )}

          <div className="legend">
            {(["AVAILABLE", "OCCUPIED", "DOES_NOT_FIT", "INACTIVE"] as AvailabilityStatus[]).map((status) => (
              <span key={status}>
                <i className={`legend-dot legend-dot--${status.toLowerCase()}`} />
                {availabilityLabel(status)}
              </span>
            ))}
          </div>
        </aside>
      </div>
    </section>
  );
}

interface ParkingMapProps {
  level: ParkingLevel;
  spots: ParkingSpotAvailability[];
  elements: ParkingLayoutElement[];
  selectedSpotId: string;
  canSelectSpot: (spot: ParkingSpotAvailability) => boolean;
  onSpotSelect: (spot: ParkingSpotAvailability) => void;
}

function ParkingMap({ level, spots, elements, selectedSpotId, canSelectSpot, onSpotSelect }: ParkingMapProps) {
  const schemeWidth = Number(level.schemeWidth) || 1;
  const schemeHeight = Number(level.schemeHeight) || 1;

  return (
    <div
      className="parking-map"
      style={{ aspectRatio: `${schemeWidth} / ${schemeHeight}` }}
      aria-label={`Схема уровня ${level.name}`}
    >
      {level.backgroundImageUrl && <img src={level.backgroundImageUrl} alt="" className="parking-map__background" />}
      {elements.map((element) => {
        const left = (Number(element.x) / schemeWidth) * 100;
        const top = (Number(element.y) / schemeHeight) * 100;
        const width = (Number(element.displayWidth) / schemeWidth) * 100;
        const height = (Number(element.displayHeight) / schemeHeight) * 100;
        const label = element.label || layoutElementTypeLabel(element.elementType);

        return (
          <div
            key={element.id}
            title={label}
            className={`layout-element layout-element--${element.elementType.toLowerCase()}`}
            style={{
              left: `${left}%`,
              top: `${top}%`,
              width: `max(${width}%, 24px)`,
              height: `max(${height}%, 20px)`,
              transform: `translate(-50%, -50%) rotate(${element.rotationDeg}deg)`
            }}
          >
            <span>{label}</span>
          </div>
        );
      })}
      {spots.map((spot) => {
        const left = (Number(spot.x) / schemeWidth) * 100;
        const top = (Number(spot.y) / schemeHeight) * 100;
        const width = (Number(spot.displayWidth) / schemeWidth) * 100;
        const height = (Number(spot.displayHeight) / schemeHeight) * 100;
        const selected = selectedSpotId === spot.id;
        const selectable = canSelectSpot(spot);

        return (
          <button
            key={spot.id}
            type="button"
            title={`${spot.code}: ${availabilityLabel(spot.availabilityStatus)}`}
            className={`parking-spot parking-spot--${spot.availabilityStatus.toLowerCase()} ${
              selected ? "parking-spot--selected" : ""
            }`}
            style={{
              left: `${left}%`,
              top: `${top}%`,
              width: `max(${width}%, 18px)`,
              height: `max(${height}%, 32px)`,
              transform: `translate(-50%, -50%) rotate(${spot.rotationDeg}deg)`
            }}
            onClick={() => onSpotSelect(spot)}
            disabled={!selectable}
          >
            <span>{spot.code}</span>
          </button>
        );
      })}
    </div>
  );
}

function toPendingSpot(spot: ParkingSpot): ParkingSpotAvailability {
  return {
    ...spot,
    availabilityStatus: spot.active ? "AVAILABLE" : "INACTIVE",
    reason: spot.active ? undefined : "Место отключено"
  };
}

function normalizeBookingErrorMessage(message: string): string {
  const lowerMessage = message.toLowerCase();

  if (lowerMessage.includes("occupied") || lowerMessage.includes("уже занят") || lowerMessage.includes("занято")) {
    return "Парковочное место уже занято на выбранный период";
  }

  if (lowerMessage.includes("working hours") || lowerMessage.includes("рабоч")) {
    return "Период бронирования должен быть внутри рабочих часов парковки";
  }

  if (lowerMessage.includes("does not fit") || lowerMessage.includes("не подходит") || lowerMessage.includes("габарит")) {
    return "Выбранное место не подходит под габариты автомобиля";
  }

  return message;
}

function createBookingErrorDialog(message: string): BookingErrorDialogState {
  const lowerMessage = message.toLowerCase();

  if (lowerMessage.includes("занято")) {
    return {
      title: "Место уже занято",
      message,
      tips: [
        "Нажмите «Проверить», чтобы обновить занятость мест на выбранный период.",
        "Выберите другое свободное место или измените время начала и окончания.",
        "Если бронь нужна срочно, попробуйте сократить период бронирования."
      ]
    };
  }

  if (lowerMessage.includes("рабоч")) {
    return {
      title: "Проверьте рабочие часы",
      message,
      tips: [
        "Выберите интервал внутри рабочего времени парковки.",
        "Проверьте не только начало, но и окончание брони.",
        "Если нужен другой график, обратитесь к администратору парковки."
      ]
    };
  }

  if (lowerMessage.includes("раньше окончания")) {
    return {
      title: "Проверьте время бронирования",
      message,
      tips: [
        "Сначала выберите время начала, затем поставьте окончание позже него.",
        "Если бронирование нужно перенести, измените оба поля периода.",
        "После исправления нажмите «Проверить», чтобы обновить схему."
      ]
    };
  }

  if (lowerMessage.includes("уже прошло") || lowerMessage.includes("текущего времени")) {
    return {
      title: "Выберите будущее время",
      message,
      tips: [
        "Поставьте начало бронирования позже текущего времени.",
        "Проверьте дату: иногда поле остается на вчерашнем или прошедшем дне.",
        "После изменения периода нажмите «Проверить» еще раз."
      ]
    };
  }

  if (lowerMessage.includes("парковку") || lowerMessage.includes("уровень")) {
    return {
      title: "Не все данные выбраны",
      message,
      tips: [
        "Проверьте, что выбрана парковка и уровень.",
        "Если парковок нет в списке, доступ должен выдать администратор.",
        "После выбора парковки нажмите «Проверить», чтобы увидеть свободные места."
      ]
    };
  }

  if (lowerMessage.includes("пользовател")) {
    return {
      title: "Выберите пользователя",
      message,
      tips: [
        "Выберите пользователя, за которого оформляется бронь.",
        "Затем выберите один из его активных автомобилей.",
        "Если автомобиля нет, добавьте его в карточке пользователя."
      ]
    };
  }

  if (lowerMessage.includes("автомобиль")) {
    return {
      title: "Выберите автомобиль",
      message,
      tips: [
        "Выберите автомобиль из списка перед проверкой или бронированием.",
        "Если списка нет, сначала добавьте автомобиль в разделе «Автомобили».",
        "Для бронирования система должна знать габариты машины."
      ]
    };
  }

  if (lowerMessage.includes("габариты")) {
    return {
      title: "Место не подходит автомобилю",
      message,
      tips: [
        "Выберите место большего размера на схеме парковки.",
        "Проверьте габариты автомобиля в разделе «Автомобили».",
        "После изменения автомобиля или места снова нажмите «Проверить»."
      ]
    };
  }

  return {
    title: "Бронирование не получилось",
    message,
    tips: [
      "Проверьте выбранные парковку, уровень, автомобиль, место и период.",
      "Нажмите «Проверить», чтобы обновить состояние схемы.",
      "Если ошибка повторяется, попробуйте выбрать другое время или место."
    ]
  };
}
