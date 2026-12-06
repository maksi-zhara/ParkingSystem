import { iteration } from "../iteration";
import { Loader2, RefreshCw, Save, Users } from "lucide-react";
import { useEffect, useState } from "react";
import { api, ApiClientError } from "../api/client";
import { StatusMessage } from "../components/StatusMessage";
import type { AdminUser, ParkingLot } from "../types";
import { roleLabel } from "../utils/labels";

interface AdminAccessPageProps {
  token: string;
  onUnauthorized: () => void;
}

export function AdminAccessPage({ token, onUnauthorized }: AdminAccessPageProps) {
  const [parkingLots, setParkingLots] = useState<ParkingLot[]>([]);
  const [users, setUsers] = useState<AdminUser[]>([]);
  const [selectedUserId, setSelectedUserId] = useState("");
  const [selectedParkingLotIds, setSelectedParkingLotIds] = useState<string[]>([]);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState<string>();
  const [messageTone, setMessageTone] = useState<"error" | "success" | "info">("info");

  const selectedUser = users.find((user) => user.id === selectedUserId);

  async function loadData(nextUserId = selectedUserId) {
    setLoading(true);
    setMessage(undefined);

    try {
      const [parkingLotsResponse, usersResponse] = await Promise.all([
        api.adminParkingLots(token),
        iteration === 2 ? Promise.resolve<AdminUser[]>([{id:"prototype",email:"teacher@example.com",fullName:"Иванов Иван",roles:["TEACHER"],parkingLotIds:[]}]) : api.adminUsers(token)
      ]);
      const nextUser = usersResponse.find((user) => user.id === nextUserId) ?? usersResponse[0];

      setParkingLots(parkingLotsResponse);
      setUsers(usersResponse);
      setSelectedUserId(nextUser?.id ?? "");
      setSelectedParkingLotIds(nextUser?.parkingLotIds ?? []);
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void loadData();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [token]);

  function handleError(error: unknown) {
    if (error instanceof ApiClientError && error.status === 401) {
      onUnauthorized();
      return;
    }

    setMessageTone("error");
    setMessage(error instanceof ApiClientError ? error.message : "Не удалось выполнить запрос");
  }

  function chooseUser(userId: string) {
    const user = users.find((candidate) => candidate.id === userId);

    setSelectedUserId(user?.id ?? "");
    setSelectedParkingLotIds(user?.parkingLotIds ?? []);
    setMessage(undefined);
  }

  function toggleParkingLot(parkingLotId: string) {
    setSelectedParkingLotIds((current) =>
      current.includes(parkingLotId)
        ? current.filter((currentParkingLotId) => currentParkingLotId !== parkingLotId)
        : [...current, parkingLotId]
    );
  }

  async function saveUserParkingAccess() {
    if (iteration === 2) return;
    if (!selectedUser) {
      setMessageTone("error");
      setMessage("Выберите пользователя");
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      const updatedUser = await api.updateUserParkingAccess(token, selectedUser.id, {
        parkingLotIds: selectedParkingLotIds
      });

      setUsers((current) => current.map((user) => (user.id === updatedUser.id ? updatedUser : user)));
      setSelectedParkingLotIds(updatedUser.parkingLotIds);
      setMessageTone("success");
      setMessage("Доступ к парковкам обновлен");
    } catch (error) {
      handleError(error);
    } finally {
      setLoading(false);
    }
  }

  return (
    <section className="page-stack">
      <header className="page-header">
        <div>
          <h1>Доступ пользователей</h1>
          <p>Назначение парковок преподавателям и сотрудникам</p>
        </div>
        <button type="button" className="secondary-button" onClick={() => void loadData()} disabled={loading}>
          <RefreshCw size={16} />
          <span>Обновить</span>
        </button>
      </header>

      <StatusMessage message={iteration === 2 ? "Макет выдачи доступа. Изменения не сохраняются." : undefined} tone="info" />
      <StatusMessage message={message} tone={messageTone} />

      <section className="panel">
        <div className="panel-title">
          <Users size={18} />
          <h2>Доступ к парковкам</h2>
        </div>

        <div className="access-editor">
          <label>
            <span>Пользователь</span>
            <select
              value={selectedUserId}
              onChange={(event) => chooseUser(event.target.value)}
              disabled={users.length === 0 || loading}
            >
              <option value="">Не выбран</option>
              {users.map((user) => (
                <option key={user.id} value={user.id}>
                  {user.fullName} · {user.email}
                </option>
              ))}
            </select>
          </label>

          <div className="access-user-meta">
            {selectedUser ? selectedUser.roles.map(roleLabel).join(", ") : "Пользователь не выбран"}
          </div>

          <div className="access-checklist" role="group" aria-label="Парковки пользователя">
            {parkingLots.length > 0 ? (
              parkingLots.map((parkingLot) => (
                <label key={parkingLot.id} className="access-check">
                  <input
                    type="checkbox"
                    checked={selectedParkingLotIds.includes(parkingLot.id)}
                    onChange={() => toggleParkingLot(parkingLot.id)}
                    disabled={!selectedUser || loading}
                  />
                  <span>
                    <strong>{parkingLot.code}</strong>
                    <small>{parkingLot.active ? parkingLot.name : `${parkingLot.name} · неактивна`}</small>
                  </span>
                </label>
              ))
            ) : (
              <div className="empty-state">Парковки еще не созданы</div>
            )}
          </div>

          <button
            type="button"
            className="primary-button"
            onClick={() => void saveUserParkingAccess()}
            disabled={iteration === 2 || loading || !selectedUser}
          >
            {loading ? <Loader2 size={18} className="spin" /> : <Save size={18} />}
            <span>Сохранить доступ</span>
          </button>
        </div>
      </section>
    </section>
  );
}
