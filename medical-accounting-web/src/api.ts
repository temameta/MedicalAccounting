import type {
  CreateInventoryItemInput,
  CreateMedicationInput,
  InventoryItem,
  Medication,
  PageResponse,
  ProblemDetail,
} from './types';

const API_BASE = (import.meta.env.VITE_API_BASE_URL ?? '/api/v1').replace(/\/+$/, '');

export class ApiError extends Error {
  readonly status: number;
  readonly problem?: ProblemDetail;

  constructor(message: string, status: number, problem?: ProblemDetail) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.problem = problem;
  }
}

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${API_BASE}${path}`, {
    ...init,
    headers: {
      Accept: 'application/json',
      'Content-Type': 'application/json',
      ...init?.headers,
    },
  });

  if (response.status === 204) {
    return undefined as T;
  }

  const text = await response.text();
  let payload: unknown = null;

  if (text) {
    try {
      payload = JSON.parse(text);
    } catch {
      payload = null;
    }
  }

  if (!response.ok) {
    const problem = (payload ?? undefined) as ProblemDetail | undefined;
    const message = problem?.detail
      || problem?.title
      || `Запрос завершился с ошибкой ${response.status}`;
    throw new ApiError(message, response.status, problem);
  }

  return payload as T;
}

export async function fetchInventory(): Promise<InventoryItem[]> {
  const items: InventoryItem[] = [];
  let page = 0;

  while (true) {
    const response = await request<PageResponse<InventoryItem>>(
      `/inventory?page=${page}&size=100`,
    );
    items.push(...response.content);

    if (!response.hasNext) {
      break;
    }
    page += 1;
  }

  return items;
}

export function createMedication(input: CreateMedicationInput): Promise<Medication> {
  return request<Medication>('/medications', {
    method: 'POST',
    body: JSON.stringify(input),
  });
}

export function addInventoryItem(input: CreateInventoryItemInput): Promise<InventoryItem> {
  return request<InventoryItem>('/inventory', {
    method: 'POST',
    body: JSON.stringify(input),
  });
}

export function decrementInventoryItem(id: string, amount: number): Promise<InventoryItem> {
  return request<InventoryItem>(`/inventory/${id}/decrement`, {
    method: 'POST',
    body: JSON.stringify({ amount }),
  });
}

export function deleteMedication(id: string): Promise<void> {
  return request<void>(`/medications/${id}?cascade=true`, {
    method: 'DELETE',
  });
}

export function errorMessage(error: unknown, fallback: string): string {
  if (error instanceof ApiError) {
    const fieldErrors = error.problem?.errors
      ? Object.values(error.problem.errors).filter(Boolean)
      : [];
    return [error.message, ...fieldErrors].filter(Boolean).join(' ');
  }
  if (error instanceof Error && error.message) {
    return error.message;
  }
  return fallback;
}
