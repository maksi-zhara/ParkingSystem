import {
  CalendarClock,
  CarFront,
  ClockPlus,
  KeyRound,
  Pencil,
  Plus,
  RefreshCw,
  Search,
  Trash2,
  UserRound,
  XCircle
} from "lucide-react";
import { FormEvent, useEffect, useMemo, useState } from "react";
import { api, ApiClientError } from "../api/client";
import { StatusMessage } from "../components/StatusMessage";
import type { AdminUser, ParkingLayout, ParkingLot, Reservation, Vehicle, VehicleRequest } from "../types";
import {
  defaultPeriod,
  formatDateTime,
  minimumReservationDateTimeLocal,
  reservationPeriodError,
  toDateTimeLocalValue,
  toOffsetDateTime
} from "../utils/date";
import { reservationStatusLabel, roleLabel } from "../utils/labels";
import {
  normalizeRussianLicensePlate,
  validatePositiveDimension,
  validateRussianLicensePlate
} from "../utils/validation";

interface AdminUsersPageProps {
  token: string;
  onUnauthorized: () => void;
}

type AdminUserTab = "access" | "vehicles" | "reservations";
type VehicleMode = "create" | "edit";
type ReservationTab = "active" | "history";
type PeriodDialogMode = "move" | "extend";

interface PeriodDialogState {
  reservation: Reservation;
  mode: PeriodDialogMode;
}

interface ReservationForm {
  vehicleId: string;
  parkingLotId: string;
  parkingLevelId: string;
  parkingSpotId: string;
  startsAt: string;
  endsAt: string;
}

const emptyVehicleForm: VehicleRequest = {
  licensePlate: "",
  widthMeters: 1.8,
  lengthMeters: 4.4,
  heightMeters: 1.5
};

function createReservationForm(parkingLotId = "", vehicleId = ""): ReservationForm {
  const period = defaultPeriod();

  return {
    vehicleId,
    parkingLotId,
    parkingLevelId: "",
    parkingSpotId: "",
    startsAt: period.startsAt,
    endsAt: period.endsAt
  };
}

