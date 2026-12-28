"use client";

import { LogOut } from "lucide-react";
import type { AccountSummary } from "@/lib/auth";

export function Navbar({
  account,
  onLogout,
}: {
  account: AccountSummary | null;
  onLogout: () => void;
}) {
  return (
    <header className="sticky top-0 z-20 border-b border-slate-800/80 bg-[#070d18]/85 backdrop-blur">
      <div className="mx-auto flex max-w-6xl items-center justify-between px-4 py-3.5 sm:px-6">
        <div className="flex items-center gap-3">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-emerald-500 text-sm font-black text-slate-950">
            L
          </div>
          <div>
            <p className="text-base font-bold tracking-wider text-white">LIEN</p>
            <p className="text-[11px] text-slate-400">One platform. Every connection.</p>
          </div>
        </div>

        {account && (
          <div className="flex items-center gap-3">
            <div className="hidden text-right sm:block">
              <p className="text-sm font-medium text-slate-100">{account.fullName}</p>
              <p className="text-xs text-emerald-400">{account.role}</p>
            </div>
            <button
              onClick={onLogout}
              className="flex items-center gap-1.5 rounded-lg border border-slate-700 bg-slate-900 px-3 py-1.5 text-xs font-medium text-slate-200 transition hover:border-slate-500 hover:bg-slate-800"
            >
              <LogOut className="h-3.5 w-3.5" />
              Sign out
            </button>
          </div>
        )}
      </div>
    </header>
  );
}