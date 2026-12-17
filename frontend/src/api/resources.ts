import { apiFetch } from './client';
import type { CreateResourceRequest, PageResponse, ResourceResponse } from '../types/domain';

export interface ListResourcesParams {
  active?: boolean;
  query?: string;
  page?: number;
  size?: number;
}

export function listResources(params: ListResourcesParams = {}): Promise<PageResponse<ResourceResponse>> {
  const qs = new URLSearchParams();
  if (params.active !== undefined) qs.set('active', String(params.active));
  if (params.query) qs.set('query', params.query);
  if (params.page !== undefined) qs.set('page', String(params.page));
  if (params.size !== undefined) qs.set('size', String(params.size));
  const suffix = qs.toString() ? `?${qs.toString()}` : '';
  return apiFetch<PageResponse<ResourceResponse>>(`/resources${suffix}`);
}

export function createResource(payload: CreateResourceRequest): Promise<ResourceResponse> {
  return apiFetch<ResourceResponse>('/resources', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}
