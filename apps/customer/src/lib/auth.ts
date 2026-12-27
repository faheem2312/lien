export interface AccountSummary {
  id: string;
  email: string;
  fullName: string;
  role: "CUSTOMER" | "PARTNER" | "ADMIN";
  status: string;
}

const TOKEN_KEY = "lien_customer_token";
const ACCOUNT_KEY = "lien_customer_account";

export function saveSession(token: string, account: AccountSummary): void {
  if (typeof window === "undefined") return;
  localStorage.setItem(TOKEN_KEY, token);
  localStorage.setItem(ACCOUNT_KEY, JSON.stringify(account));
}

export function getToken(): string | null {
  if (typeof window === "undefined") return null;
  return localStorage.getItem(TOKEN_KEY);
}

export function getAccount(): AccountSummary | null {
  if (typeof window === "undefined") return null;
  const raw = localStorage.getItem(ACCOUNT_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as AccountSummary;
  } catch {
    return null;
  }
}

export function clearSession(): void {
  if (typeof window === "undefined") return;
  localStorage.removeItem(TOKEN_KEY);
  localStorage.removeItem(ACCOUNT_KEY);
}