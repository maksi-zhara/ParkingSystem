import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { api } from "../api/client";
import { AdminParkingPage } from "./AdminParkingPage";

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
      adminParkingLotLayout: vi.fn(),
      updateParkingSpot: vi.fn(),
      updateParkingLayoutElement: vi.fn()
    }
  };
});

const parkingLot = {
  id: "lot-1",
  code: "MAIN",
  name: "Основная парковка",
  address: "Учебный корпус",
  defaultLot: true,
  active: true
};

const parkingLayout = {
  parkingLotId: "lot-1",
  parkingLotCode: "MAIN",
  parkingLotName: "Основная парковка",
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
      elements: [
        {
          id: "element-1",
          elementType: "ROAD" as const,
          label: "Проезд",
          x: 20,
          y: 20,
          displayWidth: 24,
          displayHeight: 8,
          rotationDeg: 0,
          sortOrder: 0,
          active: true
        }
      ],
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

describe("AdminParkingPage", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    Object.defineProperty(HTMLElement.prototype, "setPointerCapture", {
      configurable: true,
      value: vi.fn()
    });
    vi.mocked(api.adminParkingLots).mockResolvedValue([parkingLot]);
    vi.mocked(api.adminParkingLotLayout).mockResolvedValue(parkingLayout);
    vi.mocked(api.updateParkingSpot).mockResolvedValue({
      ...parkingLayout.levels[0].spots[0],
      rotationDeg: 30
    });
    vi.mocked(api.updateParkingLayoutElement).mockResolvedValue({
      ...parkingLayout.levels[0].elements[0],
      rotationDeg: -30
    });
  });

  it("rotates a spot cumulatively from the context menu", async () => {
    render(<AdminParkingPage token="token" onUnauthorized={vi.fn()} />);

    const spotButton = await screen.findByTitle("A01");
    fireEvent.contextMenu(spotButton, { clientX: 120, clientY: 160 });

    expect(screen.queryByRole("button", { name: /Редактировать/i })).not.toBeInTheDocument();

    const rotateClockwise = screen.getByRole("button", { name: /Повернуть \+15°/i });
    fireEvent.click(rotateClockwise);
    fireEvent.click(rotateClockwise);

    await waitFor(() => {
      expect(screen.getAllByLabelText("Поворот, град.")[0]).toHaveValue(30);
    });
    expect(screen.getByRole("button", { name: /Повернуть \+15°/i })).toBeInTheDocument();

    expect(spotButton).toHaveClass("parking-spot--selected");

    fireEvent.click(screen.getByRole("button", { name: /^Сохранить$/i }));

    await waitFor(() => {
      expect(api.updateParkingSpot).toHaveBeenCalledWith(
        "token",
        "spot-1",
        expect.objectContaining({
          rotationDeg: 30
        })
      );
    });
    await waitFor(() => {
      expect(screen.getByTitle("A01")).not.toHaveClass("parking-spot--selected");
    });
  });

  it("rotates a selected spot by dragging the rotation handle", async () => {
    render(<AdminParkingPage token="token" onUnauthorized={vi.fn()} />);

    const spotButton = await screen.findByTitle("A01");
    const map = screen.getByLabelText(/Схема уровня/i);
    Object.defineProperty(map, "getBoundingClientRect", {
      configurable: true,
      value: () => ({
        x: 0,
        y: 0,
        left: 0,
        top: 0,
        right: 100,
        bottom: 100,
        width: 100,
        height: 100,
        toJSON: () => undefined
      })
    });

    fireEvent.click(spotButton);

    const rotateHandle = screen.getAllByTitle("Повернуть мышью")[0];
    fireEvent.pointerDown(rotateHandle, { button: 0, pointerId: 1, clientX: 60, clientY: 50 });
    fireEvent.pointerMove(map, { pointerId: 1, clientX: 50, clientY: 60 });
    fireEvent.pointerUp(map, { pointerId: 1 });

    await waitFor(() => {
      expect(screen.getAllByLabelText("Поворот, град.")[0]).toHaveValue(90);
    });
  });

  it("saves a rotated layout element from the context menu and clears selection", async () => {
    render(<AdminParkingPage token="token" onUnauthorized={vi.fn()} />);

    const elementButton = await screen.findByTitle("Проезд");
    fireEvent.contextMenu(elementButton, { clientX: 180, clientY: 200 });

    const rotateCounterClockwise = screen.getByRole("button", { name: /Повернуть -15°/i });
    fireEvent.click(rotateCounterClockwise);
    fireEvent.click(rotateCounterClockwise);

    await waitFor(() => {
      expect(screen.getAllByLabelText("Поворот, град.")[1]).toHaveValue(-30);
    });
    expect(elementButton).toHaveClass("layout-element--selected");

    fireEvent.click(screen.getByRole("button", { name: /^Сохранить$/i }));

    await waitFor(() => {
      expect(api.updateParkingLayoutElement).toHaveBeenCalledWith(
        "token",
        "element-1",
        expect.objectContaining({
          rotationDeg: -30
        })
      );
    });
    await waitFor(() => {
      expect(screen.getByTitle("Проезд")).not.toHaveClass("layout-element--selected");
    });
  });
});
