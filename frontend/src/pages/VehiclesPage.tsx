import { iteration } from "../iteration";
import { CarFront, Pencil, Plus, RefreshCw, Trash2 } from "lucide-react";
import { FormEvent, useEffect, useState } from "react";
import { api, ApiClientError } from "../api/client";
import { StatusMessage } from "../components/StatusMessage";
import type { Vehicle, VehicleRequest } from "../types";
import {
  normalizeRussianLicensePlate,
  validatePositiveDimension,
  validateRussianLicensePlate
} from "../utils/validation";

interface VehiclesPageProps {
  token: string;
  onUnauthorized: () => void;
}

const emptyForm: VehicleRequest = {
  licensePlate: "",
  widthMeters: 1.8,
  lengthMeters: 4.4,
  heightMeters: 1.5
};

export function VehiclesPage({ token, onUnauthorized }: VehiclesPageProps) {
  const [editingId, setEditingId] = useState("");
  const [vehicles, setVehicles] = useState<Vehicle[]>([]);
  const [form, setForm] = useState<VehicleRequest>(emptyForm);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState<string>();
  const [messageTone, setMessageTone] = useState<"error" | "success">("error");
  const licensePlateError = form.licensePlate ? validateRussianLicensePlate(form.licensePlate) : undefined;
  const widthError = validatePositiveDimension(form.widthMeters, "Ширина");
  const lengthError = validatePositiveDimension(form.lengthMeters, "Длина");
  const heightError =
    form.heightMeters === undefined ? undefined : validatePositiveDimension(form.heightMeters, "Высота");
  const isFormValid =
    validateRussianLicensePlate(form.licensePlate) === undefined &&
    widthError === undefined &&
    lengthError === undefined &&
    heightError === undefined;

  async function loadVehicles() {
    setLoading(true);
    setMessage(undefined);

    try {
      setVehicles(iteration === 2 ? [{id:"prototype",licensePlate:"А123ВС36",widthMeters:1.8,lengthMeters:4.5,heightMeters:1.5,active:true}] : await api.vehicles(token));
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadVehicles();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token]);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (iteration === 2) return;
    if (!isFormValid) {
      setMessageTone("error");
      setMessage("Исправьте ошибки в форме автомобиля");
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      const payload = {
        ...form,
        licensePlate: normalizeRussianLicensePlate(form.licensePlate),
        heightMeters: form.heightMeters || undefined
      };
      const created = editingId ? await api.updateVehicle(token, editingId, payload) : await api.createVehicle(token, payload);

      setVehicles((current) => editingId ? current.map(v => v.id === editingId ? created : v) : [created, ...current]);
      setEditingId("");
      setForm(emptyForm);
      setMessageTone("success");
      setMessage(editingId ? "Автомобиль изменён" : "Автомобиль добавлен");
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  async function deactivateVehicle(vehicleId: string) {
    if (iteration === 2) return;
    setLoading(true);
    setMessage(undefined);

    try {
      const updated = await api.deactivateVehicle(token, vehicleId);
      setVehicles((current) => current.map((vehicle) => (vehicle.id === vehicleId ? updated : vehicle)));
      setMessageTone("success");
      setMessage("Автомобиль деактивирован");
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

  return (
    <section className="page-stack">
      <header className="page-header">
        <div>
          <h1>Автомобили</h1>
          <p>{vehicles.filter((vehicle) => vehicle.active).length} активных</p>
        </div>
        <button type="button" className="secondary-button" onClick={loadVehicles} disabled={iteration === 2 || loading}>
          <RefreshCw size={16} />
          <span>Обновить</span>
        </button>
      </header>

      <StatusMessage message={iteration === 2 ? "Макет профиля автомобиля. Сохранение появится в третьей итерации." : undefined} tone="info" />
      <StatusMessage message={message} tone={messageTone} />

      <div className="two-column-layout">
        <section className="panel">
          <div className="panel-title">
            <Plus size={18} />
            <h2>{editingId ? "Изменить автомобиль" : "Добавить автомобиль"}</h2>
          </div>

          <form className="form-grid" onSubmit={handleSubmit}>
            <label>
              <span>Госномер</span>
              <input
                value={form.licensePlate}
                onChange={(event) =>
                  setForm({ ...form, licensePlate: normalizeRussianLicensePlate(event.target.value) })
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
                  value={form.widthMeters}
                  onChange={(event) => setForm({ ...form, widthMeters: Number(event.target.value) })}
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
                  value={form.lengthMeters}
                  onChange={(event) => setForm({ ...form, lengthMeters: Number(event.target.value) })}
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
                value={form.heightMeters ?? ""}
                onChange={(event) =>
                  setForm({
                    ...form,
                    heightMeters: event.target.value ? Number(event.target.value) : undefined
                  })
                }
                aria-invalid={heightError ? "true" : "false"}
              />
              {heightError && <span className="field-error">{heightError}</span>}
            </label>
            <button type="submit" className="primary-button" disabled={iteration === 2 || loading || !isFormValid}>
              <Plus size={18} />
              <span>{editingId ? "Сохранить" : "Добавить"}</span>
            </button>
            {editingId && <button type="button" className="secondary-button" onClick={() => {setEditingId("");setForm(emptyForm);}}>Отмена</button>}
          </form>
        </section>

        <section className="panel">
          <div className="panel-title">
            <CarFront size={18} />
            <h2>Мои автомобили</h2>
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
                </div>
                {iteration === 3 && vehicle.active && <button className="icon-button" title="Изменить автомобиль" disabled={loading} onClick={() => {setEditingId(vehicle.id);setForm({licensePlate:vehicle.licensePlate,widthMeters:vehicle.widthMeters,lengthMeters:vehicle.lengthMeters,heightMeters:vehicle.heightMeters});}}><Pencil size={16}/></button>}
                {vehicle.active && (
                  <button
                    type="button"
                    className="icon-button icon-button--danger"
                    title="Деактивировать"
                    onClick={() => void deactivateVehicle(vehicle.id)}
                    disabled={iteration === 2 || loading}
                  >
                    <Trash2 size={16} />
                  </button>
                )}
              </article>
            ))}
            {vehicles.length === 0 && <div className="empty-state">Автомобили не добавлены</div>}
          </div>
        </section>
      </div>
    </section>
  );
}
