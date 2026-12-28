"use client";

import { useEffect, useState } from "react";
import dynamic from "next/dynamic";
import {
  Bell, Car, Package, ShoppingBasket, Loader2, CheckCircle2, AlertCircle,
  MapPin, Navigation, Clock, Route, Sparkles
} from "lucide-react";
import { Navbar } from "@/components/Navbar";
import { apiRequest, formatMoney, makeIdempotencyKey } from "@/lib/api";
import { clearSession, getAccount, getToken, saveSession, type AccountSummary } from "@/lib/auth";

// MapLibre uses window/WebGL, so load client-side only
const MapPicker = dynamic(() => import("@/components/MapPicker").then((m) => m.MapPicker), {
  ssr: false,
  loading: () => (
    <div className="flex h-[420px] items-center justify-center rounded-2xl border border-slate-800 bg-slate-900/70 text-sm text-slate-400">
      Loading interactive map…
    </div>
  ),
});

type Tab = "ride" | "parcel" | "grocery" | "notifications";
type VehicleType = "BIKE" | "AUTO" | "SEDAN" | "SUV";

interface Coord { lat: number; lon: number }

interface QuoteRes {
  quoteId: string;
  vehicleType: VehicleType;
  distanceKm: number;
  durationMinutes: number;
  estimatedFare: { amountMinor: number; currency: string };
  pickup: Coord;
  destination: Coord;
}

interface RideRes {
  rideId: string;
  vehicleType: VehicleType;
  status: string;
  estimatedFare: { amountMinor: number; currency: string };
  createdAt: string;
}

interface ProductRes {
  id: string;
  storeId: string;
  sku: string;
  name: string;
  category: string;
  price: { amountMinor: number; currency: string };
  stockQty: number;
}

interface NotifRes {
  id: string;
  title: string;
  message: string;
  eventType: string;
  channel: string;
  createdAt: string;
}

const DEFAULT_STORE_ID = "11111111-1111-1111-1111-111111111111";

const VEHICLES: { id: VehicleType; label: string; cap: string }[] = [
  { id: "BIKE", label: "Bike", cap: "15 kg" },
  { id: "AUTO", label: "Auto", cap: "80 kg" },
  { id: "SEDAN", label: "Sedan", cap: "150 kg" },
  { id: "SUV", label: "SUV", cap: "300 kg" },
];

function statusStyle(status: string) {
  if (status === "COMPLETED" || status === "DELIVERED") return "bg-emerald-500/15 text-emerald-300 border-emerald-500/30";
  if (status === "CANCELLED") return "bg-rose-500/15 text-rose-300 border-rose-500/30";
  if (status === "IN_PROGRESS" || status === "OUT_FOR_DELIVERY") return "bg-amber-500/15 text-amber-300 border-amber-500/30";
  return "bg-sky-500/15 text-sky-300 border-sky-500/30";
}

