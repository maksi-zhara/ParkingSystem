import { useEffect, useState } from "react";
import { api, ApiClientError } from "./api/client";
import { Shell, type AppView } from "./components/Shell";
import { StatusMessage } from "./components/StatusMessage";
import { AdminParkingPage } from "./pages/AdminParkingPage";
import { AdminUsersPage } from "./pages/AdminUsersPage";
import { AuthPage } from "./pages/AuthPage";
import { ParkingPage } from "./pages/ParkingPage";
import { ProfilePage } from "./pages/ProfilePage";
import { ReservationsPage } from "./pages/ReservationsPage";
import { VehiclesPage } from "./pages/VehiclesPage";
import type { AuthSession } from "./types";

const SESSION_KEY = "vsu-parking-session";

function readSession(): AuthSession | null {
  const raw = localStorage.getItem(SESSION_KEY);

  if (!raw) {
    return null;
  }

  try {
    return JSON.parse(raw) as AuthSession;
  } catch {
    localStorage.removeItem(SESSION_KEY);
    return null;
  }
}

export default function App() {
  const [session, setSession] = useState<AuthSession | null>(() => readSession());
  const [view, setView] = useState<AppView>("parking");
  const [message, setMessage] = useState<string>();
  const isAdmin = session?.user.roles.includes("PARKING_ADMIN") ?? false;

  useEffect(() => {
    if (!session) {
      return;
    }

    let alive = true;

    api.currentUser(session.accessToken)
      .then((user) => {
        if (!alive) {
          return;
        }
        const refreshed = { ...session, user };
        setSession(refreshed);
        localStorage.setItem(SESSION_KEY, JSON.stringify(refreshed));
      })
      .catch((error) => {
        if (!alive) {
          return;
        }

        if (error instanceof ApiClientError && error.status === 401) {
          handleLogout();
        } else {
          setMessage("Не удалось обновить данные профиля");
        }
      });

    return () => {
      alive = false;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  function handleAuthenticated(nextSession: AuthSession) {
    setSession(nextSession);
    localStorage.setItem(SESSION_KEY, JSON.stringify(nextSession));
    setView("parking");
    setMessage(undefined);
  }

  function handleLogout() {
    setSession(null);
    localStorage.removeItem(SESSION_KEY);
    setMessage(undefined);
  }

  function changeView(nextView: AppView) {
    if (nextView.startsWith("admin") && !isAdmin) {
      setView("parking");
      return;
    }

    setView(nextView);
  }

  if (!session) {
    return <AuthPage onAuthenticated={handleAuthenticated} />;
  }

  return (
    <Shell user={session.user} view={view} onViewChange={changeView} onLogout={handleLogout}>
      <StatusMessage message={message} tone="error" />
      {view === "parking" && (
        <ParkingPage token={session.accessToken} isAdmin={isAdmin} onUnauthorized={handleLogout} />
      )}
      {view === "vehicles" && <VehiclesPage token={session.accessToken} onUnauthorized={handleLogout} />}
      {view === "reservations" && <ReservationsPage token={session.accessToken} onUnauthorized={handleLogout} />}
      {view === "profile" && <ProfilePage user={session.user} />}
      {view === "admin-parking" && isAdmin && (
        <AdminParkingPage token={session.accessToken} onUnauthorized={handleLogout} />
      )}
      {view === "admin-users" && isAdmin && (
        <AdminUsersPage token={session.accessToken} onUnauthorized={handleLogout} />
      )}
    </Shell>
  );
}
