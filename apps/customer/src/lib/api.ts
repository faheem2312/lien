import { getToken } from "./auth";

export interface ApiErrorShape {
  code?: string;
  message?: string;
  requestId?: string;
}

export async function apiRequest<T>(
  path: string,
  options: RequestInit = {}
): Promise<T> {
  const token = getToken();
  const headers = new Headers(options.headers);
  if (!headers.has("Content-Type") && options.body) {
    headers.set("Content-Type", "application/json");
  }
  if (token && !headers.has("Authorization")) {
    headers.set("Authorization", `Bearer ${token}`);
  }

  const res = await fetch(path, { ...options, headers });

  if (!res.ok) {
    let errMsg = `Request failed (${res.status})`;
    try {
      const data = (await res.json()) as ApiErrorShape;
      if (data?.message) errMsg = data.message;
    } catch {
      // Fallback to status text
    }
    throw new Error(errMsg);
  }

  if (res.status === 204) return undefined as T;
  return (await res.json()) as T;
}

export function formatMoney(amountMinor: number, currency = "INR"): string {
  const value = (amountMinor / 100).toFixed(2);
  return currency === "INR" ? `₹${value}` : `${value} ${currency}`;
}

export function makeIdempotencyKey(prefix: string): string {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`;
}