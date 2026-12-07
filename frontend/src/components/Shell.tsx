import { iteration } from "../iteration";
import { CalendarClock, CarFront, LogOut, Map, ParkingSquare, Settings2, UserRound, UsersRound } from "lucide-react";
import type { ComponentType, ReactNode } from "react";
import type { CurrentUser } from "../types";
import { roleLabel } from "../utils/labels";

export type AppView = "parking" | "vehicles" | "reservations" | "profile" | "admin-parking" | "admin-users";

interface ShellProps {
  user: CurrentUser;
  view: AppView;
  onViewChange: (view: AppView) => void;
  onLogout: () => void;
  children: ReactNode;
  onPrototypeRoleChange?: (admin: boolean) => void;
}

const navItems: Array<{
  view: AppView;
  label: string;
  icon: ComponentType<{ size?: number }>;
  adminOnly?: boolean;
}> = [
  { view: "parking", label: "Парковка", icon: ParkingSquare },
  { view: "vehicles", label: "Автомобили", icon: CarFront },
  { view: "reservations", label: "Брони", icon: CalendarClock },
  { view: "profile", label: "Профиль", icon: UserRound },
  { view: "admin-parking", label: "Парковки", icon: Settings2, adminOnly: true },
  { view: "admin-users", label: "Пользователи", icon: UsersRound, adminOnly: true }
];

export function Shell({ user, view, onViewChange, onLogout, children, onPrototypeRoleChange }: ShellProps) {
  const isAdmin = user.roles.includes("PARKING_ADMIN");
  const visibleNavItems = navItems.filter((item) => item.view !== "reservations" && (!item.adminOnly || isAdmin));

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <Map size={24} />
          <span>Система парковки</span>
        </div>

        <div className="sidebar-admin-badge">Итерация {iteration} · I{iteration - 1}</div>
        {onPrototypeRoleChange && <label style={{color: "#cbd5e1"}}>Макет роли<select aria-label="Макет роли" value={isAdmin ? "admin" : "driver"} onChange={e => onPrototypeRoleChange(e.target.value === "admin")}><option value="driver">Водитель</option><option value="admin">Администратор</option></select></label>}
        {isAdmin && <div className="sidebar-admin-badge">Админ-режим</div>}

        <nav className="nav-list" aria-label="Основная навигация">
          {visibleNavItems.map((item) => {
            const Icon = item.icon;
            return (
              <button
                key={item.view}
                type="button"
                className={`nav-button ${view === item.view ? "nav-button--active" : ""}`}
                onClick={() => onViewChange(item.view)}
              >
                <Icon size={18} />
                <span>{item.label}</span>
              </button>
            );
          })}
        </nav>

        <div className="sidebar-user">
          <div className="sidebar-user__name">{user.fullName}</div>
          <div className="sidebar-user__role">{user.roles.map(roleLabel).join(", ")}</div>
          <button type="button" className="secondary-button sidebar-user__logout" onClick={onLogout}>
            <LogOut size={16} />
            <span>Выйти</span>
          </button>
        </div>
      </aside>

      <main className="main-content">{children}</main>
    </div>
  );
}
