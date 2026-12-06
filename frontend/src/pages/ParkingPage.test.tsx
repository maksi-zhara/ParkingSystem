import { fireEvent, render, screen, waitFor, within } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { api, ApiClientError } from "../api/client";
import { ParkingPage } from "./ParkingPage";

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
      availableParkingLots: vi.fn(),
      vehicles: vi.fn(),
      adminUsers: vi.fn(),
      adminUserVehicles: vi.fn(),
      adminParkingSpotReservation: vi.fn(),
      adminCreateUserReservation: vi.fn(),
      adminCancelUserReservation: vi.fn(),
      parkingLotLayout: vi.fn(),
      levelAvailability: vi.fn(),
      createReservation: vi.fn()
    }
  };
});

const parkingLot = {
  id: "lot-1",
  code: "MAIN",
  name: "Главная парковка",
  address: "Учебный корпус",
  defaultLot: true,
  active: true
};

const parkingLayout = {
  parkingLotId: "lot-1",
  parkingLotCode: "MAIN",
  parkingLotName: "Главная парковка",
  address: "Учебный корпус",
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

const availability = {
  parkingLevelId: "level-1",
  startsAt: "2026-05-25T09:00:00+03:00",
  endsAt: "2026-05-25T12:00:00+03:00",
  spots: [
    {
      ...parkingLayout.levels[0].spots[0],
      availabilityStatus: "AVAILABLE" as const
    }
  ]
};

const occupiedAvailability = {
  ...availability,
  spots: [
    {
      ...parkingLayout.levels[0].spots[0],
      availabilityStatus: "OCCUPIED" as const,
      reason: "Parking spot is occupied for selected period"
    }
  ]
};

const adminUser = {
  id: "user-1",
  email: "teacher@example.com",
  fullName: "Иванов Иван",
  roles: ["TEACHER" as const],
  parkingLotIds: ["lot-1"]
};

const adminVehicle = {
  id: "vehicle-user-1",
  licensePlate: "C111CC36",
  widthMeters: 1.8,
  lengthMeters: 4.4,
  heightMeters: 1.5,
  active: true
};

const regularVehicle = {
  id: "vehicle-1",
  licensePlate: "A111AA36",
  widthMeters: 1.8,
  lengthMeters: 4.4,
  heightMeters: 1.5,
  active: true
};

const reservationResponse = {
  id: "reservation-1",
  userId: "user-1",
  vehicleId: "vehicle-user-1",
  parkingSpotId: "spot-1",
  startsAt: "2026-06-04T09:00:00+03:00",
  endsAt: "2026-06-04T12:00:00+03:00",
  status: "RESERVED" as const,
  createdAt: "2026-06-03T10:00:00+03:00"
};

describe("ParkingPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.mocked(api.availableParkingLots).mockResolvedValue([parkingLot]);
    vi.mocked(api.vehicles).mockResolvedValue([]);
    vi.mocked(api.adminUsers).mockResolvedValue([adminUser]);
    vi.mocked(api.adminUserVehicles).mockResolvedValue([adminVehicle]);
    vi.mocked(api.adminParkingSpotReservation).mockResolvedValue({
      parkingSpotId: "spot-1",
      startsAt: "2026-06-04T09:00:00+03:00",
      endsAt: "2026-06-04T12:00:00+03:00",
      reservation: null
    });
    vi.mocked(api.adminCreateUserReservation).mockResolvedValue(reservationResponse);
    vi.mocked(api.adminCancelUserReservation).mockResolvedValue({
      ...reservationResponse,
      status: "CANCELLED" as const,
      cancelledAt: "2026-06-03T10:30:00+03:00",
      cancelReason: "Отменено администратором через схему парковки",
      vehicleLicensePlate: "C111CC36",
      parkingSpotCode: "A01",
      parkingLevelId: "level-1",
      parkingLevelCode: "GROUND"
    });
    vi.mocked(api.parkingLotLayout).mockResolvedValue(parkingLayout);
    vi.mocked(api.levelAvailability).mockResolvedValue(availability);
  });

  it("lets parking admin check availability without selecting a vehicle", async () => {
    render(<ParkingPage token="token" isAdmin={true} onUnauthorized={vi.fn()} />);

    expect(await screen.findByText("Наземный уровень")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: /Проверить/i }));

    await waitFor(() => {
      expect(api.levelAvailability).toHaveBeenCalledWith(
        "token",
        "level-1",
        undefined,
        expect.any(String),
        expect.any(String)
      );
    });
    expect(await screen.findByText("Доступность обновлена")).toBeInTheDocument();
  });

  it("lets parking admin create a reservation for selected user from a free map spot", async () => {
    render(<ParkingPage token="token" isAdmin={true} onUnauthorized={vi.fn()} />);

    expect(await screen.findByText("Наземный уровень")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: /Проверить/i }));
    await screen.findByText("Доступность обновлена");

    fireEvent.click(screen.getByTitle("A01: Свободно"));

    expect(await screen.findByText("Бронь за пользователя")).toBeInTheDocument();
    expect(await screen.findByText("C111CC36")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: /Забронировать на пользователя/i }));

    await waitFor(() => {
      expect(api.adminCreateUserReservation).toHaveBeenCalledWith(
        "token",
        "user-1",
        expect.objectContaining({
          vehicleId: "vehicle-user-1",
          parkingSpotId: "spot-1"
        })
      );
    });
  });

  it("lets parking admin inspect and cancel occupied map spot reservation", async () => {
    vi.mocked(api.levelAvailability).mockResolvedValue(occupiedAvailability);
    vi.mocked(api.adminParkingSpotReservation).mockResolvedValue({
      parkingSpotId: "spot-1",
      startsAt: "2026-06-04T09:00:00+03:00",
      endsAt: "2026-06-04T12:00:00+03:00",
      reservation: {
        reservationId: "reservation-1",
        status: "RESERVED",
        startsAt: "2026-06-04T09:00:00+03:00",
        endsAt: "2026-06-04T12:00:00+03:00",
        userId: "user-1",
        userFullName: "Иванов Иван",
        userEmail: "teacher@example.com",
        vehicleId: "vehicle-user-1",
        vehicleLicensePlate: "C111CC36",
        parkingSpotId: "spot-1",
        parkingSpotCode: "A01",
        parkingLevelId: "level-1",
        parkingLevelCode: "GROUND"
      }
    });

    render(<ParkingPage token="token" isAdmin={true} onUnauthorized={vi.fn()} />);

    expect(await screen.findByText("Наземный уровень")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: /Проверить/i }));
    await screen.findByText("Доступность обновлена");

    fireEvent.click(screen.getByTitle("A01: Занято"));

    expect(await screen.findByText("Текущая бронь")).toBeInTheDocument();
    expect(screen.getByText("Иванов Иван")).toBeInTheDocument();
    expect(screen.getByText("teacher@example.com")).toBeInTheDocument();
    expect(screen.getByText("C111CC36")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: /Отменить бронь/i }));

    await waitFor(() => {
      expect(api.adminCancelUserReservation).toHaveBeenCalledWith(
        "token",
        "user-1",
        "reservation-1",
        "Отменено администратором через схему парковки"
      );
    });
  });

  it("requires a vehicle for regular users before checking availability", async () => {
    render(<ParkingPage token="token" isAdmin={false} onUnauthorized={vi.fn()} />);

    expect(await screen.findByText("Наземный уровень")).toBeInTheDocument();

    fireEvent.click(screen.getByRole("button", { name: /Проверить/i }));

    const dialog = await screen.findByRole("alertdialog", { name: "Не все данные выбраны" });
    expect(within(dialog).getByText("Выберите парковку, уровень и автомобиль")).toBeInTheDocument();
    expect(within(dialog).getByText("Проверьте, что выбрана парковка и уровень.")).toBeInTheDocument();
    expect(api.levelAvailability).not.toHaveBeenCalled();
  });

  it("shows period error only after trying to check availability", async () => {
    const { container } = render(<ParkingPage token="token" isAdmin={true} onUnauthorized={vi.fn()} />);

    expect(await screen.findByText("Наземный уровень")).toBeInTheDocument();

    const periodInputs = container.querySelectorAll<HTMLInputElement>('input[type="datetime-local"]');
    fireEvent.change(periodInputs[0], { target: { value: "2020-01-01T09:00" } });
    fireEvent.change(periodInputs[1], { target: { value: "2020-01-01T12:00" } });

    expect(screen.queryByText("Нельзя выбрать время, которое уже прошло")).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: /Проверить/i }));

    const dialog = await screen.findByRole("alertdialog", { name: "Выберите будущее время" });
    expect(within(dialog).getByText("Нельзя выбрать время, которое уже прошло")).toBeInTheDocument();
    expect(within(dialog).getByText("Поставьте начало бронирования позже текущего времени.")).toBeInTheDocument();
    expect(api.levelAvailability).not.toHaveBeenCalled();
  });

  it("shows booking error dialog with tips when selected spot becomes occupied", async () => {
    vi.mocked(api.vehicles).mockResolvedValue([regularVehicle]);
    vi.mocked(api.createReservation).mockRejectedValue(
      new ApiClientError(409, "Parking spot is occupied for selected period")
    );

    render(<ParkingPage token="token" isAdmin={false} onUnauthorized={vi.fn()} />);

    expect(await screen.findByText("Наземный уровень")).toBeInTheDocument();
    fireEvent.click(screen.getByRole("button", { name: /Проверить/i }));
    await screen.findByText("Доступность обновлена");

    fireEvent.click(screen.getByTitle("A01: Свободно"));
    fireEvent.click(screen.getByRole("button", { name: /^Забронировать$/i }));

    const dialog = await screen.findByRole("alertdialog", { name: "Место уже занято" });
    expect(within(dialog).getByText("Парковочное место уже занято на выбранный период")).toBeInTheDocument();
    expect(within(dialog).getByText("Выберите другое свободное место или измените время начала и окончания.")).toBeInTheDocument();

    fireEvent.click(within(dialog).getByRole("button", { name: "Понятно, закрыть" }));

    await waitFor(() => {
      expect(screen.queryByRole("alertdialog")).not.toBeInTheDocument();
    });
  });
});
