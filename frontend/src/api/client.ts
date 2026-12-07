import type {
  ApiErrorResponse,
  AdminParkingSpotReservationDetails,
  AdminUser,
  AuthResponse,
  CreateReservationRequest,
  CurrentUser,
  LoginRequest,
  ParkingLayoutElement,
  ParkingLayoutElementRequest,
  ParkingLayout,
  ParkingLevel,
  ParkingLevelAvailability,
  ParkingLevelRequest,
  ParkingLot,
  ParkingLotRequest,
  RegisterRequest,
  Reservation,
  ReservationResponse,
  ParkingSpot,
  ParkingSpotRequest,
  UpdateReservationPeriodRequest,
  UpdateUserParkingAccessRequest,
  Vehicle,
  VehicleRequest
} from "../types";

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL ?? "";

interface RequestOptions {
  method?: string;
  body?: unknown;
  token?: string;
  signal?: AbortSignal;
}

export class ApiClientError extends Error {
  readonly status: number;
  readonly details?: ApiErrorResponse;

  constructor(status: number, message: string, details?: ApiErrorResponse) {
    super(message);
    this.name = "ApiClientError";
    this.status = status;
    this.details = details;
  }
}

const STATUS_MESSAGES: Record<number, string> = {
  0: "Не удалось подключиться к серверу",
  400: "Некорректный запрос",
  401: "Требуется вход в систему",
  403: "Недостаточно прав для выполнения операции",
  404: "Ресурс не найден",
  409: "Конфликт данных",
  500: "Внутренняя ошибка сервера"
};

async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const headers = new Headers();

  if (options.body !== undefined) {
    headers.set("Content-Type", "application/json");
  }

  if (options.token) {
    headers.set("Authorization", `Bearer ${options.token}`);
  }

  let response: Response;

  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method: options.method ?? "GET",
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
      signal: options.signal
    });
  } catch {
    throw new ApiClientError(0, STATUS_MESSAGES[0]);
  }

  if (!response.ok) {
    let details: ApiErrorResponse | undefined;

    try {
      details = await response.json();
    } catch {
      details = undefined;
    }

    const message = normalizeApiErrorMessage(response.status, details?.message);
    throw new ApiClientError(response.status, message, details);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return response.json() as Promise<T>;
}

export function normalizeApiErrorMessage(status: number, message?: string): string {
  if (!message?.trim()) {
    return STATUS_MESSAGES[status] ?? "Не удалось выполнить запрос";
  }

  const trimmedMessage = message.trim();
  if (/[А-Яа-яЁё]/.test(trimmedMessage)) {
    return trimmedMessage;
  }

  if (trimmedMessage.includes("Invalid email or password")) {
    return "Неверный email или пароль";
  }
  if (trimmedMessage.includes("already exists")) {
    return "Такая запись уже существует";
  }
  if (trimmedMessage.includes("not found")) {
    return "Запись не найдена";
  }
  if (trimmedMessage.includes("already reserved")) {
    return "Парковочное место уже занято на выбранный период";
  }
  if (trimmedMessage.includes("must be within parking working hours")) {
    return "Период должен попадать в рабочее время парковки";
  }
  if (trimmedMessage.includes("does not fit")) {
    return "Парковочное место не подходит по габаритам выбранного автомобиля";
  }
  if (trimmedMessage.includes("JSON")) {
    return "Некорректный формат данных";
  }

  return STATUS_MESSAGES[status] ?? "Не удалось выполнить запрос";
}

function query(params: Record<string, string | undefined>): string {
  const searchParams = new URLSearchParams();

  Object.entries(params).forEach(([key, value]) => {
    if (value) {
      searchParams.set(key, value);
    }
  });

  return searchParams.toString();
}

