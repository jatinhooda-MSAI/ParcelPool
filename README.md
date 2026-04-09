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
| Push | Firebase Cloud Messaging (Phase 2) |
| HTTP client | Ktor Android |
| Serialization | kotlinx.serialization |
| Images | Coil |
| Navigation | Navigation Compose |

---

## Phase 1 Setup (Supabase)

1. Create a Supabase project at [supabase.com](https://supabase.com)
2. Run `supabase/schema.sql` in the SQL Editor
3. Copy **Project URL** and **anon key** from *Settings → API*
4. `cp local.properties.example local.properties` and fill them in

---

## Phase 2 Setup (Chat + Push Notifications)

### Step 1 — Supabase migration
Run `supabase/migrations/002_fcm_tokens.sql` in the SQL Editor to add the `fcm_token` column.

### Step 2 — Firebase project
1. Go to [console.firebase.google.com](https://console.firebase.google.com) → New project
2. Add an Android app with package name **`com.parcelpool`**
3. Download **`google-services.json`** → place it in `app/google-services.json`
4. Enable **Cloud Messaging** in Firebase Console → Project Settings → Cloud Messaging

### Step 3 — Uncomment the google-services plugin
In **`build.gradle.kts`** (root):
```kotlin
alias(libs.plugins.google.services) apply false   // ← already there, remove the comment
```
In **`app/build.gradle.kts`**:
```kotlin
alias(libs.plugins.google.services)               // ← already there, remove the comment
```

### Step 4 — Deploy the Edge Function
```bash
supabase login
supabase link --project-ref YOUR_PROJECT_REF
supabase functions deploy notify --project-ref YOUR_PROJECT_REF
```

Set secrets (Dashboard → Edge Functions → notify → Secrets):
```
FIREBASE_PROJECT_ID    = your-firebase-project-id
FIREBASE_SERVICE_KEY   = <base64-encode your Firebase service account JSON>
```

Encode the service account key:
```bash
base64 -i path/to/serviceAccountKey.json | tr -d '\n'
```

### Step 5 — Create Database Webhooks
In Supabase Dashboard → **Database → Webhooks → Create new webhook**:

| Webhook | Table | Events | URL | Header |
|---------|-------|--------|-----|--------|
| New message | `messages` | INSERT | `https://<ref>.supabase.co/functions/v1/notify` | `Authorization: Bearer <service_role_key>` |
| Booking update | `bookings` | UPDATE | `https://<ref>.supabase.co/functions/v1/notify` | `Authorization: Bearer <service_role_key>` |

---

## Project Structure

```
app/src/main/java/com/parcelpool/
├── data/
│   ├── model/              User, Trip, Booking, Message
│   ├── remote/             SupabaseModule (Hilt)
│   └── repository/         Auth, Trip, Booking, Message
├── di/                     AppModule
├── service/
│   └── FcmService.kt       ← Phase 2: FCM token + notification handler
├── ui/
│   ├── auth/               Login, Register
│   ├── booking/            BookPackage, BookingDetail (with Chat button)
│   ├── chat/               ChatScreen + ChatViewModel  ← Phase 2
│   ├── home/               HomeScreen
│   ├── navigation/         NavGraph (Chat route added)
│   ├── profile/            ProfileScreen
│   ├── theme/              Material 3 colors, type
│   └── trip/               PostTrip, TripList, TripDetail
└── util/                   Extensions
supabase/
├── schema.sql              Phase 1 full schema + RLS
├── migrations/
│   └── 002_fcm_tokens.sql  ← Phase 2: add fcm_token column
└── functions/
    └── notify/
        └── index.ts        ← Phase 2: Edge Function (Deno)
```

---

## Feature Roadmap

### ✅ Phase 1 — MVP
- Email/password auth with role selection (Driver / Sender / Both)
- Driver: post trip with route, date, capacity, price
- Sender: browse + search trips, view detail
- Sender: book a package slot with pickup/drop-off addresses
- Driver: accept / reject / pickup / deliver booking flow
- Sender: cancel a pending booking
- Profile with editable name + phone

### ✅ Phase 2 — Chat + Push Notifications
- **Real-time in-app chat** per booking using Supabase Realtime (Postgres CDC)
- Optimistic message send with rollback on failure
- Auto-scroll on new message, iMessage-style bubble UI
- Chat accessible from booking detail (chat icon in top bar + inline button)
- **Firebase Cloud Messaging** for background notifications
- New message notification with sender name + content preview
- Booking status change notifications (accepted, rejected, picked up, delivered)
- FCM token persisted to Supabase on every app start

### 🔜 Phase 3 — Live tracking
- Driver shares GPS location during `in_progress` trips
- Sender watches driver on Google Maps in real-time via Realtime
- `ACCESS_FINE_LOCATION` permission + Maps Compose SDK

### 🔜 Phase 4 — Ratings & reviews
- Post-delivery rating dialog for both parties
- Star rating stored in `ratings` table; profiles.rating updated via trigger

### 🔜 Phase 5 — Payments
- Stripe Android SDK integration
- Escrow: sender pays at booking, released to driver on delivery
- Supabase Edge Function handles Stripe webhook events

---

## Key design decisions

**Supabase Realtime over polling** — Postgres CDC means the chat screen receives new messages the instant they're inserted, with no polling overhead. The channel is scoped to a single `booking_id` filter so only relevant events fire.

**Optimistic updates** — The message appears in the chat immediately when the user taps Send. If the network call fails, the optimistic message is removed and the input is restored. This makes the chat feel instant on good connections.

**FCM via Edge Function** — Keeping the server-side FCM call in a Deno function (rather than a Postgres trigger + `pg_net`) makes it easy to add retry logic, logging, and additional notification types without a migration.
