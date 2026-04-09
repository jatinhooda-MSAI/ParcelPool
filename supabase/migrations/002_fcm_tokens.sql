-- =============================================================================
-- Migration 002 — Add FCM token to profiles
-- Run in: Supabase Dashboard → SQL Editor
-- =============================================================================

-- Add the fcm_token column (nullable — set when user first opens the app
-- after granting POST_NOTIFICATIONS permission on Android 13+)
alter table public.profiles
  add column if not exists fcm_token text;

-- Index for quick lookups in the Edge Function
create index if not exists profiles_fcm_token_idx
  on public.profiles(fcm_token)
  where fcm_token is not null;

-- RLS: users can update their own token (the Android app writes it on startup)
-- The SELECT policy "Anyone can read profiles" already covers the Edge Function
-- reading recipient tokens (it runs with the service role, bypassing RLS anyway).

-- No additional policies needed — the existing update policy covers this column:
-- "Users can update own profile" → using (auth.uid() = id)
