-- =============================================================================
-- ParcelPool — Supabase Postgres Schema
-- Run this in the Supabase SQL Editor (project → SQL Editor → New query)
-- =============================================================================

-- UUID generation
create extension if not exists "uuid-ossp";

-- =============================================================================
-- 1. PROFILES (extends auth.users)
-- =============================================================================
create table if not exists public.profiles (
  id          uuid        references auth.users(id) on delete cascade primary key,
  name        text        not null,
  email       text        not null unique,
  phone       text,
  avatar_url  text,
  role        text        not null default 'sender'
                          check (role in ('driver', 'sender', 'both')),
  rating      numeric(3,2) not null default 5.00,
  trip_count  int         not null default 0,
  created_at  timestamptz not null default now(),
  updated_at  timestamptz not null default now()
);

-- Row Level Security
alter table public.profiles enable row level security;

create policy "Anyone can read profiles"
  on public.profiles for select using (true);

create policy "Users can insert own profile"
  on public.profiles for insert with check (auth.uid() = id);

create policy "Users can update own profile"
  on public.profiles for update using (auth.uid() = id);


-- =============================================================================
-- 2. TRIPS (posted by drivers)
-- =============================================================================
create table if not exists public.trips (
  id               uuid        primary key default uuid_generate_v4(),
  driver_id        uuid        references public.profiles(id) on delete cascade not null,
  origin_name      text        not null,
  origin_lat       double precision not null default 0,
  origin_lng       double precision not null default 0,
  destination_name text        not null,
  destination_lat  double precision not null default 0,
  destination_lng  double precision not null default 0,
  waypoints        jsonb       not null default '[]'::jsonb,
  departure_time   timestamptz not null,
  available_slots  int         not null default 1 check (available_slots >= 0),
  max_weight_kg    numeric(8,2),
  price_per_kg     numeric(8,2),
  vehicle_type     text        not null default 'car'
                               check (vehicle_type in ('car','van','truck','bike')),
  notes            text,
  status           text        not null default 'active'
                               check (status in ('active','in_progress','completed','cancelled')),
  created_at       timestamptz not null default now()
);

-- Indexes
create index if not exists trips_status_idx        on public.trips(status);
create index if not exists trips_departure_time_idx on public.trips(departure_time);
create index if not exists trips_driver_id_idx      on public.trips(driver_id);

-- RLS
alter table public.trips enable row level security;

create policy "Anyone can read active trips"
  on public.trips for select
  using (status = 'active' or driver_id = auth.uid());

create policy "Authenticated drivers can post trips"
  on public.trips for insert
  with check (auth.uid() = driver_id);

create policy "Drivers can update own trips"
  on public.trips for update
  using (auth.uid() = driver_id);


-- =============================================================================
-- 3. BOOKINGS (created by senders for a specific trip)
-- =============================================================================
create table if not exists public.bookings (
  id                   uuid        primary key default uuid_generate_v4(),
  trip_id              uuid        references public.trips(id) on delete cascade not null,
  sender_id            uuid        references public.profiles(id) on delete cascade not null,
  pickup_address       text        not null,
  pickup_lat           double precision,
  pickup_lng           double precision,
  dropoff_address      text        not null,
  dropoff_lat          double precision,
  dropoff_lng          double precision,
  package_description  text        not null,
  package_weight_kg    numeric(8,2),
  fragile              boolean     not null default false,
  special_instructions text,
  status               text        not null default 'pending'
                                   check (status in ('pending','accepted','rejected',
                                                     'picked_up','delivered','cancelled')),
  total_price          numeric(10,2),
  created_at           timestamptz not null default now(),
  updated_at           timestamptz not null default now()
);

-- Index
create index if not exists bookings_trip_id_idx   on public.bookings(trip_id);
create index if not exists bookings_sender_id_idx  on public.bookings(sender_id);
create index if not exists bookings_status_idx     on public.bookings(status);

-- RLS
alter table public.bookings enable row level security;

-- Senders see their own bookings; drivers see bookings on their trips
create policy "Participants can read bookings"
  on public.bookings for select
  using (
    sender_id = auth.uid()
    or (
      select driver_id from public.trips where id = trip_id
    ) = auth.uid()
  );

create policy "Senders can create bookings"
  on public.bookings for insert
  with check (auth.uid() = sender_id);

-- Both driver (to accept/reject) and sender (to cancel) can update
create policy "Participants can update bookings"
  on public.bookings for update
  using (
    sender_id = auth.uid()
    or (
      select driver_id from public.trips where id = trip_id
    ) = auth.uid()
  );


-- =============================================================================
-- 4. MESSAGES (Phase 2 — in-app chat per booking thread)
-- =============================================================================
create table if not exists public.messages (
  id          uuid        primary key default uuid_generate_v4(),
  booking_id  uuid        references public.bookings(id) on delete cascade not null,
  sender_id   uuid        references public.profiles(id) on delete cascade not null,
  content     text        not null,
  created_at  timestamptz not null default now()
);

create index if not exists messages_booking_id_idx on public.messages(booking_id);

alter table public.messages enable row level security;

create policy "Booking participants can read messages"
  on public.messages for select
  using (
    sender_id = auth.uid()
    or (select sender_id from public.bookings where id = booking_id) = auth.uid()
    or (select driver_id from public.trips
        where id = (select trip_id from public.bookings where id = booking_id)
       ) = auth.uid()
  );

create policy "Booking participants can send messages"
  on public.messages for insert
  with check (
    auth.uid() = sender_id
    and (
      (select sender_id from public.bookings where id = booking_id) = auth.uid()
      or (select driver_id from public.trips
          where id = (select trip_id from public.bookings where id = booking_id)
         ) = auth.uid()
    )
  );


-- =============================================================================
-- 5. TRIGGER: auto-create profile on sign-up
-- =============================================================================
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  insert into public.profiles (id, name, email, role)
  values (
    new.id,
    coalesce(new.raw_user_meta_data->>'name', split_part(new.email, '@', 1)),
    new.email,
    coalesce(new.raw_user_meta_data->>'role', 'sender')
  )
  on conflict (id) do nothing;
  return new;
end;
$$;

-- Drop and recreate to ensure idempotency
drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute procedure public.handle_new_user();


-- =============================================================================
-- 6. TRIGGER: update `updated_at` on profiles and bookings
-- =============================================================================
create or replace function public.set_updated_at()
returns trigger language plpgsql as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

create trigger profiles_updated_at
  before update on public.profiles
  for each row execute procedure public.set_updated_at();

create trigger bookings_updated_at
  before update on public.bookings
  for each row execute procedure public.set_updated_at();
