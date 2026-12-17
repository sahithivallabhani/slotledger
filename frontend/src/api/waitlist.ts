import { apiFetch } from './client';
import type { PageResponse, SlotStatus, WaitlistEntryResponse } from '../types/domain';

export function joinWaitlist(timeSlotId: number): Promise<WaitlistEntryResponse> {
  return apiFetch<WaitlistEntryResponse>('/waitlist', {
    method: 'POST',
    body: JSON.stringify({ timeSlotId }),
  });
}

export function listMyWaitlist(
  status?: SlotStatus,
  page = 0,
  size = 20,
): Promise<PageResponse<WaitlistEntryResponse>> {
  const qs = new URLSearchParams({ page: String(page), size: String(size) });
  if (status) qs.set('status', status);
  return apiFetch<PageResponse<WaitlistEntryResponse>>(`/waitlist/me?${qs.toString()}`);
}

export function cancelWaitlist(entryId: number): Promise<WaitlistEntryResponse> {
  return apiFetch<WaitlistEntryResponse>(`/waitlist/${entryId}`, {
    method: 'DELETE',
  });
}