export function AdminUsersPage({ token, onUnauthorized }: AdminUsersPageProps) {
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [parkingLots, setParkingLots] = useState<ParkingLot[]>([]);
  const [selectedUserId, setSelectedUserId] = useState("");
  const [query, setQuery] = useState("");
  const [tab, setTab] = useState<AdminUserTab>("access");
  const [accessDraftIds, setAccessDraftIds] = useState<string[]>([]);
  const [vehicles, setVehicles] = useState<Vehicle[]>([]);
  const [vehicleMode, setVehicleMode] = useState<VehicleMode>("create");
  const [editingVehicleId, setEditingVehicleId] = useState("");
  const [vehicleForm, setVehicleForm] = useState<VehicleRequest>(emptyVehicleForm);
  const [reservationTab, setReservationTab] = useState<ReservationTab>("active");
  const [activeReservations, setActiveReservations] = useState<Reservation[]>([]);
  const [reservationHistory, setReservationHistory] = useState<Reservation[]>([]);
  const [reservationLayout, setReservationLayout] = useState<ParkingLayout>();
  const [reservationForm, setReservationForm] = useState<ReservationForm>(() => createReservationForm());
  const [cancelId, setCancelId] = useState<string>();
  const [cancelReason, setCancelReason] = useState("");
  const [periodDialog, setPeriodDialog] = useState<PeriodDialogState>();
  const [periodStartsAt, setPeriodStartsAt] = useState("");
  const [periodEndsAt, setPeriodEndsAt] = useState("");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState<string>();
  const [messageTone, setMessageTone] = useState<"error" | "success">("error");

  const selectedUser = users.find((user) => user.id === selectedUserId);
  const filteredUsers = useMemo(() => {
    const normalizedQuery = query.trim().toLowerCase();

    if (!normalizedQuery) {
      return users;
    }

    return users.filter((user) =>
      [user.fullName, user.email, user.roles.map(roleLabel).join(" ")]
        .join(" ")
        .toLowerCase()
        .includes(normalizedQuery)
    );
  }, [query, users]);

  const activeVehicles = vehicles.filter((vehicle) => vehicle.active);
  const reservationLevels = reservationLayout?.levels.filter((level) => level.active) ?? [];
  const selectedReservationLevel = reservationLevels.find((level) => level.id === reservationForm.parkingLevelId);
  const reservationSpots = selectedReservationLevel?.spots.filter((spot) => spot.active) ?? [];
  const visibleReservations = reservationTab === "active" ? activeReservations : reservationHistory;
  const licensePlateError = vehicleForm.licensePlate
    ? validateRussianLicensePlate(vehicleForm.licensePlate)
    : undefined;
  const widthError = validatePositiveDimension(vehicleForm.widthMeters, "Ширина");
  const lengthError = validatePositiveDimension(vehicleForm.lengthMeters, "Длина");
  const heightError =
    vehicleForm.heightMeters === undefined ? undefined : validatePositiveDimension(vehicleForm.heightMeters, "Высота");
  const isVehicleFormValid =
    validateRussianLicensePlate(vehicleForm.licensePlate) === undefined
    && widthError === undefined
    && lengthError === undefined
    && heightError === undefined;
  const minimumReservationDateTime = minimumReservationDateTimeLocal();
  const reservationFormPeriodError = reservationPeriodError(reservationForm.startsAt, reservationForm.endsAt);
  const originalPeriodStartsAt = periodDialog ? toDateTimeLocalValue(periodDialog.reservation.startsAt) : "";
  const periodStartsAtMin =
    originalPeriodStartsAt && new Date(originalPeriodStartsAt) < new Date()
      ? originalPeriodStartsAt
      : minimumReservationDateTime;
  const periodDialogError = periodDialog
    ? reservationPeriodError(periodStartsAt, periodEndsAt, { unchangedPastStartsAt: originalPeriodStartsAt })
    : undefined;

  useEffect(() => {
    void loadInitialData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token]);

  useEffect(() => {
    if (!selectedUser) {
      setAccessDraftIds([]);
      setVehicles([]);
      setActiveReservations([]);
      setReservationHistory([]);
      return;
    }

    setAccessDraftIds(selectedUser.parkingLotIds);
    setVehicleMode("create");
    setEditingVehicleId("");
    setVehicleForm(emptyVehicleForm);
    void loadSelectedUserData(selectedUser.id);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [selectedUser?.id]);

  useEffect(() => {
    if (!reservationForm.parkingLotId) {
      setReservationLayout(undefined);
      return;
    }

    void loadReservationLayout(reservationForm.parkingLotId);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [reservationForm.parkingLotId]);

  async function loadInitialData() {
    setLoading(true);
    setMessage(undefined);

    try {
      const [usersResponse, parkingLotsResponse] = await Promise.all([
        api.adminUsers(token),
        api.adminParkingLots(token)
      ]);
      const nextUserId = usersResponse.find((user) => user.id === selectedUserId)?.id ?? usersResponse[0]?.id ?? "";
      const nextParkingLotId =
        parkingLotsResponse.find((lot) => lot.defaultLot)?.id ?? parkingLotsResponse[0]?.id ?? "";

      setUsers(usersResponse);
      setParkingLots(parkingLotsResponse);
      setSelectedUserId(nextUserId);
      setReservationForm((current) => ({
        ...current,
        parkingLotId: current.parkingLotId || nextParkingLotId
      }));
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  async function loadSelectedUserData(userId = selectedUserId) {
    if (!userId) {
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      const [vehiclesResponse, activeResponse, historyResponse] = await Promise.all([
        api.adminUserVehicles(token, userId),
        api.adminUserActiveReservations(token, userId),
        api.adminUserReservationHistory(token, userId)
      ]);

      setVehicles(vehiclesResponse);
      setActiveReservations(activeResponse);
      setReservationHistory(historyResponse);
      setReservationForm((current) => ({
        ...current,
        vehicleId:
          vehiclesResponse.some((vehicle) => vehicle.id === current.vehicleId && vehicle.active)
            ? current.vehicleId
            : vehiclesResponse.find((vehicle) => vehicle.active)?.id ?? ""
      }));
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  async function loadReservationLayout(parkingLotId: string) {
    try {
      const layout = await api.adminParkingLotLayout(token, parkingLotId);
      const nextLevel = layout.levels.find((level) => level.id === reservationForm.parkingLevelId && level.active)
        ?? layout.levels.find((level) => level.active);
      const nextSpot = nextLevel?.spots.find((spot) => spot.id === reservationForm.parkingSpotId && spot.active)
        ?? nextLevel?.spots.find((spot) => spot.active);

      setReservationLayout(layout);
      setReservationForm((current) => ({
        ...current,
        parkingLevelId: nextLevel?.id ?? "",
        parkingSpotId: nextSpot?.id ?? ""
      }));
    } catch (error) {
      handleError(error);
    }
  }

  async function saveAccess() {
    if (!selectedUser) {
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      const updated = await api.updateUserParkingAccess(token, selectedUser.id, {
        parkingLotIds: accessDraftIds
      });

      setUsers((current) => current.map((user) => (user.id === updated.id ? updated : user)));
      setMessageTone("success");
      setMessage("Доступы пользователя обновлены");
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  async function saveVehicle(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selectedUser || !isVehicleFormValid) {
      setMessageTone("error");
      setMessage("Исправьте ошибки в форме автомобиля");
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      const payload = {
        ...vehicleForm,
        licensePlate: normalizeRussianLicensePlate(vehicleForm.licensePlate),
        heightMeters: vehicleForm.heightMeters || undefined
      };
      const savedVehicle =
        vehicleMode === "create"
          ? await api.adminCreateUserVehicle(token, selectedUser.id, payload)
          : await api.adminUpdateUserVehicle(token, selectedUser.id, editingVehicleId, payload);

      setVehicles((current) =>
        vehicleMode === "create"
          ? [savedVehicle, ...current]
          : current.map((vehicle) => (vehicle.id === savedVehicle.id ? savedVehicle : vehicle))
      );
      resetVehicleForm();
      setMessageTone("success");
      setMessage(vehicleMode === "create" ? "Автомобиль добавлен" : "Автомобиль обновлен");
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  async function deactivateVehicle(vehicleId: string) {
    if (!selectedUser) {
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      const updated = await api.adminDeactivateUserVehicle(token, selectedUser.id, vehicleId);
      setVehicles((current) => current.map((vehicle) => (vehicle.id === vehicleId ? updated : vehicle)));
      setMessageTone("success");
      setMessage("Автомобиль удален из активных");
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  function startEditVehicle(vehicle: Vehicle) {
    setVehicleMode("edit");
    setEditingVehicleId(vehicle.id);
    setVehicleForm({
      licensePlate: vehicle.licensePlate,
      widthMeters: vehicle.widthMeters,
      lengthMeters: vehicle.lengthMeters,
      heightMeters: vehicle.heightMeters
    });
    setTab("vehicles");
    setMessage(undefined);
  }

  function resetVehicleForm() {
    setVehicleMode("create");
    setEditingVehicleId("");
    setVehicleForm(emptyVehicleForm);
  }

  async function createReservation(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!selectedUser) {
      return;
    }
    if (
      !reservationForm.vehicleId
      || !reservationForm.parkingSpotId
    ) {
      setMessageTone("error");
      setMessage("Выберите автомобиль и место для бронирования");
      return;
    }
    const periodError = reservationPeriodError(reservationForm.startsAt, reservationForm.endsAt);
    if (periodError) {
      setMessageTone("error");
      setMessage(periodError);
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      await api.adminCreateUserReservation(token, selectedUser.id, {
        vehicleId: reservationForm.vehicleId,
        parkingSpotId: reservationForm.parkingSpotId,
        startsAt: toOffsetDateTime(reservationForm.startsAt),
        endsAt: toOffsetDateTime(reservationForm.endsAt)
      });

      setMessageTone("success");
      setMessage("Бронь пользователя создана");
      await loadSelectedUserData(selectedUser.id);
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  async function cancelReservation() {
    if (!selectedUser || !cancelId) {
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      await api.adminCancelUserReservation(token, selectedUser.id, cancelId, cancelReason);
      setCancelId(undefined);
      setCancelReason("");
      setMessageTone("success");
      setMessage("Бронь отменена");
      await loadSelectedUserData(selectedUser.id);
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
    if (!selectedUser || !periodDialog) {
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
      await api.adminUpdateUserReservationPeriod(token, selectedUser.id, periodDialog.reservation.id, {
        startsAt: toOffsetDateTime(periodStartsAt),
        endsAt: toOffsetDateTime(periodEndsAt)
      });

      setMessageTone("success");
      setMessage(periodDialog.mode === "move" ? "Бронь перенесена" : "Бронь продлена");
      closePeriodDialog();
      await loadSelectedUserData(selectedUser.id);
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  function toggleAccess(parkingLotId: string) {
    setAccessDraftIds((current) =>
      current.includes(parkingLotId)
        ? current.filter((id) => id !== parkingLotId)
        : [...current, parkingLotId]
    );
  }

  function handleError(error: unknown) {
    if (error instanceof ApiClientError && error.status === 401) {
      onUnauthorized();
      return;
    }

    setMessageTone("error");
    setMessage(error instanceof ApiClientError ? error.message : "Не удалось выполнить запрос");
  }

  return (
    <section className="page-stack">
      <header className="page-header">
        <div>
          <h1>Пользователи</h1>
          <p>{users.length} активных пользователей</p>
        </div>
        <button type="button" className="secondary-button" onClick={loadInitialData} disabled={loading}>
          <RefreshCw size={16} />
          <span>Обновить</span>
        </button>
      </header>

      <StatusMessage message={message} tone={messageTone} />

      <div className="admin-users-layout">
        <aside className="panel admin-user-list-panel">
          <div className="panel-title">
            <UserRound size={18} />
            <h2>Поиск пользователя</h2>
          </div>

          <label className="search-field">
            <Search size={16} />
            <input
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder="ФИО, email или роль"
            />
          </label>

          <div className="admin-user-list">
            {filteredUsers.map((user) => (
              <button
                key={user.id}
                type="button"
                className={`admin-user-list__item ${selectedUserId === user.id ? "admin-user-list__item--active" : ""}`}
                onClick={() => setSelectedUserId(user.id)}
              >
                <strong>{user.fullName}</strong>
                <span>{user.email}</span>
                <small>{user.roles.map(roleLabel).join(", ")}</small>
              </button>
            ))}
            {filteredUsers.length === 0 && <div className="empty-state">Пользователь не найден</div>}
          </div>
        </aside>

        <section className="admin-user-workspace">
          {selectedUser ? (
            <>
              <section className="panel">
                <div className="panel-title panel-title--actions">
                  <span>
                    <UserRound size={18} />
                    <h2>{selectedUser.fullName}</h2>
                  </span>
                  <span className="muted-text">{selectedUser.email}</span>
                </div>

                <div className="segmented-control segmented-control--compact" role="tablist" aria-label="Данные пользователя">
                  <button
                    type="button"
                    className={tab === "access" ? "segment segment--active" : "segment"}
                    onClick={() => setTab("access")}
                  >
                    <KeyRound size={16} />
                    <span>Доступы</span>
                  </button>
                  <button
                    type="button"
                    className={tab === "vehicles" ? "segment segment--active" : "segment"}
                    onClick={() => setTab("vehicles")}
                  >
                    <CarFront size={16} />
                    <span>Автомобили</span>
                  </button>
                  <button
                    type="button"
                    className={tab === "reservations" ? "segment segment--active" : "segment"}
                    onClick={() => setTab("reservations")}
                  >
                    <CalendarClock size={16} />
                    <span>Брони</span>
                  </button>
                </div>
              </section>

              {tab === "access" && (
                <section className="panel">
                  <div className="panel-title">
                    <KeyRound size={18} />
                    <h2>Доступы к парковкам</h2>
                  </div>

                  <div className="access-checklist">
                    {parkingLots.map((parkingLot) => (
                      <label key={parkingLot.id} className="access-check">
                        <input
                          type="checkbox"
                          checked={accessDraftIds.includes(parkingLot.id)}
                          onChange={() => toggleAccess(parkingLot.id)}
                        />
                        <span>
                          <strong>{parkingLot.name}</strong>
                          <small>{parkingLot.code}</small>
                        </span>
                      </label>
                    ))}
                  </div>

                  <div className="toolbar-actions toolbar-actions--start">
                    <button type="button" className="primary-button" onClick={() => void saveAccess()} disabled={loading}>
                      <KeyRound size={16} />
                      <span>Сохранить доступы</span>
                    </button>
                  </div>
                </section>
              )}

              {tab === "vehicles" && (
                <section className="two-column-layout">
                  <section className="panel">
                    <div className="panel-title">
                      <Plus size={18} />
                      <h2>{vehicleMode === "create" ? "Добавить автомобиль" : "Редактировать автомобиль"}</h2>
                    </div>

                    <form className="form-grid" onSubmit={saveVehicle}>
                      <label>
                        <span>Госномер</span>
                        <input
                          value={vehicleForm.licensePlate}
                          onChange={(event) =>
                            setVehicleForm({
                              ...vehicleForm,
                              licensePlate: normalizeRussianLicensePlate(event.target.value)
                            })
                          }
                          aria-invalid={licensePlateError ? "true" : "false"}
                          placeholder="A000AA36"
                          required
                          maxLength={9}
                        />
                        {licensePlateError && <span className="field-error">{licensePlateError}</span>}
                      </label>
                      <div className="form-row">
                        <label>
                          <span>Ширина, м</span>
                          <input
                            type="number"
                            min="0.001"
                            step="0.001"
                            value={vehicleForm.widthMeters}
                            onChange={(event) => setVehicleForm({ ...vehicleForm, widthMeters: Number(event.target.value) })}
                            aria-invalid={widthError ? "true" : "false"}
                            required
                          />
                          {widthError && <span className="field-error">{widthError}</span>}
                        </label>
                        <label>
                          <span>Длина, м</span>
                          <input
                            type="number"
                            min="0.001"
                            step="0.001"
                            value={vehicleForm.lengthMeters}
                            onChange={(event) => setVehicleForm({ ...vehicleForm, lengthMeters: Number(event.target.value) })}
                            aria-invalid={lengthError ? "true" : "false"}
                            required
                          />
                          {lengthError && <span className="field-error">{lengthError}</span>}
                        </label>
                      </div>
                      <label>
                        <span>Высота, м</span>
                        <input
                          type="number"
                          min="0.001"
                          step="0.001"
                          value={vehicleForm.heightMeters ?? ""}
                          onChange={(event) =>
                            setVehicleForm({
                              ...vehicleForm,
                              heightMeters: event.target.value ? Number(event.target.value) : undefined
                            })
                          }
                          aria-invalid={heightError ? "true" : "false"}
                        />
                        {heightError && <span className="field-error">{heightError}</span>}
                      </label>
                      <div className="toolbar-actions toolbar-actions--start">
                        <button type="submit" className="primary-button" disabled={loading || !isVehicleFormValid}>
                          <Plus size={16} />
                          <span>{vehicleMode === "create" ? "Добавить" : "Сохранить"}</span>
                        </button>
                        {vehicleMode === "edit" && (
                          <button type="button" className="secondary-button" onClick={resetVehicleForm}>
                            Отмена
                          </button>
                        )}
                      </div>
                    </form>
                  </section>

                  <section className="panel">
                    <div className="panel-title">
                      <CarFront size={18} />
                      <h2>Автомобили пользователя</h2>
                    </div>

                    <div className="data-list">
                      {vehicles.map((vehicle) => (
                        <article key={vehicle.id} className={`list-item ${!vehicle.active ? "list-item--muted" : ""}`}>
                          <div>
                            <h3>{vehicle.licensePlate}</h3>
                            <span>
                              {vehicle.widthMeters} x {vehicle.lengthMeters}
                              {vehicle.heightMeters ? ` x ${vehicle.heightMeters}` : ""} м
                            </span>
                            <small>{vehicle.active ? "Активен" : "Удален из активных"}</small>
                          </div>
                          <span className="table-actions">
                            <button type="button" className="icon-button" title="Редактировать" onClick={() => startEditVehicle(vehicle)}>
                              <Pencil size={16} />
                            </button>
                            {vehicle.active && (
                              <button
                                type="button"
                                className="icon-button icon-button--danger"
                                title="Удалить из активных"
                                onClick={() => void deactivateVehicle(vehicle.id)}
                                disabled={loading}
                              >
                                <Trash2 size={16} />
                              </button>
                            )}
                          </span>
                        </article>
                      ))}
                      {vehicles.length === 0 && <div className="empty-state">Автомобили не добавлены</div>}
                    </div>
                  </section>
                </section>
              )}

              {tab === "reservations" && (
                <section className="page-stack">
                  <section className="panel">
                    <div className="panel-title">
                      <Plus size={18} />
                      <h2>Создать бронь</h2>
                    </div>

                    <form className="form-grid" onSubmit={createReservation}>
                      <div className="form-row">
                        <label>
                          <span>Автомобиль</span>
                          <select
                            value={reservationForm.vehicleId}
                            onChange={(event) => setReservationForm({ ...reservationForm, vehicleId: event.target.value })}
                            required
                          >
                            <option value="">Не выбран</option>
                            {activeVehicles.map((vehicle) => (
                              <option key={vehicle.id} value={vehicle.id}>
                                {vehicle.licensePlate}
                              </option>
                            ))}
                          </select>
                        </label>
                        <label>
                          <span>Парковка</span>
                          <select
                            value={reservationForm.parkingLotId}
                            onChange={(event) =>
                              setReservationForm({
                                ...reservationForm,
                                parkingLotId: event.target.value,
                                parkingLevelId: "",
                                parkingSpotId: ""
                              })
                            }
                            required
                          >
                            <option value="">Не выбрана</option>
                            {parkingLots.map((parkingLot) => (
                              <option key={parkingLot.id} value={parkingLot.id}>
                                {parkingLot.code} · {parkingLot.name}
                              </option>
                            ))}
                          </select>
                        </label>
                      </div>
                      <div className="form-row">
                        <label>
                          <span>Уровень</span>
                          <select
                            value={reservationForm.parkingLevelId}
                            onChange={(event) => {
                              const level = reservationLevels.find((item) => item.id === event.target.value);
                              setReservationForm({
                                ...reservationForm,
                                parkingLevelId: event.target.value,
                                parkingSpotId: level?.spots.find((spot) => spot.active)?.id ?? ""
                              });
                            }}
                            required
                          >
                            <option value="">Не выбран</option>
                            {reservationLevels.map((level) => (
                              <option key={level.id} value={level.id}>
                                {level.name}
                              </option>
                            ))}
                          </select>
                        </label>
                        <label>
                          <span>Место</span>
                          <select
                            value={reservationForm.parkingSpotId}
                            onChange={(event) => setReservationForm({ ...reservationForm, parkingSpotId: event.target.value })}
                            required
                          >
                            <option value="">Не выбрано</option>
                            {reservationSpots.map((spot) => (
                              <option key={spot.id} value={spot.id}>
                                {spot.code}
                              </option>
                            ))}
                          </select>
                        </label>
                      </div>
                      <div className="form-row">
                        <label>
                          <span>Начало</span>
                          <input
                            type="datetime-local"
                            value={reservationForm.startsAt}
                            min={minimumReservationDateTime}
                            aria-invalid={reservationFormPeriodError ? "true" : "false"}
                            onChange={(event) => setReservationForm({ ...reservationForm, startsAt: event.target.value })}
                            required
                          />
                        </label>
                        <label>
                          <span>Окончание</span>
                          <input
                            type="datetime-local"
                            value={reservationForm.endsAt}
                            min={reservationForm.startsAt || minimumReservationDateTime}
                            aria-invalid={reservationFormPeriodError ? "true" : "false"}
                            onChange={(event) => setReservationForm({ ...reservationForm, endsAt: event.target.value })}
                            required
                          />
                          {reservationFormPeriodError && <span className="field-error">{reservationFormPeriodError}</span>}
                        </label>
                      </div>
                      <button type="submit" className="primary-button" disabled={loading || activeVehicles.length === 0 || Boolean(reservationFormPeriodError)}>
                        <CalendarClock size={16} />
                        <span>Создать бронь</span>
                      </button>
                    </form>
                  </section>

                  <div className="segmented-control segmented-control--compact" role="tablist" aria-label="Брони пользователя">
                    <button
                      type="button"
                      className={reservationTab === "active" ? "segment segment--active" : "segment"}
                      onClick={() => setReservationTab("active")}
                    >
                      <CalendarClock size={16} />
                      <span>Активные</span>
                    </button>
                    <button
                      type="button"
                      className={reservationTab === "history" ? "segment segment--active" : "segment"}
                      onClick={() => setReservationTab("history")}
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

                      {visibleReservations.map((reservation) => (
                        <div key={reservation.id} className="table-row">
                          <span className="reservation-place">
                            <strong>{reservation.parkingLotName ?? reservation.parkingLotCode ?? "Парковка"}</strong>
                            <small>
                              {reservation.parkingLevelCode} / {reservation.parkingSpotCode}
                            </small>
                          </span>
                          <span>{reservation.vehicleLicensePlate}</span>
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

                      {visibleReservations.length === 0 && <div className="empty-state">Бронирований нет</div>}
                    </div>
                  </section>
                </section>
              )}
            </>
          ) : (
            <section className="panel">
              <div className="empty-state">Выберите пользователя</div>
            </section>
          )}
        </section>
      </div>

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
              <button type="button" className="danger-button" onClick={() => void cancelReservation()} disabled={loading}>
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
                aria-invalid={periodDialogError ? "true" : "false"}
                onChange={(event) => setPeriodStartsAt(event.target.value)}
              />
            </label>
            <label>
              <span>Окончание</span>
              <input
                type="datetime-local"
                value={periodEndsAt}
                min={periodStartsAt || minimumReservationDateTime}
                aria-invalid={periodDialogError ? "true" : "false"}
                onChange={(event) => setPeriodEndsAt(event.target.value)}
              />
              {periodDialogError && <span className="field-error">{periodDialogError}</span>}
            </label>
            <div className="modal-actions">
              <button type="button" className="secondary-button" onClick={closePeriodDialog}>
                Закрыть
              </button>
              <button type="button" className="primary-button" onClick={() => void updateReservationPeriod()} disabled={loading || Boolean(periodDialogError)}>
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
