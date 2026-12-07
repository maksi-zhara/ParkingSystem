export type RoleCode = "TEACHER" | "TECHNICAL_STAFF" | "PARKING_ADMIN";

export type ReservationStatus = "RESERVED" | "CANCELLED" | "COMPLETED" | "EXPIRED";
export type AvailabilityStatus = "AVAILABLE" | "OCCUPIED" | "DOES_NOT_FIT" | "INACTIVE";
export type LevelType = "SURFACE" | "UNDERGROUND" | "MULTI_LEVEL";
export type SpotType = "STANDARD" | "LARGE" | "BUS" | "SERVICE";
export type PlacementType = "PERPENDICULAR" | "PARALLEL" | "BUS" | "SERVICE";
export type LayoutElementType = "ROAD" | "ENTRY" | "EXIT" | "GATE";

export interface CurrentUser {
  id: string;
  email: string;
  fullName: string;
  roles: RoleCode[];
}

export interface AdminUser {
  id: string;
  email: string;
  fullName: string;
  roles: RoleCode[];
  parkingLotIds: string[];
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  user: CurrentUser;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest extends LoginRequest {
  fullName: string;
  phone?: string;
  department?: string;
  roleCode: Extract<RoleCode, "TEACHER" | "TECHNICAL_STAFF">;
}

export interface ApiErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
}

export interface Vehicle {
  id: string;
  licensePlate: string;
  brand?: string;
  model?: string;
  widthMeters: number;
  lengthMeters: number;
  heightMeters?: number;
  active: boolean;
}

export interface VehicleRequest {
  licensePlate: string;
  widthMeters: number;
  lengthMeters: number;
  heightMeters?: number;
}

export interface ParkingSpot {
  id: string;
  code: string;
  zoneCode?: string;
  spotType: SpotType;
  placementType: PlacementType;
  widthMeters: number;
  lengthMeters: number;
  x: number;
  y: number;
  displayWidth: number;
  displayHeight: number;
  rotationDeg: number;
  active: boolean;
}

export interface ParkingLayoutElement {
  id: string;
  elementType: LayoutElementType;
  label?: string;
  x: number;
  y: number;
  displayWidth: number;
  displayHeight: number;
  rotationDeg: number;
  sortOrder: number;
  active: boolean;
}

export interface ParkingLevel {
  id: string;
  code: string;
  name: string;
  levelType: LevelType;
  sortOrder: number;
  schemeWidth: number;
  schemeHeight: number;
  backgroundImageUrl?: string;
  active: boolean;
  spots: ParkingSpot[];
  elements: ParkingLayoutElement[];
}

export interface ParkingLayout {
  parkingLotId: string;
  parkingLotCode: string;
  parkingLotName: string;
  address?: string;
  levels: ParkingLevel[];
}

export interface ParkingLot {
  id: string;
  code: string;
  name: string;
  address?: string;
  defaultLot: boolean;
  active: boolean;
}

export interface ParkingSpotAvailability extends ParkingSpot {
  availabilityStatus: AvailabilityStatus;
  reason?: string;
}

export interface ParkingLevelAvailability {
  parkingLevelId: string;
  vehicleId?: string;
  startsAt: string;
  endsAt: string;
  spots: ParkingSpotAvailability[];
}

export interface ParkingLotRequest {
  code?: string;
  name?: string;
  address?: string;
  defaultLot?: boolean;
  active?: boolean;
}

export interface ParkingLevelRequest {
  code: string;
  name: string;
  levelType: LevelType;
  sortOrder?: number;
  schemeWidth: number;
  schemeHeight: number;
  backgroundImageUrl?: string;
  active?: boolean;
}

export interface ParkingSpotRequest {
  code: string;
  zoneCode?: string;
  spotType: SpotType;
  placementType: PlacementType;
  widthMeters: number;
  lengthMeters: number;
  x: number;
  y: number;
  displayWidth: number;
  displayHeight: number;
  rotationDeg: number;
  active?: boolean;
}

export interface ParkingLayoutElementRequest {
  elementType: LayoutElementType;
  label?: string;
  x: number;
  y: number;
  displayWidth: number;
  displayHeight: number;
  rotationDeg: number;
  sortOrder?: number;
  active?: boolean;
}

export interface Reservation {
  id: string;
  status: ReservationStatus;
  startsAt: string;
  endsAt: string;
  cancelledAt?: string;
  cancelReason?: string;
  createdAt: string;
  vehicleId: string;
  vehicleLicensePlate: string;
  vehicleBrand?: string;
  vehicleModel?: string;
  parkingSpotId: string;
  parkingSpotCode: string;
  parkingLotId?: string;
  parkingLotCode?: string;
  parkingLotName?: string;
  parkingLevelId: string;
  parkingLevelCode: string;
}

export interface ReservationResponse {
  id: string;
  userId: string;
  vehicleId: string;
  parkingSpotId: string;
  startsAt: string;
  endsAt: string;
  status: ReservationStatus;
  cancelledAt?: string;
  cancelReason?: string;
  createdAt: string;
}

export interface AdminParkingSpotReservation {
  reservationId: string;
  status: ReservationStatus;
  startsAt: string;
  endsAt: string;
  userId: string;
  userFullName: string;
  userEmail: string;
  vehicleId: string;
  vehicleLicensePlate: string;
  parkingSpotId: string;
  parkingSpotCode: string;
  parkingLevelId: string;
  parkingLevelCode: string;
}

export interface AdminParkingSpotReservationDetails {
  parkingSpotId: string;
  startsAt: string;
  endsAt: string;
  reservation?: AdminParkingSpotReservation | null;
}

export interface CreateReservationRequest {
  vehicleId: string;
  parkingSpotId: string;
  startsAt: string;
  endsAt: string;
}

export interface UpdateReservationPeriodRequest {
  startsAt: string;
  endsAt: string;
}

export interface UpdateUserParkingAccessRequest {
  parkingLotIds: string[];
}

export interface AuthSession {
  accessToken: string;
  user: CurrentUser;
}
