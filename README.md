# 📦 ParcelPool

> *Ship smarter, together.*

A BlaBlaCar-style Android app where **drivers share their route** and **senders book space for packages** — no dedicated courier needed.

---

## How it works

| Role | Flow |
|------|------|
| **Driver** | Posts a trip (route + date + capacity) → receives booking requests → accepts/rejects → picks up & delivers |
| **Sender** | Browses active trips → selects one → books a package slot (pickup addr + drop-off addr + description) → driver responds |

---

## Tech Stack

| Layer | Technology |
|-------|------------|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM + Repository |
| DI | Hilt |
| Backend | Supabase (Auth + Postgres + Realtime + Storage) |
| HTTP client | Ktor Android |
| Serialization | kotlinx.serialization |
| Images | Coil |
| Navigation | Navigation Compose |

---

## Project Structure

```
app/src/main/java/com/parcelpool/
├── data/
│   ├── model/          # Data classes (User, Trip, Booking, Message)
│   ├── remote/         # Supabase DI module
│   └── repository/     # Auth, Trip, Booking repositories
├── di/                 # Hilt AppModule
├── ui/
│   ├── auth/           # Login + Register screens + AuthViewModel
│   ├── booking/        # BookPackage + BookingDetail + BookingViewModel
│   ├── home/           # HomeScreen + HomeViewModel
│   ├── navigation/     # NavGraph + Screen sealed class
│   ├── profile/        # ProfileScreen + ProfileViewModel
│   ├── theme/          # Material 3 colors, type, theme
│   └── trip/           # PostTrip + TripList + TripDetail + TripViewModel
└── util/               # Extension functions
```

---

## Setup

### 1. Create a Supabase project
1. Go to [supabase.com](https://supabase.com) → New project
2. Open **SQL Editor** → paste and run `supabase/schema.sql`
3. Copy your **Project URL** and **anon/public key** from *Settings → API*

### 2. Configure secrets
```bash
cp local.properties.example local.properties
```
Then edit `local.properties`:
```
SUPABASE_URL=https://YOUR_PROJECT_REF.supabase.co
SUPABASE_ANON_KEY=your-anon-public-key-here
```

> `local.properties` is git-ignored — never commit secrets.

### 3. Open in Android Studio
- File → Open → select the `ParcelPool/` folder
- Wait for Gradle sync
- Run on an emulator or device (API 26+)

---

## Feature Roadmap

### ✅ Phase 1 — MVP (built)
- Email/password auth with role selection (Driver / Sender / Both)
- Driver: post a trip with route, date, capacity, pricing
- Sender: browse active trips with search, view trip detail
- Sender: book a package slot (pickup addr, drop-off addr, weight, fragile flag)
- Driver: view incoming booking requests, accept / reject
- Driver: mark as Picked Up → Delivered
- Sender: cancel a pending booking
- Profile screen with editable name + phone

### 🔜 Phase 2 — In-app chat
- Real-time message thread per booking (Supabase Realtime)
- Push notifications via Firebase Cloud Messaging (FCM)
- `messages` table schema already included in `schema.sql`

### 🔜 Phase 3 — Live tracking
- Driver shares live GPS location while trip is `in_progress`
- Sender sees driver on Google Maps in real-time
- Requires `ACCESS_FINE_LOCATION` permission + Maps SDK

### 🔜 Phase 4 — Ratings & reviews
- After delivery, both parties rate each other (1–5 stars)
- Driver/sender rating shown on profiles and trip cards

### 🔜 Phase 5 — Payments
- Stripe integration for in-app payments
- Escrow model: sender pays at booking, released to driver on delivery

---

## Database schema overview

```
auth.users (Supabase managed)
    │
    └── profiles      (id, name, email, phone, role, rating)
          │
          └── trips   (driver_id → profiles, route, departure_time, slots, price)
                │
                └── bookings  (trip_id, sender_id → profiles, addresses, status)
                      │
                      └── messages  (booking_id, sender_id, content)   [Phase 2]
```

All tables have **Row Level Security** — users can only access data they're involved in.

---

## Key design decisions

**Why Supabase?** Postgres gives you real joins, RLS, and triggers out of the box — ideal for a relational domain like this (trips → bookings → messages).

**Why Hilt?** Industry-standard DI for Android; keeps ViewModels clean and testable.

**Why MVVM?** Lifecycle-aware state via `StateFlow`; composables just observe state and fire events.

**Drivers decide the route** — unlike traditional delivery apps, senders pick *from available trips* rather than specifying an exact route. The driver's origin/destination defines the corridor; senders specify their pickup/drop-off within it.

---

## Contributing / extending

1. Add a new feature screen in `ui/<feature>/`
2. Create a corresponding ViewModel (`@HiltViewModel`) and Repository
3. Register the repository in `di/AppModule.kt`
4. Add the route in `ui/navigation/NavGraph.kt`
5. If the feature needs new DB tables, add them to `supabase/schema.sql` and re-run
