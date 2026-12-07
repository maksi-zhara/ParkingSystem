import { fireEvent, render, screen } from "@testing-library/react";
import { describe, expect, it, vi } from "vitest";
import { Shell, type AppView } from "./Shell";
import type { CurrentUser } from "../types";

const teacher: CurrentUser = {
  id: "user-1",
  email: "teacher@example.test",
  fullName: "Иванов Иван",
  roles: ["TEACHER"]
};

const admin: CurrentUser = {
  id: "admin-1",
  email: "admin@example.test",
  fullName: "Администратор",
  roles: ["PARKING_ADMIN"]
};

function renderShell(user: CurrentUser, view: AppView = "parking") {
  const onViewChange = vi.fn();
  const onLogout = vi.fn();

  render(
    <Shell user={user} view={view} onViewChange={onViewChange} onLogout={onLogout}>
      <div>Текущий экран</div>
    </Shell>
  );

  return { onViewChange, onLogout };
}

describe("Shell", () => {
  it("hides admin navigation for regular users", () => {
    renderShell(teacher);

    expect(screen.getByText("Система парковки")).toBeInTheDocument();
    expect(screen.getByText("Парковка")).toBeInTheDocument();
    expect(screen.queryByText("Парковки")).not.toBeInTheDocument();
    expect(screen.queryByText("Пользователи")).not.toBeInTheDocument();
    expect(screen.queryByText("Админ-режим")).not.toBeInTheDocument();
  });

  it("shows admin navigation and handles clicks for parking admins", () => {
    const { onViewChange, onLogout } = renderShell(admin, "admin-parking");

    expect(screen.getByText("Админ-режим")).toBeInTheDocument();
    expect(screen.getByText("Парковки")).toBeInTheDocument();
    expect(screen.getByText("Пользователи")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: /Пользователи/i }));
    expect(onViewChange).toHaveBeenCalledWith("admin-users");

    fireEvent.click(screen.getByRole("button", { name: /Выйти/i }));
    expect(onLogout).toHaveBeenCalledTimes(1);
  });
});
