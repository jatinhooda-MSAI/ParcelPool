-- Add real-time driver location columns to trips table
ALTER TABLE public.trips
  ADD COLUMN IF NOT EXISTS driver_lat DOUBLE PRECISION,
  ADD COLUMN IF NOT EXISTS driver_lng DOUBLE PRECISION,
  ADD COLUMN IF NOT EXISTS driver_last_seen TIMESTAMPTZ;

-- Required for Supabase Realtime UPDATE events to include old record values
ALTER TABLE public.trips REPLICA IDENTITY FULL;
