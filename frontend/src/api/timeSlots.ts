import { apiFetch } from './client';
import type {
  CreateTimeSlotRequest,
  GenerateTimeSlotsRequest,
  PageResponse,
  TimeSlotResponse,
} from '../types/domain';

export interface ListTimeSlotsParams {
  resourceId?: number;
  from?: string;
  to?: string;
  availableOnly?: boolean;
  page?: number;
  size?: number;
}

export function listTimeSlots(params: ListTimeSlotsParams = {}): Promise<PageResponse<TimeSlotResponse>> {
  const qs = new URLSearchParams();
  if (params.resourceId !== undefined) qs.set('resourceId', String(params.resourceId));
  if (params.from) qs.set('from', params.from);
  if (params.to) qs.set('to', params.to);
  if (params.availableOnly !== undefined) qs.set('availableOnly', String(params.availableOnly));
  if (params.page !== undefined) qs.set('page', String(params.page));
  if (params.size !== undefined) qs.set('size', String(params.size));
  const suffix = qs.toString() ? `?${qs.toString()}` : '';
  return apiFetch<PageResponse<TimeSlotResponse>>(`/time-slots${suffix}`);
}

export function createTimeSlot(resourceId: number, payload: CreateTimeSlotRequest): Promise<TimeSlotResponse> {
  return apiFetch<TimeSlotResponse>(`/resources/${resourceId}/time-slots`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function generateTimeSlots(
  resourceId: number,
  payload: GenerateTimeSlotsRequest,
): Promise<TimeSlotResponse[]> {
  return apiFetch<TimeSlotResponse[]>(`/resources/${resourceId}/time-slots/generate`, {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}