export const api = {
  login: (payload: LoginRequest) =>
    request<AuthResponse>("/api/auth/login", {
      method: "POST",
      body: payload
    }),

  register: (payload: RegisterRequest) =>
    request<AuthResponse>("/api/auth/register", {
      method: "POST",
      body: payload
    }),

  currentUser: (token: string) =>
    request<CurrentUser>("/api/auth/me", {
      token
    }),

  vehicles: (token: string) =>
    request<Vehicle[]>("/api/vehicles", {
      token
    }),

  createVehicle: (token: string, payload: VehicleRequest) =>
    request<Vehicle>("/api/vehicles", {
      method: "POST",
      token,
      body: payload
    }),

  updateVehicle: (token: string, vehicleId: string, payload: VehicleRequest) => request<Vehicle>(`/api/vehicles/${vehicleId}`, { method: "PATCH", token, body: payload }),

  deactivateVehicle: (token: string, vehicleId: string) =>
    request<Vehicle>(`/api/vehicles/${vehicleId}/deactivate`, {
      method: "POST",
      token
    }),

  activeReservations: (token: string) =>
    request<Reservation[]>("/api/reservations/my/active", {
      token
    }),

  reservationHistory: (token: string) =>
    request<Reservation[]>("/api/reservations/my/history", {
      token
    }),

  cancelReservation: (token: string, reservationId: string, cancelReason?: string) =>
    request<Reservation>(`/api/reservations/${reservationId}/cancel`, {
      method: "POST",
      token,
      body: { cancelReason: cancelReason?.trim() || null }
    }),

  updateReservationPeriod: (token: string, reservationId: string, payload: UpdateReservationPeriodRequest) =>
    request<ReservationResponse>(`/api/reservations/${reservationId}/period`, {
      method: "PATCH",
      token,
      body: payload
    }),

  createReservation: (token: string, payload: CreateReservationRequest) =>
    request<ReservationResponse>("/api/reservations", {
      method: "POST",
      token,
      body: payload
    }),

  defaultLayout: (token: string) =>
    request<ParkingLayout>("/api/parking-lots/default/layout", {
      token
    }),

  availableParkingLots: (token: string) =>
    request<ParkingLot[]>("/api/parking-lots/available", {
      token
    }),

  parkingLotLayout: (token: string, parkingLotId: string) =>
    request<ParkingLayout>(`/api/parking-lots/${parkingLotId}/layout`, {
      token
    }),

  adminParkingLots: (token: string) =>
    request<ParkingLot[]>("/api/admin/parking-lots", {
      token
    }),

  adminParkingLotLayout: (token: string, parkingLotId: string) =>
    request<ParkingLayout>(`/api/admin/parking-lots/${parkingLotId}/layout`, {
      token
    }),

  adminUsers: (token: string) =>
    request<AdminUser[]>("/api/admin/users", {
      token
    }),

  updateUserParkingAccess: (token: string, userId: string, payload: UpdateUserParkingAccessRequest) =>
    request<AdminUser>(`/api/admin/users/${userId}/parking-lots`, {
      method: "PUT",
      token,
      body: payload
    }),

  adminUserVehicles: (token: string, userId: string) =>
    request<Vehicle[]>(`/api/admin/users/${userId}/vehicles`, {
      token
    }),

  adminCreateUserVehicle: (token: string, userId: string, payload: VehicleRequest) =>
    request<Vehicle>(`/api/admin/users/${userId}/vehicles`, {
      method: "POST",
      token,
      body: payload
    }),

  adminUpdateUserVehicle: (token: string, userId: string, vehicleId: string, payload: Partial<VehicleRequest>) =>
    request<Vehicle>(`/api/admin/users/${userId}/vehicles/${vehicleId}`, {
      method: "PATCH",
      token,
      body: payload
    }),

  adminDeactivateUserVehicle: (token: string, userId: string, vehicleId: string) =>
    request<Vehicle>(`/api/admin/users/${userId}/vehicles/${vehicleId}/deactivate`, {
      method: "POST",
      token
    }),

  adminUserActiveReservations: (token: string, userId: string) =>
    request<Reservation[]>(`/api/admin/users/${userId}/reservations/active`, {
      token
    }),

  adminUserReservationHistory: (token: string, userId: string) =>
    request<Reservation[]>(`/api/admin/users/${userId}/reservations/history`, {
      token
    }),

  adminCreateUserReservation: (token: string, userId: string, payload: CreateReservationRequest) =>
    request<ReservationResponse>(`/api/admin/users/${userId}/reservations`, {
      method: "POST",
      token,
      body: payload
    }),

  adminCancelUserReservation: (token: string, userId: string, reservationId: string, cancelReason?: string) =>
    request<Reservation>(`/api/admin/users/${userId}/reservations/${reservationId}/cancel`, {
      method: "POST",
      token,
      body: { cancelReason: cancelReason?.trim() || null }
    }),

  adminUpdateUserReservationPeriod: (
    token: string,
    userId: string,
    reservationId: string,
    payload: UpdateReservationPeriodRequest
  ) =>
    request<ReservationResponse>(`/api/admin/users/${userId}/reservations/${reservationId}/period`, {
      method: "PATCH",
      token,
      body: payload
    }),

  adminParkingSpotReservation: (
    token: string,
    parkingSpotId: string,
    startsAt: string,
    endsAt: string
  ) =>
    request<AdminParkingSpotReservationDetails>(
      `/api/admin/parking-spots/${parkingSpotId}/reservation?${query({
        startsAt,
        endsAt
      })}`,
      { token }
    ),

  levelAvailability: (
    token: string,
    parkingLevelId: string,
    vehicleId: string | undefined,
    startsAt: string,
    endsAt: string
  ) =>
    request<ParkingLevelAvailability>(
      `/api/parking/levels/${parkingLevelId}/availability?${query({
        vehicleId,
        startsAt,
        endsAt
      })}`,
      { token }
    ),

  updateParkingLot: (token: string, parkingLotId: string, payload: ParkingLotRequest) =>
    request<ParkingLot>(`/api/admin/parking-lots/${parkingLotId}`, {
      method: "PATCH",
      token,
      body: payload
    }),

  deleteParkingLot: (token: string, parkingLotId: string) =>
    request<void>(`/api/admin/parking-lots/${parkingLotId}`, {
      method: "DELETE",
      token
    }),

  createParkingLot: (token: string, payload: ParkingLotRequest) =>
    request<ParkingLot>("/api/admin/parking-lots", {
      method: "POST",
      token,
      body: payload
    }),

  createParkingLevel: (token: string, parkingLotId: string, payload: ParkingLevelRequest) =>
    request<ParkingLevel>(`/api/admin/parking-lots/${parkingLotId}/levels`, {
      method: "POST",
      token,
      body: payload
    }),

  updateParkingLevel: (token: string, parkingLevelId: string, payload: Partial<ParkingLevelRequest>) =>
    request<ParkingLevel>(`/api/admin/parking-levels/${parkingLevelId}`, {
      method: "PATCH",
      token,
      body: payload
    }),

  deleteParkingLevel: (token: string, parkingLevelId: string) =>
    request<void>(`/api/admin/parking-levels/${parkingLevelId}`, {
      method: "DELETE",
      token
    }),

  createParkingSpot: (token: string, parkingLevelId: string, payload: ParkingSpotRequest) =>
    request<ParkingSpot>(`/api/admin/parking-levels/${parkingLevelId}/spots`, {
      method: "POST",
      token,
      body: payload
    }),

  updateParkingSpot: (token: string, parkingSpotId: string, payload: Partial<ParkingSpotRequest>) =>
    request<ParkingSpot>(`/api/admin/parking-spots/${parkingSpotId}`, {
      method: "PATCH",
      token,
      body: payload
    }),

  deleteParkingSpot: (token: string, parkingSpotId: string) =>
    request<void>(`/api/admin/parking-spots/${parkingSpotId}`, {
      method: "DELETE",
      token
    }),

  createParkingLayoutElement: (token: string, parkingLevelId: string, payload: ParkingLayoutElementRequest) =>
    request<ParkingLayoutElement>(`/api/admin/parking-levels/${parkingLevelId}/layout-elements`, {
      method: "POST",
      token,
      body: payload
    }),

  updateParkingLayoutElement: (token: string, elementId: string, payload: Partial<ParkingLayoutElementRequest>) =>
    request<ParkingLayoutElement>(`/api/admin/parking-layout-elements/${elementId}`, {
      method: "PATCH",
      token,
      body: payload
    }),

  deleteParkingLayoutElement: (token: string, elementId: string) =>
    request<void>(`/api/admin/parking-layout-elements/${elementId}`, {
      method: "DELETE",
      token
    })
};
