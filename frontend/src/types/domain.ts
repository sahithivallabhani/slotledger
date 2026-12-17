export type UserRole = 'USER' | 'MANAGER' | 'ADMIN';

export type SlotStatus = 'BOOKED' | 'WAITLISTED' | 'PROMOTED' | 'CANCELLED' | 'EXPIRED';

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface UserSummaryResponse {
  id: number;
  email: string;
  fullName: string;
  role: UserRole;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserSummaryResponse;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  email: string;
  fullName: string;
  password: string;
}

export interface ResourceResponse {
  id: number;
  code: string;
  name: string;
  description: string | null;
  defaultCapacity: number;
  active: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface CreateResourceRequest {
  code: string;
  name: string;
  description?: string;
  defaultCapacity: number;
}

export interface TimeSlotResponse {
  id: number;
  resourceId: number;
  resourceCode: string;
  startAt: string;
  endAt: string;
  capacity: number;
  bookedCount: number;
  availableSpots: number;
}

export interface CreateTimeSlotRequest {
  startAt: string;
  endAt: string;
  capacity?: number;
}

export interface GenerateTimeSlotsRequest {
  from: string;
  to: string;
  slotDurationMinutes: number;
  capacity?: number;
}

export interface BookingResponse {
  id: number;
  timeSlotId: number;
  resourceId: number;
  resourceCode: string;
  slotStartAt: string;
  slotEndAt: string;
  userId: number;
  status: SlotStatus;
  idempotencyKey: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface WaitlistEntryResponse {
  id: number;
  timeSlotId: number;
  resourceId: number;
  resourceCode: string;
  slotStartAt: string;
  slotEndAt: string;
  userId: number;
  status: SlotStatus;
  fairnessScore: number;
  position: number | null;
  promotedAt: string | null;
  createdAt: string;
  updatedAt: string;
}