export default function CustomerPortal() {
  const [account, setAccount] = useState<AccountSummary | null>(null);
  const [tab, setTab] = useState<Tab>("ride");
  const [busy, setBusy] = useState(false);
  const [banner, setBanner] = useState<{ kind: "ok" | "err"; text: string } | null>(null);

  // Auth form
  const [mode, setMode] = useState<"login" | "register">("login");
  const [email, setEmail] = useState("alice@lien.local");
  const [password, setPassword] = useState("Password123");
  const [fullName, setFullName] = useState("");

  // Map & quote state
  const [vehicle, setVehicle] = useState<VehicleType>("SEDAN");
  const [selecting, setSelecting] = useState<"pickup" | "destination">("pickup");
  const [pickup, setPickup] = useState<Coord>({ lat: 19.076, lon: 72.8777 });
  const [destination, setDestination] = useState<Coord>({ lat: 19.1663, lon: 72.8526 });
  const [quote, setQuote] = useState<QuoteRes | null>(null);
  const [rides, setRides] = useState<RideRes[]>([]);

  // Parcel extras
  const [recipientName, setRecipientName] = useState("Sam Receiver");
  const [recipientPhone, setRecipientPhone] = useState("9998887776");
  const [weightKg, setWeightKg] = useState("5");
  const [parcelDesc, setParcelDesc] = useState("Books");
  const [lastOtp, setLastOtp] = useState<string | null>(null);

  // Grocery & Notifications
  const [products, setProducts] = useState<ProductRes[]>([]);
  const [cart, setCart] = useState<Record<string, number>>({});
  const [notifs, setNotifs] = useState<NotifRes[]>([]);

  useEffect(() => {
    if (getToken()) setAccount(getAccount());
  }, []);

  useEffect(() => {
    if (!account) return;
    if (tab === "ride") loadRides();
    if (tab === "grocery") loadProducts();
    if (tab === "notifications") loadNotifs();
  }, [account, tab]);

  function notify(kind: "ok" | "err", text: string) {
    setBanner({ kind, text });
  }

  function handleMapPick(coord: Coord) {
    setQuote(null);
    if (selecting === "pickup") {
      setPickup(coord);
      setSelecting("destination");
    } else {
      setDestination(coord);
      setSelecting("pickup");
    }
  }

  async function handleAuth(e: React.FormEvent) {
    e.preventDefault();
    setBusy(true);
    setBanner(null);
    try {
      const path = mode === "login" ? "/api/v1/auth/login" : "/api/v1/auth/register";
      const payload = mode === "login" ? { email, password } : { email, password, fullName, role: "CUSTOMER" };
      const res = await apiRequest<{ accessToken: string; account: AccountSummary }>(path, {
        method: "POST",
        body: JSON.stringify(payload),
      });
      saveSession(res.accessToken, res.account);
      setAccount(res.account);
      notify("ok", `Welcome back, ${res.account.fullName}!`);
    } catch (err) {
      notify("err", err instanceof Error ? err.message : "Authentication failed");
    } finally {
      setBusy(false);
    }
  }

  async function requestQuote(serviceType: "RIDE" | "PARCEL") {
    setBusy(true);
    setBanner(null);
    try {
      const q = await apiRequest<QuoteRes>("/api/v1/pricing/quotes", {
        method: "POST",
        body: JSON.stringify({ serviceType, vehicleType: vehicle, pickup, destination }),
      });
      setQuote(q);
    } catch (err) {
      notify("err", err instanceof Error ? err.message : "Could not get quote (is pricing service running?)");
    } finally {
      setBusy(false);
    }
  }

  async function bookRide() {
    if (!quote) return;
    setBusy(true);
    setBanner(null);
    try {
      const res = await apiRequest<RideRes>("/api/v1/rides", {
        method: "POST",
        headers: { "Idempotency-Key": makeIdempotencyKey("ride") },
        body: JSON.stringify({
          quoteId: quote.quoteId,
          vehicleType: quote.vehicleType,
          pickup: quote.pickup,
          destination: quote.destination,
        }),
      });
      setQuote(null);
      notify("ok", `Ride booked! Status: ${res.status}`);
      loadRides();
    } catch (err) {
      notify("err", err instanceof Error ? err.message : "Booking failed");
    } finally {
      setBusy(false);
    }
  }

  async function loadRides() {
    try {
      setRides(await apiRequest<RideRes[]>("/api/v1/rides/me"));
    } catch {
      // Quietly handle when m2 profile is paused
    }
  }

  async function sendParcel() {
    if (!quote) return;
    setBusy(true);
    setBanner(null);
    setLastOtp(null);
    try {
      const res = await apiRequest<{ parcel: { parcelId: string; status: string }; deliveryOtpForDemo: string }>(
        "/api/v1/parcels",
        {
          method: "POST",
          headers: { "Idempotency-Key": makeIdempotencyKey("parcel") },
          body: JSON.stringify({
            quoteId: quote.quoteId,
            vehicleType: quote.vehicleType,
            recipientName,
            recipientPhone,
            weightKg: Number(weightKg),
            description: parcelDesc,
            pickup: quote.pickup,
            destination: quote.destination,
          }),
        }
      );
      setLastOtp(res.deliveryOtpForDemo);
      setQuote(null);
      notify("ok", `Parcel created (${res.parcel.status})! Share the OTP with the recipient.`);
    } catch (err) {
      notify("err", err instanceof Error ? err.message : "Parcel booking failed");
    } finally {
      setBusy(false);
    }
  }

  async function loadProducts() {
    try {
      setProducts(await apiRequest<ProductRes[]>(`/api/v1/stores/${DEFAULT_STORE_ID}/products`));
    } catch (err) {
      notify("err", err instanceof Error ? err.message : "Grocery service unavailable");
    }
  }

  const cartTotalMinor = products.reduce((sum, p) => sum + (cart[p.id] || 0) * p.price.amountMinor, 0);

  async function checkoutGrocery() {
    const items = Object.entries(cart)
      .filter(([, qty]) => qty > 0)
      .map(([productId, quantity]) => ({ productId, quantity }));
    if (items.length === 0) return;
    setBusy(true);
    setBanner(null);
    try {
      const res = await apiRequest<{ orderId: string; status: string; total: { amountMinor: number; currency: string } }>(
        "/api/v1/grocery/orders",
        {
          method: "POST",
          headers: { "Idempotency-Key": makeIdempotencyKey("groc") },
          body: JSON.stringify({ storeId: DEFAULT_STORE_ID, items }),
        }
      );
      setCart({});
      notify("ok", `Order placed (${res.status}) — ${formatMoney(res.total.amountMinor, res.total.currency)}`);
      loadProducts();
    } catch (err) {
      notify("err", err instanceof Error ? err.message : "Checkout failed");
    } finally {
      setBusy(false);
    }
  }

  async function loadNotifs() {
    try {
      setNotifs(await apiRequest<NotifRes[]>("/api/v1/notifications/me"));
    } catch (err) {
      notify("err", err instanceof Error ? err.message : "Notification service unavailable");
    }
  }

  function logout() {
    clearSession();
    setAccount(null);
    setBanner(null);
    setQuote(null);
  }

  return (
    <div className="min-h-screen">
      <Navbar account={account} onLogout={logout} />

      <main className="mx-auto max-w-6xl px-4 py-8 sm:px-6">
        {banner && (
          <div
            className={`mb-6 flex items-center gap-2.5 rounded-xl border px-4 py-3 text-sm ${
              banner.kind === "ok"
                ? "border-emerald-500/40 bg-emerald-500/10 text-emerald-200"
                : "border-rose-500/40 bg-rose-500/10 text-rose-200"
            }`}
          >
            {banner.kind === "ok" ? <CheckCircle2 className="h-4 w-4 shrink-0" /> : <AlertCircle className="h-4 w-4 shrink-0" />}
            <span>{banner.text}</span>
          </div>
        )}

        {!account ? (
          <div className="mx-auto grid max-w-4xl items-center gap-8 py-6 md:grid-cols-2">
            <div className="space-y-4">
              <span className="inline-flex items-center gap-1.5 rounded-full border border-emerald-500/30 bg-emerald-500/10 px-3 py-1 text-xs font-medium text-emerald-300">
                <Sparkles className="h-3.5 w-3.5" /> Unified Mobility &amp; Delivery
              </span>
              <h1 className="text-4xl font-bold leading-tight tracking-tight text-white">
                One platform.<br />
                <span className="text-emerald-400">Every connection.</span>
              </h1>
              <p className="text-sm leading-relaxed text-slate-400">
                Book rides with instant fare locks, send capacity-verified parcels secured by hashed OTPs, and order local groceries—all powered by 10 microservices behind NGINX.
              </p>
            </div>

            <div className="rounded-2xl border border-slate-800 bg-slate-900/80 p-7 shadow-2xl backdrop-blur">
              <h2 className="text-xl font-bold text-white">
                {mode === "login" ? "Sign in" : "Create account"}
              </h2>
              <p className="mt-1 text-xs text-slate-400">
                Demo customer prefilled: <span className="text-slate-200">alice@lien.local</span>
              </p>

              <form onSubmit={handleAuth} className="mt-5 space-y-4">
                {mode === "register" && (
                  <input
                    required
                    value={fullName}
                    onChange={(e) => setFullName(e.target.value)}
                    placeholder="Full name"
                    className="w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-2.5 text-sm text-white outline-none focus:border-emerald-500"
                  />
                )}
                <input
                  required
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="Email address"
                  className="w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-2.5 text-sm text-white outline-none focus:border-emerald-500"
                />
                <input
                  required
                  type="password"
                  value={password}
                  onChange={(e) => setPassword(e.target.value)}
                  placeholder="Password"
                  className="w-full rounded-lg border border-slate-700 bg-slate-950 px-3 py-2.5 text-sm text-white outline-none focus:border-emerald-500"
                />
                <button
                  disabled={busy}
                  className="flex w-full items-center justify-center gap-2 rounded-lg bg-emerald-500 px-4 py-2.5 text-sm font-semibold text-slate-950 transition hover:bg-emerald-400 disabled:opacity-60"
                >
                  {busy && <Loader2 className="h-4 w-4 animate-spin" />}
                  {mode === "login" ? "Sign in" : "Create account"}
                </button>
              </form>

              <button
                onClick={() => setMode(mode === "login" ? "register" : "login")}
                className="mt-4 w-full text-center text-xs text-slate-400 hover:text-emerald-400"
              >
                {mode === "login" ? "New here? Create an account" : "Already have an account? Sign in"}
              </button>
            </div>
          </div>
        ) : (
          <div className="space-y-6">
            <nav className="flex flex-wrap gap-2">
              {([
                ["ride", "Lien Ride", Car],
                ["parcel", "Lien Parcel", Package],
                ["grocery", "Lien Grocery", ShoppingBasket],
                ["notifications", "Inbox", Bell],
              ] as const).map(([id, label, Icon]) => (
                <button
                  key={id}
                  onClick={() => { setTab(id); setQuote(null); setBanner(null); }}
                  className={`flex items-center gap-2 rounded-xl border px-4 py-2.5 text-sm font-medium transition ${
                    tab === id
                      ? "border-emerald-500/60 bg-emerald-500/15 text-emerald-300 shadow-sm shadow-emerald-500/10"
                      : "border-slate-800 bg-slate-900/70 text-slate-300 hover:border-slate-600"
                  }`}
                >
                  <Icon className="h-4 w-4" />
                  {label}
                </button>
              ))}
            </nav>

            {(tab === "ride" || tab === "parcel") && (
              <div className="grid gap-6 lg:grid-cols-12">
                {/* Left: Booking Controls */}
                <section className="space-y-5 rounded-2xl border border-slate-800 bg-slate-900/75 p-6 lg:col-span-5">
                  <div>
                    <h2 className="text-xl font-bold text-white">
                      {tab === "ride" ? "Where to?" : "Send a Parcel"}
                    </h2>
                    <p className="mt-0.5 text-xs text-slate-400">
                      Click pickup or drop-off, then tap anywhere on the map.
                    </p>
                  </div>

                  {/* Pickup / Drop Selector Pills */}
                  <div className="space-y-2">
                    <button
                      onClick={() => setSelecting("pickup")}
                      className={`flex w-full items-center gap-3 rounded-xl border px-3.5 py-2.5 text-left text-xs transition ${
                        selecting === "pickup"
                          ? "border-emerald-500 bg-emerald-500/10 text-white"
                          : "border-slate-700 bg-slate-950 text-slate-300"
                      }`}
                    >
                      <MapPin className="h-4 w-4 shrink-0 text-emerald-400" />
                      <div>
                        <p className="font-semibold text-emerald-400">Pickup</p>
                        <p className="font-mono text-[11px] text-slate-300">{pickup.lat}, {pickup.lon}</p>
                      </div>
                    </button>

                    <button
                      onClick={() => setSelecting("destination")}
                      className={`flex w-full items-center gap-3 rounded-xl border px-3.5 py-2.5 text-left text-xs transition ${
                        selecting === "destination"
                          ? "border-amber-500 bg-amber-500/10 text-white"
                          : "border-slate-700 bg-slate-950 text-slate-300"
                      }`}
                    >
                      <Navigation className="h-4 w-4 shrink-0 text-amber-400" />
                      <div>
                        <p className="font-semibold text-amber-400">Drop-off</p>
                        <p className="font-mono text-[11px] text-slate-300">{destination.lat}, {destination.lon}</p>
                      </div>
                    </button>
                  </div>

                  {/* Vehicle Selector */}
                  <div className="grid grid-cols-4 gap-2">
                    {VEHICLES.map((v) => (
                      <button
                        key={v.id}
                        onClick={() => { setVehicle(v.id); setQuote(null); }}
                        className={`rounded-xl border py-2.5 text-center transition ${
                          vehicle === v.id
                            ? "border-emerald-500 bg-emerald-500/15 text-emerald-300"
                            : "border-slate-700 bg-slate-950 text-slate-300 hover:border-slate-500"
                        }`}
                      >
                        <p className="text-xs font-bold">{v.label}</p>
                        <p className="text-[10px] text-slate-400">{v.cap}</p>
                      </button>
                    ))}
                  </div>

                  {tab === "parcel" && (
                    <div className="grid grid-cols-2 gap-2.5 text-xs">
                      <input value={recipientName} onChange={(e) => setRecipientName(e.target.value)} placeholder="Recipient name" className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-white" />
                      <input value={recipientPhone} onChange={(e) => setRecipientPhone(e.target.value)} placeholder="Phone" className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-white" />
                      <input value={weightKg} onChange={(e) => setWeightKg(e.target.value)} placeholder="Weight (kg)" className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-white" />
                      <input value={parcelDesc} onChange={(e) => setParcelDesc(e.target.value)} placeholder="Description" className="rounded-lg border border-slate-700 bg-slate-950 px-3 py-2 text-white" />
                    </div>
                  )}

                  {/* Quote Card */}
                  {quote && (
                    <div className="rounded-xl border border-emerald-500/40 bg-emerald-500/10 p-4">
                      <div className="flex items-center justify-between">
                        <span className="text-xs font-medium text-emerald-300">Locked Fare Estimate</span>
                        <span className="text-xl font-bold text-white">
                          {formatMoney(quote.estimatedFare.amountMinor, quote.estimatedFare.currency)}
                        </span>
                      </div>
                      <div className="mt-2 flex gap-4 text-xs text-slate-300">
                        <span className="flex items-center gap-1"><Route className="h-3.5 w-3.5 text-emerald-400" /> {quote.distanceKm} km</span>
                        <span className="flex items-center gap-1"><Clock className="h-3.5 w-3.5 text-emerald-400" /> ~{quote.durationMinutes} min</span>
                      </div>
                    </div>
                  )}

                  <div className="flex gap-2.5">
                    <button
                      disabled={busy}
                      onClick={() => requestQuote(tab === "ride" ? "RIDE" : "PARCEL")}
                      className="flex flex-1 items-center justify-center gap-2 rounded-xl border border-emerald-500/60 bg-slate-950 px-4 py-2.5 text-sm font-semibold text-emerald-300 transition hover:bg-emerald-500/10 disabled:opacity-60"
                    >
                      {busy && <Loader2 className="h-4 w-4 animate-spin" />}
                      Get Quote
                    </button>
                    {quote && (
                      <button
                        disabled={busy}
                        onClick={tab === "ride" ? bookRide : sendParcel}
                        className="flex-1 rounded-xl bg-emerald-500 px-4 py-2.5 text-sm font-bold text-slate-950 transition hover:bg-emerald-400 disabled:opacity-60"
                      >
                        Confirm Booking
                      </button>
                    )}
                  </div>

                  {lastOtp && tab === "parcel" && (
                    <div className="rounded-xl border border-amber-500/40 bg-amber-500/10 p-3 text-xs text-amber-200">
                      One-time Delivery OTP:{" "}
                      <span className="ml-1 font-mono text-base font-bold text-white">{lastOtp}</span>
                    </div>
                  )}
                </section>

                {/* Right: Live Map + Recent Rides */}
                <div className="space-y-6 lg:col-span-7">
                  <MapPicker
                    pickup={pickup}
                    destination={destination}
                    selecting={selecting}
                    onPick={handleMapPick}
                  />

                  {tab === "ride" && (
                    <section className="rounded-2xl border border-slate-800 bg-slate-900/70 p-5">
                      <h3 className="text-sm font-semibold text-white">Recent Rides</h3>
                      <div className="mt-3 space-y-2">
                        {rides.length === 0 ? (
                          <p className="text-xs text-slate-400">No rides yet (make sure pricing &amp; ride services are started).</p>
                        ) : (
                          rides.map((r) => (
                            <div key={r.rideId} className="flex items-center justify-between rounded-xl border border-slate-800 bg-slate-950/70 px-4 py-3 text-sm">
                              <div className="flex items-center gap-3">
                                <span className="font-semibold text-white">{r.vehicleType}</span>
                                <span className={`rounded-full border px-2.5 py-0.5 text-[11px] font-medium ${statusStyle(r.status)}`}>
                                  {r.status}
                                </span>
                              </div>
                              <span className="font-semibold text-emerald-400">
                                {formatMoney(r.estimatedFare.amountMinor, r.estimatedFare.currency)}
                              </span>
                            </div>
                          ))
                        )}
                      </div>
                    </section>
                  )}
                </div>
              </div>
            )}

            {tab === "grocery" && (
              <section className="rounded-2xl border border-slate-800 bg-slate-900/75 p-6">
                <div className="flex flex-wrap items-center justify-between gap-3">
                  <div>
                    <h2 className="text-xl font-bold text-white">LIEN Fresh Mart</h2>
                    <p className="text-xs text-slate-400">Live inventory with atomic stock reservation</p>
                  </div>
                  <button
                    disabled={busy || cartTotalMinor === 0}
                    onClick={checkoutGrocery}
                    className="rounded-xl bg-emerald-500 px-5 py-2.5 text-sm font-bold text-slate-950 transition hover:bg-emerald-400 disabled:opacity-40"
                  >
                    Checkout {cartTotalMinor > 0 ? `• ${formatMoney(cartTotalMinor, "INR")}` : ""}
                  </button>
                </div>

                <div className="mt-5 grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
                  {products.map((p) => {
                    const qty = cart[p.id] || 0;
                    return (
                      <div key={p.id} className="rounded-xl border border-slate-800 bg-slate-950/70 p-4 transition hover:border-slate-600">
                        <p className="text-[11px] font-semibold uppercase tracking-wide text-emerald-400">{p.category}</p>
                        <p className="mt-1 font-semibold text-white">{p.name}</p>
                        <p className="mt-1 text-base font-bold text-slate-100">{formatMoney(p.price.amountMinor, p.price.currency)}</p>
                        <p className="mt-0.5 text-xs text-slate-400">{p.stockQty} in stock</p>
                        <div className="mt-4 flex items-center gap-2">
                          <button onClick={() => setCart({ ...cart, [p.id]: Math.max(0, qty - 1) })} className="h-8 w-8 rounded-lg border border-slate-700 text-white hover:bg-slate-800">−</button>
                          <span className="w-6 text-center text-sm font-semibold text-white">{qty}</span>
                          <button onClick={() => setCart({ ...cart, [p.id]: Math.min(p.stockQty, qty + 1) })} className="h-8 w-8 rounded-lg border border-slate-700 text-white hover:bg-slate-800">+</button>
                        </div>
                      </div>
                    );
                  })}
                </div>
              </section>
            )}

            {tab === "notifications" && (
              <section className="rounded-2xl border border-slate-800 bg-slate-900/75 p-6">
                <h2 className="text-xl font-bold text-white">Your Inbox</h2>
                <div className="mt-4 space-y-3">
                  {notifs.length === 0 ? (
                    <p className="text-sm text-slate-400">No notifications yet.</p>
                  ) : (
                    notifs.map((n) => (
                      <div key={n.id} className="rounded-xl border border-slate-800 bg-slate-950/70 p-4">
                        <div className="flex items-center justify-between">
                          <p className="font-semibold text-white">{n.title}</p>
                          <span className="rounded-full bg-emerald-500/15 px-2.5 py-0.5 text-[11px] font-medium text-emerald-300">{n.channel}</span>
                        </div>
                        <p className="mt-1 text-sm text-slate-300">{n.message}</p>
                        <p className="mt-2 font-mono text-[11px] text-slate-500">{n.eventType}</p>
                      </div>
                    ))
                  )}
                </div>
              </section>
            )}
          </div>
        )}
      </main>
    </div>
  );
}