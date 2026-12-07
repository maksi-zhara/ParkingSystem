import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { api } from "../api/client";
import { AdminUsersPage } from "./AdminUsersPage";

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
      adminUsers: vi.fn(),
      adminParkingLots: vi.fn(),
      adminParkingLotLayout: vi.fn(),
      updateUserParkingAccess: vi.fn(),
      adminUserVehicles: vi.fn(),
      adminCreateUserVehicle: vi.fn(),
      adminUpdateUserVehicle: vi.fn(),
      adminDeactivateUserVehicle: vi.fn(),
      adminUserActiveReservations: vi.fn(),
      adminUserReservationHistory: vi.fn(),
      adminCreateUserReservation: vi.fn(),
      adminCancelUserReservation: vi.fn(),
      adminUpdateUserReservationPeriod: vi.fn()
    }
  };
});

const users = [
  {
    id: "user-1",
    email: "teacher@example.test",
    fullName: "Иванов Иван",
    roles: ["TEACHER" as const],
    parkingLotIds: ["lot-1"]
  }
];

const parkingLots = [
  {
    id: "lot-1",
    code: "MAIN",
    name: "Основная парковка",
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

const vehicle = {
  id: "vehicle-1",
  licensePlate: "A111AA36",
  widthMeters: 1.8,
  lengthMeters: 4.4,
  heightMeters: 1.5,
  active: true
};

const parkingLayout = {
  parkingLotId: "lot-1",
  parkingLotCode: "MAIN",
  parkingLotName: "Основная парковка",
  levels: [
    {
      id: "level-1",
      code: "GROUND",
      name: "Наземный уровень",
      levelType: "SURFACE" as const,
      sortOrder: 0,
      schemeWidth: 100,
      schemeHeight: 100,
      active: true,
      elements: [],
      spots: [
        {
          id: "spot-1",
          code: "A01",
          spotType: "STANDARD" as const,
          placementType: "PERPENDICULAR" as const,
          widthMeters: 2.5,
          lengthMeters: 5.3,
          x: 50,
          y: 50,
          displayWidth: 10,
          displayHeight: 20,
          rotationDeg: 0,
          active: true
        }
      ]
    }
  ]
};

const activeReservation = {
  id: "reservation-1",
  status: "RESERVED" as const,
  startsAt: "2026-05-25T09:00:00+03:00",
  endsAt: "2026-05-25T12:00:00+03:00",
  createdAt: "2026-05-24T10:00:00+03:00",
  vehicleId: "vehicle-1",
  vehicleLicensePlate: "A111AA36",
  parkingSpotId: "spot-1",
  parkingSpotCode: "A01",
  parkingLotId: "lot-1",
  parkingLotCode: "MAIN",
  parkingLotName: "Основная парковка",
  parkingLevelId: "level-1",
  parkingLevelCode: "GROUND"
};

describe("AdminUsersPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(api.adminUsers).mockResolvedValue(users);
    vi.mocked(api.adminParkingLots).mockResolvedValue(parkingLots);
    vi.mocked(api.adminParkingLotLayout).mockResolvedValue(parkingLayout);
    vi.mocked(api.adminUserVehicles).mockResolvedValue([vehicle]);
    vi.mocked(api.adminUserActiveReservations).mockResolvedValue([]);
    vi.mocked(api.adminUserReservationHistory).mockResolvedValue([]);
    vi.mocked(api.updateUserParkingAccess).mockResolvedValue({
      ...users[0],
      parkingLotIds: ["lot-1", "lot-2"]
    });
    vi.mocked(api.adminCreateUserVehicle).mockResolvedValue({
      ...vehicle,
      id: "vehicle-2",
      licensePlate: "B222BB36"
    });
    vi.mocked(api.adminCreateUserReservation).mockResolvedValue({
      id: "reservation-1",
      userId: "user-1",
      vehicleId: "vehicle-1",
      parkingSpotId: "spot-1",
      startsAt: "2026-05-25T09:00:00+03:00",
      endsAt: "2026-05-25T12:00:00+03:00",
      status: "RESERVED",
      createdAt: "2026-05-24T10:00:00+03:00"
    });
  });

  it("saves selected user parking lot access", async () => {
    render(<AdminUsersPage token="token" onUnauthorized={vi.fn()} />);

    expect(await screen.findAllByText("Иванов Иван")).toHaveLength(2);

    const accessCheckboxes = screen.getAllByRole("checkbox");
    await waitFor(() => {
      expect(accessCheckboxes[0]).toBeChecked();
    });
    expect(accessCheckboxes[1]).not.toBeChecked();

    fireEvent.click(accessCheckboxes[1]);
    fireEvent.click(screen.getByRole("button", { name: /Сохранить доступы/i }));

    await waitFor(() => {
      expect(api.updateUserParkingAccess).toHaveBeenCalledWith("token", "user-1", {
        parkingLotIds: ["lot-1", "lot-2"]
      });
    });
  });

  it("adds a vehicle for the selected user", async () => {
    render(<AdminUsersPage token="token" onUnauthorized={vi.fn()} />);

    await screen.findAllByText("Иванов Иван");
    fireEvent.click(screen.getByRole("button", { name: /Автомобили/i }));

    fireEvent.change(screen.getByLabelText("Госномер"), { target: { value: "B222BB36" } });
    fireEvent.click(screen.getByRole("button", { name: /^Добавить$/i }));

    await waitFor(() => {
      expect(api.adminCreateUserVehicle).toHaveBeenCalledWith(
        "token",
        "user-1",
        expect.objectContaining({
          licensePlate: "B222BB36",
          widthMeters: 1.8,
          lengthMeters: 4.4
        })
      );
    });
  });

  it("creates a reservation for the selected user", async () => {
    render(<AdminUsersPage token="token" onUnauthorized={vi.fn()} />);

    await screen.findAllByText("Иванов Иван");
    fireEvent.click(screen.getByRole("button", { name: /Брони/i }));

    await screen.findByDisplayValue("A111AA36");
    await screen.findByDisplayValue("A01");
    fireEvent.click(screen.getByRole("button", { name: /Создать бронь/i }));

    await waitFor(() => {
      expect(api.adminCreateUserReservation).toHaveBeenCalledWith(
        "token",
        "user-1",
        expect.objectContaining({
          vehicleId: "vehicle-1",
          parkingSpotId: "spot-1"
        })
      );
    });
  });

  it("shows parking lot name in selected user reservations", async () => {
    vi.mocked(api.adminUserActiveReservations).mockResolvedValue([activeReservation]);

    render(<AdminUsersPage token="token" onUnauthorized={vi.fn()} />);

    await screen.findAllByText("Иванов Иван");
    fireEvent.click(screen.getByRole("button", { name: /Брони/i }));

    expect(await screen.findByText("Основная парковка")).toBeInTheDocument();
    expect(screen.getByText("GROUND / A01")).toBeInTheDocument();
  });

  it("does not create a reservation for a past period", async () => {
    const { container } = render(<AdminUsersPage token="token" onUnauthorized={vi.fn()} />);

    await screen.findAllByText("Иванов Иван");
    fireEvent.click(screen.getByRole("button", { name: /Брони/i }));

    await screen.findByDisplayValue("A111AA36");
    await screen.findByDisplayValue("A01");

    const periodInputs = container.querySelectorAll<HTMLInputElement>('input[type="datetime-local"]');
    fireEvent.change(periodInputs[0], { target: { value: "2020-01-01T09:00" } });
    fireEvent.change(periodInputs[1], { target: { value: "2020-01-01T12:00" } });

    expect(screen.getByText("Нельзя выбрать время, которое уже прошло")).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /Создать бронь/i })).toBeDisabled();
    expect(api.adminCreateUserReservation).not.toHaveBeenCalled();
  });
});
