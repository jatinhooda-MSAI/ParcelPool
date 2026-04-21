/**
 * ParcelPool — Supabase Edge Function: notify
 *
 * Triggered by two Supabase Database Webhooks:
 *   1. messages table   → INSERT  (new chat message)
 *   2. bookings table   → UPDATE  (status change: accepted, rejected, picked_up, delivered)
 *
 * For each event it:
 *   a) Identifies the recipient (the OTHER party in the booking)
 *   b) Looks up their FCM token from the profiles table
 *   c) Sends a push notification via Firebase Cloud Messaging HTTP v1 API
 *
 * ── Setup ──────────────────────────────────────────────────────────────────────
 * 1. Deploy this function:
 *      supabase functions deploy notify --project-ref YOUR_PROJECT_REF
 *
 * 2. Set secrets (Supabase Dashboard → Edge Functions → notify → Secrets):
 *      FIREBASE_PROJECT_ID   = your-firebase-project-id
 *      FIREBASE_SERVICE_KEY  = <Base64-encoded Firebase service account JSON>
 *
 * 3. Create Database Webhooks (Supabase Dashboard → Database → Webhooks):
 *
 *    Webhook A — new message:
 *      Table:   messages
 *      Events:  INSERT
 *      URL:     https://<ref>.supabase.co/functions/v1/notify
 *      Headers: Authorization: Bearer <service_role_key>
 *
 *    Webhook B — booking status change:
 *      Table:   bookings
 *      Events:  UPDATE
 *      URL:     https://<ref>.supabase.co/functions/v1/notify
 *      Headers: Authorization: Bearer <service_role_key>
 * ─────────────────────────────────────────────────────────────────────────────
 */

import { serve }         from "https://deno.land/std@0.168.0/http/server.ts";
import { createClient }  from "https://esm.sh/@supabase/supabase-js@2";

// ── Supabase admin client (service role — bypasses RLS) ──────────────────────

const supabase = createClient(
  Deno.env.get("SUPABASE_URL")!,
  Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")!
);

// ── Booking status → human-readable copy ─────────────────────────────────────

const STATUS_COPY: Record<string, { title: string; body: (pkg: string) => string }> = {
  accepted:  {
    title: "Booking accepted ✅",
    body:  (pkg) => `Your package "${pkg}" has been accepted. You can now chat with the driver.`,
  },
  rejected:  {
    title: "Booking rejected",
    body:  (pkg) => `Sorry, the driver couldn't accept your package "${pkg}".`,
  },
  picked_up: {
    title: "Package picked up 📦",
    body:  (pkg) => `Your package "${pkg}" has been picked up and is on its way!`,
  },
  delivered: {
    title: "Package delivered 🎉",
    body:  (pkg) => `Your package "${pkg}" has been delivered successfully.`,
  },
};

// ── Firebase access token (OAuth 2 service account) ─────────────────────────

async function getFirebaseToken(): Promise<string> {
  const serviceKeyB64 = Deno.env.get("FIREBASE_SERVICE_KEY")!;
  const serviceKey    = JSON.parse(atob(serviceKeyB64));
  const projectId     = Deno.env.get("FIREBASE_PROJECT_ID")!;

  // Build a signed JWT for Google OAuth 2
  const { default: jose } = await import("https://esm.sh/jose@5");

  const now = Math.floor(Date.now() / 1000);
  const payload = {
    iss:   serviceKey.client_email,
    sub:   serviceKey.client_email,
    aud:   "https://oauth2.googleapis.com/token",
    iat:   now,
    exp:   now + 3600,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
  };

  const privateKey = await jose.importPKCS8(serviceKey.private_key, "RS256");
  const jwt = await new jose.SignJWT(payload)
    .setProtectedHeader({ alg: "RS256" })
    .sign(privateKey);

  const tokenRes = await fetch("https://oauth2.googleapis.com/token", {
    method:  "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body:    `grant_type=urn:ietf:params:oauth:grant-type:jwt-bearer&assertion=${jwt}`,
  });

  const { access_token } = await tokenRes.json();
  return access_token;
}

// ── Send FCM push via HTTP v1 API ─────────────────────────────────────────────

async function sendFcmPush(
  fcmToken: string,
  title: string,
  body: string,
  data: Record<string, string>
) {
  const projectId = Deno.env.get("FIREBASE_PROJECT_ID")!;
  const token     = await getFirebaseToken();

  await fetch(
    `https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`,
    {
      method:  "POST",
      headers: {
        Authorization:  `Bearer ${token}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        message: {
          token,
          notification: { title, body },
          data,
          android: {
            priority: "high",
            notification: { channel_id: data.type === "booking_update"
              ? "parcelpool_bookings"
              : "parcelpool_messages" },
          },
        },
      }),
    }
  );
}

// ── FCM token lookup ──────────────────────────────────────────────────────────

async function getFcmToken(userId: string): Promise<string | null> {
  const { data } = await supabase
    .from("profiles")
    .select("fcm_token")
    .eq("id", userId)
    .single();
  return data?.fcm_token ?? null;
}

// ── Main handler ─────────────────────────────────────────────────────────────

serve(async (req) => {
  try {
    const payload = await req.json();
    const { table, type: eventType, record, old_record } = payload;

    // ── New chat message ──────────────────────────────────────────────────────

    if (table === "messages" && eventType === "INSERT") {
      const { booking_id, sender_id, content } = record;

      // Find the booking to determine the recipient
      const { data: booking } = await supabase
        .from("bookings")
        .select("sender_id, trip:trips(driver_id)")
        .eq("id", booking_id)
        .single();

      if (!booking) return new Response("booking not found", { status: 404 });

      const driverId = (booking.trip as { driver_id: string }).driver_id;
      // Recipient is whoever DIDN'T send the message
      const recipientId = sender_id === booking.sender_id ? driverId : booking.sender_id;

      // Get sender name for notification copy
      const { data: sender } = await supabase
        .from("profiles")
        .select("name")
        .eq("id", sender_id)
        .single();

      const fcmToken = await getFcmToken(recipientId);
      if (!fcmToken) return new Response("no fcm token", { status: 200 });

      await sendFcmPush(
        fcmToken,
        sender?.name ?? "New message",
        content.length > 80 ? content.slice(0, 80) + "…" : content,
        { type: "new_message", booking_id }
      );
    }

    // ── Booking status change ─────────────────────────────────────────────────

    if (table === "bookings" && eventType === "UPDATE") {
      const newStatus = record.status as string;
      const oldStatus = old_record?.status as string;

      // Only notify on meaningful status transitions
      if (newStatus === oldStatus || !(newStatus in STATUS_COPY)) {
        return new Response("no notify needed", { status: 200 });
      }

      const copy = STATUS_COPY[newStatus];
      // Status changes always notify the sender
      const recipientId = record.sender_id;
      const fcmToken    = await getFcmToken(recipientId);
      if (!fcmToken) return new Response("no fcm token", { status: 200 });

      await sendFcmPush(
        fcmToken,
        copy.title,
        copy.body(record.package_description ?? "your package"),
        { type: "booking_update", booking_id: record.id, new_status: newStatus }
      );
    }

    return new Response("ok", { status: 200 });
  } catch (err) {
    console.error("notify error:", err);
    return new Response(String(err), { status: 500 });
  }
});
