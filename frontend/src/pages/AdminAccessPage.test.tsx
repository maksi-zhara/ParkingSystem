import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { api, ApiClientError } from "../api/client";
import { AdminAccessPage } from "./AdminAccessPage";

vi.mock("../api/client", () => {
  class MockApiClientError extends Error {
    readonly status: number;

    constructor(status: number, message: string) {
      super(message);
      this.name = "ApiClientError";
      this.status = status;
    }
  }

  return {
    ApiClientError: MockApiClientError,
    api: {
      adminParkingLots: vi.fn(),
      adminUsers: vi.fn(),
      updateUserParkingAccess: vi.fn()
    }
  };
});

const parkingLots = [
  {
    id: "lot-1",
    code: "MAIN",
    name: "Главная парковка",
    defaultLot: true,
    active: true
  },
  {
    id: "lot-2",
    code: "B1",
    name: "Подземная парковка",
    defaultLot: false,
    active: true
  }
];

const users = [
  {
    id: "user-1",
    email: "teacher@example.test",
    fullName: "Иванов Иван",
    roles: ["TEACHER" as const],
    parkingLotIds: ["lot-1"]
  }
];

describe("AdminAccessPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(api.adminParkingLots).mockResolvedValue(parkingLots);
    vi.mocked(api.adminUsers).mockResolvedValue(users);
    vi.mocked(api.updateUserParkingAccess).mockResolvedValue({
      ...users[0],
      parkingLotIds: ["lot-1", "lot-2"]
    });
  });

  it("shows local prototype access without reading or updating real users", async () => {
    render(<AdminAccessPage token="" onUnauthorized={vi.fn()} />);
    expect(await screen.findByText("Иванов Иван · teacher@example.com")).toBeInTheDocument();
    expect(api.adminUsers).not.toHaveBeenCalled();
    const checkboxes = screen.getAllByRole("checkbox");
    expect(checkboxes[0]).not.toBeChecked();
    fireEvent.click(checkboxes[0]);
    expect(checkboxes[0]).toBeChecked();
    const save = screen.getByRole("button", { name: /Сохранить доступ/i });
    expect(save).toBeDisabled();
    fireEvent.click(save);
    expect(api.updateUserParkingAccess).not.toHaveBeenCalled();
  });

  it("calls onUnauthorized when backend returns 401", async () => {
    const onUnauthorized = vi.fn();
    vi.mocked(api.adminParkingLots).mockRejectedValue(new ApiClientError(401, "Требуется вход"));

    render(<AdminAccessPage token="expired-token" onUnauthorized={onUnauthorized} />);

    await waitFor(() => {
      expect(onUnauthorized).toHaveBeenCalledTimes(1);
    });
  });
});
