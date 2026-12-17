import { apiFetch } from './client';
import type { BookingResponse, PageResponse, SlotStatus } from '../types/domain';

export function createBooking(timeSlotId: number, idempotencyKey: string): Promise<BookingResponse> {
  return apiFetch<BookingResponse>('/bookings', {
    method: 'POST',
    headers: {
      'Idempotency-Key': idempotencyKey,
    },
    body: JSON.stringify({ timeSlotId }),
  });
}

export function listMyBookings(
  status?: SlotStatus,
  page = 0,
  size = 20,
): Promise<PageResponse<BookingResponse>> {
  const qs = new URLSearchParams({ page: String(page), size: String(size) });
  if (status) qs.set('status', status);
  return apiFetch<PageResponse<BookingResponse>>(`/bookings/me?${qs.toString()}`);
}

export function cancelBooking(bookingId: number): Promise<BookingResponse> {
  return apiFetch<BookingResponse>(`/bookings/${bookingId}`, {
    method: 'DELETE',
  });
}
