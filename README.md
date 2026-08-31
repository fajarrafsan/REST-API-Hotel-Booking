<div align="center">

# 🏨 Roomly Ecosystem

### Event-Driven Microservices Platform for Hotel Management

_Production-grade, domain-driven, fully observable hotel booking platform built on **12 Spring Boot microservices** wired together with an event bus, service discovery, and distributed rate limiting._

[![Java](https://img.shields.io/badge/Java-21-%23f89820?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.5.16-6DB33F?style=flat-square&logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![Spring Cloud](https://img.shields.io/badge/Spring_Cloud-2025.0.3-6DB33F?style=flat-square&logo=spring&logoColor=white)](https://spring.io/projects/spring-cloud)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Redis](https://img.shields.io/badge/Redis-7-DC382D?style=flat-square&logo=redis&logoColor=white)](https://redis.io/)
[![RabbitMQ](https://img.shields.io/badge/RabbitMQ-3.13-FF6600?style=flat-square&logo=rabbitmq&logoColor=white)](https://www.rabbitmq.com/)
[![JWT](https://img.shields.io/badge/JWT-jjwt_0.12.7-black?style=flat-square&logo=jsonwebtokens&logoColor=white)](https://github.com/jwtk/jjwt)
[![OpenFeign](https://img.shields.io/badge/OpenFeign-Spring_Cloud-6DB33F?style=flat-square&logo=spring&logoColor=white)](https://spring.io/projects/spring-cloud-openfeign)
[![Eureka](https://img.shields.io/badge/Eureka-Service_Discovery-6DB33F?style=flat-square&logo=spring&logoColor=white)](https://github.com/Netflix/eureka)
[![Midtrans](https://img.shields.io/badge/Midtrans-Snap_%26_VA-0044FF?style=flat-square)](https://midtrans.com/)
[![Cloudinary](https://img.shields.io/badge/Cloudinary-CDN-0E9EEF?style=flat-square)](https://cloudinary.com/)
[![OpenPDF](https://img.shields.io/badge/OpenPDF-PDF_Receipts-red?style=flat-square)](https://github.com/LibrePDF/OpenPDF)
[![Bucket4j](https://img.shields.io/badge/Bucket4j-Redis_Rate_Limit-00C7B7?style=flat-square)](https://github.com/bucket4j/bucket4j)
[![Flyway](https://img.shields.io/badge/Flyway-DB_Migrations-CC0200?style=flat-square&logo=flyway&logoColor=white)](https://flywaydb.org/)

</div>

---

## 📋 Table of Contents

1. [Highlights](#-highlights)
2. [Architecture](#-architecture)
3. [Event-Driven Messaging](#-event-driven-messaging)
4. [The Microservice Fleet](#-the-microservice-fleet)
5. [Feature Catalog (by service)](#-feature-catalog-by-service)
6. [Domain Events Catalog](#-domain-events-catalog)
7. [Security Model](#-security-model)
8. [Distributed Rate Limiting](#-distributed-rate-limiting)
9. [Database & Migrations](#-database--migrations)
10. [Getting Started](#-getting-started)
11. [Environment Variables](#-environment-variables)
12. [API Examples](#-api-examples)
13. [Project Structure](#-project-structure)

---

## ✨ Highlights

| Pillar | Implementation |
|---|---|
| **Event-Driven Core** | RabbitMQ **topic exchange** `roomly.events` + Dead Letter Exchange. Events published only **after DB commit** (`@TransactionalEventListener(AFTER_COMMIT)`), so a rollback never emits a notification. |
| **Zero-Trust Mesh** | Every service-to-service call (OpenFeign & `/api/internal/**`) is guarded by an `X-Internal-Token` verified with **constant-time comparison** (`MessageDigest.isEqual`). |
| **Two-Layer Rate Limiting** | Gateway: in-memory sliding window for anonymous traffic. Services: **Bucket4j token bucket over Redis/Lettuce CAS proxy**, per-endpoint limits (register: 3/min, login: 5/min, OTP: 5/min…). |
| **Stateless JWT + Refresh Rotation** | Access (24h) / Refresh (7d) tokens, HttpOnly cookies, refresh-token rotation with **reuse-attack detection**, Redis-backed server-side revocation. |
| **Admin OTP 2-Step Login** | Admin login returns `otpRequired=true`; a 6-digit OTP (BCrypt-hashed, 5-min TTL in Redis) is emailed before tokens are issued. |
| **Concurrency-safe Inventory** | Room availability rows locked with `@Lock(PESSIMISTIC_WRITE)` + 5s lock timeout to mathematically prevent double-booking. |
| **Cancellation Snapshotting** | The room's refund policy is **serialized into the booking at creation time** — later policy edits never corrupt past refund agreements. |
| **Idempotent Money Flows** | Payment webhooks verify **HMAC SHA-512 signatures**, ignore same-status/terminal retries, and sync to booking asynchronously. |
| **Immutable Invoices** | Every invoice column is `updatable=false` — a frozen copy of the transaction, rendered to PDF (OpenPDF) and downloadable. |
| **Auto Housekeeping** | Check-out automatically pushes a `CLEANING` task to housekeeping-service via Feign; completion flips the unit back to `AVAILABLE`. |

---

## 🧭 Architecture

```mermaid
flowchart TB
    subgraph Clients
        WEB["Web / Mobile Clients"]
    end

    subgraph Edge
        GW["Spring Cloud Gateway | port 8080 | discovery routing | rate limit"]
    end

    subgraph Discovery
        EK["Netflix Eureka | port 8761"]
    end

    subgraph Infra
        DB[("PostgreSQL 16 | hotel_management_db")]
        RD[("Redis 7 | cache / tokens / OTP / Bucket4j")]
        RMQ{{"RabbitMQ | topic roomly.events + DLX"}}
    end

    subgraph Domain
        AUTH["auth-service | 8081"]
        HOTEL["hotel-service | 8082"]
        ROOM["room-service | 8083"]
        BOOKING["booking-service | 8084"]
        PAY["payment-service | 8085"]
        NOTIF["notification-service | 8086"]
        HK["housekeeping-service | 8087"]
        INV["invoice-service | 8088"]
        REV["review-service | 8089"]
    end

    WEB -->|"HTTP :8080"| GW
    GW -.->|"service discovery"| EK

    GW -->|"route to auth"| AUTH
    GW -->|"route to hotel"| HOTEL
    GW -->|"route to room"| ROOM
    GW -->|"route to booking"| BOOKING
    GW -->|"route to payment"| PAY
    GW -->|"route to notification"| NOTIF
    GW -->|"route to housekeeping"| HK
    GW -->|"route to invoice"| INV
    GW -->|"route to review"| REV

    AUTH --> DB & RD
    HOTEL --> DB & RD
    ROOM --> DB & RD
    BOOKING --> DB
    PAY --> DB
    NOTIF --> DB
    HK --> DB
    INV --> DB
    REV --> DB

    ROOM -.->|"Feign: hotel lookup"| HOTEL
    BOOKING -.->|"Feign: availability, quote, reserve, refund-policy"| ROOM
    BOOKING -.->|"Feign: payment actions"| PAY
    PAY -.->|"Feign: booking snapshot"| BOOKING
    HK -.->|"Feign: set unit status"| ROOM
    ROOM -.->|"Feign: auto cleaning task"| HK
    NOTIF -.->|"Feign: user lookup"| AUTH
    INV -.->|"Feign: booking, payment, hotel snapshots"| BOOKING
    INV -.->|"Feign: payment snapshot"| PAY
    INV -.->|"Feign: hotel snapshot"| HOTEL
    REV -.->|"Feign: verify stay"| BOOKING

    AUTH ==>|"publish booking events"| RMQ
    BOOKING ==>|"publish booking / refund / stay"| RMQ
    PAY ==>|"publish payment / refund"| RMQ
    HK ==>|"publish housekeeping"| RMQ
    ROOM ==>|"publish room ready"| RMQ
    REV ==>|"publish review"| RMQ
    INV ==>|"publish invoice"| RMQ

    RMQ ==>|"consume booking, payment, refund, invoice, stay, housekeeping"| NOTIF
    RMQ ==>|"consume payment.success, refund.success"| INV
```

> **Sync vs Async:** Cross-service *reads* and side-effect commands use **OpenFeign**; cross-service *facts* (payment settled, booking cancelled, room ready…) travel over **RabbitMQ**. This decouples the services so a slow consumer (e.g. invoice PDF rendering) can never block a customer's payment.

---

## 🔔 Event-Driven Messaging

Every publisher emits a typed `DomainEvent` (`eventId`, `eventType`, `occurredAt`, `source`, `referenceType`, `referenceId`, `recipientUserId`, `recipientHotelId`, `recipientRole`, `data`) through Spring's `ApplicationEventPublisher`.

- The shared `DomainEventPublisher` listens with `@TransactionalEventListener(phase = AFTER_COMMIT)` and forwards to RabbitMQ **only after the DB transaction commits**.
- Publishing is disabled unless `roomly.events.enabled=true`.
- `notification-service` binds its queue with **wildcards** (`booking.#`, `payment.#`, `refund.#`, `invoice.#`, `stay.#`, `housekeeping.#`) so new event types need **zero broker changes**.
- Both consumers (notification & invoice) **acknowledge** permanently-bad messages and rethrow only retryable failures so the broker's retry policy + **DLQ** take over — a poisoned message can never stall the queue.

---

## 🧩 The Microservice Fleet

| # | Module | Port | `spring.application.name` | Core Responsibility |
|---|---|---|---|---|
| 1 | `common` | — | — | Shared library: `DomainEvent`/`EventType`/`RoutingKeys`, RabbitMQ publisher, JWT utils, CORS, `InternalTokenFilter`, global exceptions. |
| 2 | `discovery-service` | 8761 | `discovery-service` | Netflix Eureka server (registry & dynamic routing). |
| 3 | `gateway` | 8080 | `gateway` | Reactive gateway, Eureka discovery-locator routing, anonymous IP sliding-window rate limit. |
| 4 | `auth-service` | 8081 | `auth-service` | Registration/login (email+password, Google OAuth), JWT access/refresh with rotation & revocation, Admin OTP, staff management, Bucket4j rate limit. |
| 5 | `hotel-service` | 8082 | `hotel-service` | Hotel CRUD, facilities, image upload (Cloudinary + local), Redis caching, search. |
| 6 | `room-service` | 8083 | `room-service` | Room catalog, units, prices, policies, amenities, compositions, **availability engine**, advanced search (JPA Specifications). |
| 7 | `booking-service` | 8084 | `booking-service` | Booking lifecycle (create→confirm→check-in→check-out), inventory reserve/release, cancellation & refund workflows, check-in reminders. |
| 8 | `payment-service` | 8085 | `payment-service` | Midtrans Snap/VA integration, HMAC-verified webhooks, cancel/refund/expire, payment audit trail. |
| 9 | `notification-service` | 8086 | `notification-service` | RabbitMQ consumer, IN_APP + EMAIL channels, templates, user preferences, retry scheduler. |
| 10 | `housekeeping-service` | 8087 | `housekeeping-service` | Task lifecycle (PENDING→IN_PROGRESS→DONE/CANCELLED), auto-tasks on check-out. |
| 11 | `invoice-service` | 8088 | `invoice-service` | RabbitMQ consumer → immutable invoice + OpenPDF PDF, void/resend/admin search. |
| 12 | `review-service` | 8089 | `review-service` | Verified-stay reviews (1–5), rating summaries, admin hide/delete, moderation events. |

---

## 📦 Feature Catalog (by service)

> Every path below was traced directly from the source code.

### 🔐 auth-service — Identity & Access
**Endpoints**

| Method | Path | Access | Notes |
|---|---|---|---|
| `POST` | `/api/auth/register` | public | BCrypt-hashed password, `Role.CUSTOMER` only, 3 req/min |
| `POST` | `/api/auth/login` | public | Sets `access_token`+`refresh_token` HttpOnly cookies; **ADMIN → `otpRequired=true`** |
| `POST` | `/api/auth/google` | public | Google ID-token verify → auto-provisions CUSTOMER (random password) |
| `POST` | `/api/auth/admin/verify-otp` | public | Completes admin login with emailed 6-digit OTP |
| `POST` | `/api/auth/refresh` | cookie | Rotates access + refresh tokens |
| `GET` | `/api/auth/me` | JWT | Current profile |
| `POST` | `/api/auth/logout` | cookie | Revokes refresh token in Redis, clears cookies |
| `POST` | `/api/admin/staff` | ADMIN | Create staff (CUSTOMER role rejected) |
| `GET` | `/api/admin/staff` | ADMIN | List staff |
| `PATCH` | `/api/admin/staff/{id}/deactivate` | ADMIN | Soft-deactivate |
| `GET` | `/api/internal/users/{id}` | internal | Raw user DTO |
| `GET` | `/api/internal/users?hotelId=&role=` | internal | Users by role / hotel |

**Notable internals**
- Roles: `ADMIN, RECEPTIONIST, HOUSEKEEPING, MAINTENANCE, CUSTOMER` · Status: `ACTIVE, INACTIVE`.
- OTP stored **BCrypt-hashed** in Redis (`admin_otp:<userId>`, TTL 5 min), single-use, emailed via Gmail SMTP (Asia/Jakarta formatted HTML).
- Refresh tokens in Redis (`refresh_token:<userId>`, TTL 7 days); mismatch = **"Potential token reuse attack detected!"**.
- `AdminSeeder` bootstraps default `ADMIN` + `HOUSEKEEPING` staff.

### 🏢 hotel-service — Property Catalog
**Endpoints**

| Method | Path | Access |
|---|---|---|
| `POST` `PUT` `GET` `DELETE` | `/api/admin/hotels[/{id}]` (+ list `?propertyType=`) | ADMIN (soft delete) |
| `POST` `GET` `PATCH` `DELETE` | `/api/admin/hotels/{hotelId}/images[/{imageId}]` + `/…/primary` | ADMIN |
| `POST` `DELETE` `GET` | `/api/admin/hotels/{hotelId}/facilities[/{facilityId}]` | ADMIN |
| `GET` `POST` `PATCH` `DELETE` | `/api/admin/facilities[/{id}]` | ADMIN |
| `GET` | `/api/hotels?keyword=&city=&propertyType=&page=&size=` | **public** (forces `ACTIVE`; `propertyType` = `HOTEL`/`VILLA`/`APARTMENT`) |
| `GET` | `/api/hotels/{id}` | **public** (`ACTIVE` only; others → 404) |
| `GET` | `/api/hotels/{hotelId}/facilities` | **public** (hotel `ACTIVE`; facility list ACTIVE-only) |
| `GET` | `/api/facilities` | **public** (facility catalog, ACTIVE-only) |
| `GET` | `/api/wishlists` | JWT (current user's wishlist) |
| `POST` | `/api/wishlists/{hotelId}` | JWT (add; hotel must be `ACTIVE`; idempotent) |
| `DELETE` | `/api/wishlists/{hotelId}` | JWT |
| `GET` | `/api/wishlists/{hotelId}/status` | JWT (`{hotelId, wishlisted}`) |
| `GET` | `/api/internal/hotels/{id}` | internal (Redis-cached `HotelSummaryResponse`) |

**Notable internals**
- `HotelSpecification` keyword search: `LOWER(name) LIKE %kw% OR city OR address` + city/status filters.
- Wishlist stored in `hotel_wishlists` (`user_id` + `hotel_id` unique); list hides non-`ACTIVE` hotels.
- Redis cache (`hotel:id:` 10m, `hotel:search:` 5m) evicted via `TransactionSynchronization.afterCommit`.
- Cloudinary upload + SHA-256 **file-hash dedup** + local `/uploads/**` fallback, max 5 MB × 10 images.
- Enums: `HotelStatus (ACTIVE, INACTIVE, UNDER_MAINTENANCE, DELETED)` · `PropertyType (HOTEL, VILLA, APARTMENT)` · `FacilityCategory (GENERAL, INTERNET, FOOD, FITNESS, WELLNESS, RECREATION, BUSINESS, TRANSPORTATION, ACCESSIBILITY, FAMILY, SECURITY, DINING)`.
- `propertyType` on `hotels` (default `HOTEL`); admin create/update + public/admin list filter via `?propertyType=`.

### 🛏️ room-service — Catalog, Pricing & Inventory Engine
**Endpoints (admin `/api/admin`, public `GET /api/rooms*`, internal `/api/internal`)** — rooms, units (incl. `bulk`), prices, policies, images, compositions, availabilities (incl. `bulk`), amenities.

| Notable path | Purpose |
|---|---|
| `POST /api/admin/rooms/{roomUnitId}/occupy?assignedToBookingId=` | Occupancy hook from booking check-in |
| `POST /api/admin/rooms/{roomUnitId}/checkout?bookingId=` | Check-out → sets `DIRTY` + creates housekeeping task |
| `GET /api/rooms?hotelId=&keyword=&minCapacity=&maxPrice=` | **Public search** (JPA Specifications) |
| `GET /api/rooms/{roomId}/availability?from=&to=` | Public availability window |
| `GET /api/rooms/{roomId}/prices/quote?date=` | Price quote (override-aware, cached 30m) |
| `GET /api/rooms/{roomId}/policies/grouped` | Policies grouped by type |
| `POST /api/internal/rooms/{roomId}/availability/reserve` · `/release` | **Pessimistic-locked inventory reserve/release** |
| `GET /api/internal/rooms/{roomId}/policies/refund` | Refund policy snapshot for booking-service |
| `POST /api/internal/rooms/units/{unitId}/occupy` · `/checkout` | Internal booking lifecycle hooks; avoids granting room-admin access to front-desk users |
| `PUT /api/internal/rooms/units/{unitId}/status` | Publishes `ROOM_READY` on → `AVAILABLE` |

**Dev seeders** (`app.seeder.enabled` / `APP_SEEDER_ENABLED`, default `false` locally; Docker Compose sets `true`)
- Order: `RoomSeeder` → `RoomImageSeeder` → units / availability / amenities / compositions / prices / policies (Orders 1–9). Seeders fill missing data per hotel or room, so adding catalog entries does not duplicate existing data.
- **Hotel dependency:** every active hotel receives rooms. The original demo hotels use bespoke catalogs; newly added hotels receive a deterministic Standard/Deluxe/Executive/Family Suite catalog. Compose waits for a healthy `hotel-service` before starting `room-service`.
- **Images:** `HotelImageSeeder` and `RoomImageSeeder` use frontend assets under `public/images/seed` (hotel-specific thumbnails and two reusable room images per room-name tier), so the demo catalog renders without external hotlinks or Cloudinary.

**Inventory engine (`RoomAvailabilityServiceImpl`)**
- Model: `available = total − reserved − maintenance − (today: dirty/cleaning)`.
- Status resolution: `CLOSED` → `SOLD_OUT`/`MAINTENANCE` → `LIMITED (≤2)` → `AVAILABLE`.
- `reserve`/`release` lock rows with `@Lock(PESSIMISTIC_WRITE)` + 5s timeout, overbooking-guarded, iterate `checkInDate.datesUntil(checkOutDate)`.
- Prices: **overlap-prevention** on date ranges, quote falls back to `basePrice`.
- Policies: `RefundFeeType (NONE, PERCENT, FULL, FIRST_NIGHT)`, `RoomPolicyType (CHECK_IN, CHECK_OUT, BREAKFAST, EXTRA_BED, REFUND, SMOKING, PET, CHILD, GENERAL)`.
- Images: 3-level dedup (batch → SHA-256 global hash → deterministic public_id `roomly/shared/{hash}`).

### 📅 booking-service — Booking Lifecycle & Cancellation
**Endpoints**

| Method | Path | Access | Notes |
|---|---|---|---|
| `POST` | `/api/bookings` | JWT | Creates booking; validates capacity, availability, prices; **reserves inventory** |
| `GET` | `/api/bookings/{id}` · `/code/{code}` | JWT (owner/ADMIN) | Ownership-enforced |
| `POST` | `/api/admin/bookings/{id}/confirm` | ADMIN/RECEPTIONIST | Sets `CONFIRMED`+`PAID` |
| `POST` | `/api/admin/bookings/{id}/check-in` | ADMIN/RECEPTIONIST | Rejects **before date** & **before hotel check-in time** |
| `POST` | `/api/admin/bookings/{id}/check-out` | ADMIN/RECEPTIONIST | Releases availability + syncs unit check-out |
| `POST` | `/api/bookings/{bookingId}/cancel` | JWT | **Full cancellation workflow** |
| `GET` | `/api/bookings/{bookingId}/cancellation` | JWT | Cancellation record |
| `GET` | `/api/admin/cancellations?status=` | ADMIN | List cancellations |
| `GET` | `/api/internal/bookings/{id}` | internal | Full snapshot (nights + guests) for invoice-service |
| `POST` | `/api/internal/bookings/{id}/payment-sync` | internal | Payment-status reconciliation |

**Cancellation & refund workflow**
- Actors: `CancelledByRole (CUSTOMER, ADMIN, RECEPTIONIST, HOUSEKEEPING, SYSTEM)` · Type: `CancellationType (CUSTOMER_CANCELLED, HOTEL_CANCELLED, NO_SHOW_CANCELLED, SYSTEM_EXPIRED)`.
- `CancellationPolicyEvaluator` computes fee/refund from the **snapshot**: free-cancel window (by `freeCancelDays`), then `NONE`/`PERCENT`/`FIRST_NIGHT`/`FULL` fee types with HALF_UP rounding.
- Unpaid cancel → booking `CANCELLED` committed in a `REQUIRES_NEW` nested tx + payment cancel (if cancellable) + `BOOKING_CANCELLED` event.
- Paid refundable → creates `BookingRefund` (`RF-…` code, gateway `MIDTRANS`), publishes `REFUND_REQUESTED`, calls payment-service refund, marks `REFUNDED`; on failure publishes `REFUND_FAILED`.
- Inventory released once per cancel; **idempotent** (terminal bookings never re-release).
- Race-guard: booking is committed `CANCELLED` *first* so a Midtrans expire webhook can never emit `PAYMENT_EXPIRED` after a user cancel.

**Schedulers**
- `cancelExpiredBookings` (60 s) — releases inventory + `BOOKING_EXPIRED` for expired `PENDING` holds (15 min default).
- `BookingNoShowScheduler` (cron `booking.noshow.cron`, default `0 15 0 * * *`) — `CONFIRMED` bookings with `checkOutDate < today` → `NO_SHOW`, release inventory, audit `NO_SHOW_CANCELLED` (no auto-refund), publish `BOOKING_NO_SHOW`.
- `BookingReminderScheduler` — check-in reminder (daily 09:00, cron `0 0 9 * * *`), check-out reminder (07:00).
- Check-in only allowed for `CONFIRMED`/`PENDING` while `checkInDate <= today < checkOutDate` (rejects `NO_SHOW` and late stays).

### 💳 payment-service — Midtrans Money Engine
**Endpoints**

| Method | Path | Access | Notes |
|---|---|---|---|
| `POST` | `/api/payments` | JWT (owner) | Creates payment, reuses existing PENDING Snap token |
| `GET` | `/api/payments/{id}` · `/booking/{bookingId}` | JWT (owner) | |
| `POST` | `/api/payments/webhook` | public | **HMAC SHA-512 verified**; `PROCESSED` / `INVALID_SIGNATURE` / `IGNORED` / `ERROR` ack |
| `POST` | `/api/payments/{id}/cancel` | JWT | Cancels Midtrans tx (PAID must use refund) |
| `POST` | `/api/payments/{id}/refund` | staff | Midtrans refund; booking must be `CANCELLED`/`EXPIRED`/`NO_SHOW` unless ADMIN `{force:true, reason}` |
| `GET` | `/api/admin/payments?status=` | ADMIN | Search |
| `POST` | `/api/admin/payments/{id}/expire` | ADMIN | Manual expire |
| `GET` | `/api/internal/payments/{id}` · `/by-booking/{bookingId}` | internal | Lookups |
| `POST` | `/api/internal/payments/{id}/cancel` · `/refund` | internal | Money actions for booking-service (no booking-status guard) |

**Notable internals**
- `PaymentStatus (UNPAID, PENDING, PAID, FAILED, EXPIRED, REFUNDED, CANCELLED)`; terminal statuses ignore webhook retries (`findByIdForUpdate` row lock).
- Status mapping: `settlement/capture→PAID`, `expire→EXPIRED`, `cancel/deny→CANCELLED`, `refund/partial_refund→REFUNDED`.
- Staff refund guard: active bookings are rejected; booking-cancel internal refund skips the guard (sync then sets `CANCELLED`).
- Webhook idempotency + **event suppression** when the booking is already cancelled (checks booking-service).
- Full `payment_events` audit trail (`from_status → to_status`, raw payload).
- `BookingPaymentSyncService` pushes status back to booking-service; `hydrateRequestFromBooking` **rejects any amount/currency/user mismatch** — booking-service is the money source of truth.

### 🔔 notification-service — Omnichannel Dispatch
**Endpoints**

| Method | Path | Access |
|---|---|---|
| `GET` | `/api/notifications` · `/my` · `/unread` · `/unread-count` | JWT (recipient only) |
| `GET` `PATCH`/`POST` | `/api/notifications/{id}` · `/{id}/read` | JWT |
| `PATCH` | `/api/notifications/read-all` | JWT |
| `GET` `PATCH` | `/api/notifications/preferences` | JWT |
| `GET` | `/api/admin/notifications` | ADMIN |
| `POST` | `/api/admin/notifications/send` | ADMIN (manual broadcast) |
| `GET` `POST` `PATCH` | `/api/admin/notification-templates[/{id}]` | ADMIN |
| `POST` | `/api/internal/notifications` · `/send` · `/bulk` | internal (operational fallback) |

**Notable internals**
- Channels: `NotificationChannel (IN_APP, EMAIL)` · `DeliveryStatus` + `NotificationDeliveryLog`; `NotificationRetryScheduler` retries failed deliveries.
- `TemplateRenderer` hydrates placeholders; `RecipientResolver`/`AuthInternalClient` resolve users/hotels/roles; email via Gmail SMTP.
- Recipient always from JWT, never from request.

### 🧹 housekeeping-service — Task Orchestration
**Endpoints**

| Method | Path | Access |
|---|---|---|
| `GET` | `/api/admin/housekeeping/tasks?status=&hotelId=&assignedToUserId=` | ADMIN/RECEPTIONIST/HOUSEKEEPING/MAINTENANCE |
| `GET` | `/api/admin/housekeeping/room-units/{id}/tasks` · `/tasks/pending` | ADMIN/RECEPTIONIST/HOUSEKEEPING/MAINTENANCE |
| `POST` | `/api/admin/housekeeping/tasks` | ADMIN/RECEPTIONIST |
| `PATCH` | `/api/admin/housekeeping/tasks/{id}` · `/api/admin/housekeeping/tasks/{id}/cancel` | ADMIN/RECEPTIONIST |
| `PATCH` | `/api/admin/housekeeping/tasks/{id}/start?assignedToUserId=` · `/api/admin/housekeeping/tasks/{id}/complete` | ADMIN/HOUSEKEEPING/MAINTENANCE |
| `POST` | `/api/internal/housekeeping/tasks` | internal (room check-out hook) |

**Notable internals**
- `TaskType (CLEANING, INSPECTION, MAINTENANCE)` · `Status (PENDING, IN_PROGRESS, DONE, CANCELLED)`.
- Completing a task calls room-service `PUT /api/internal/rooms/units/{unitId}/status` → triggers `ROOM_READY` event.
- Publishes `housekeeping.task.created|started|completed` with role routing (`HOUSEKEEPING`/`RECEPTIONIST`/`ADMIN`).

### 🧾 invoice-service — Immutable Financial Documents
**Endpoints**

| Method | Path | Access |
|---|---|---|
| `GET` | `/api/invoices` · `/{id}` · `/code/{number}` · `/booking/{bookingId}` · `/{id}/pdf` | JWT (owner, 403 on cross-user guess) |
| `GET` | `/api/admin/invoices` (multi-filter search) · `/{id}` · `/{id}/history` · `/{id}/pdf` | ADMIN |
| `POST` | `/api/admin/invoices/{id}/void` · `/resend` | ADMIN |
| `POST` | `/api/internal/invoices/from-payment/{paymentId}` · `/from-booking/{bookingId}` | internal (idempotent replay) |
| `GET` | `/api/internal/invoices/{id}/pdf` | internal |

**Notable internals**
- `InvoiceStatus (DRAFT, ISSUED, VOID, REFUNDED)`; all money/identity columns `updatable=false`.
- Driven by RabbitMQ `PAYMENT_SUCCESS` (generate) & `REFUND_SUCCESS` (mark refunded); **idempotent** — one invoice per booking (`uk_invoices_booking_id`).
- `InvoiceNumberGenerator` daily-sequence numbers; `InvoiceAuditRecorder` event history; OpenPDF receipts.
- Publishes `invoice.issued` / `invoice.voided` / `invoice.refunded`.

### ⭐ review-service — Verified-Stay Reviews
**Endpoints**

| Method | Path | Access |
|---|---|---|
| `POST` | `/api/reviews` | JWT — verifies the stay against booking-service |
| `GET` | `/api/reviews/me` · `/api/reviews/{id}` | JWT |
| `GET` | `/api/hotels/{hotelId}/reviews` · `/api/rooms/{roomId}/reviews` | public |
| `GET` | `/api/hotels/{hotelId}/rating-summary` · `/api/rooms/{roomId}/rating-summary` | public |
| `GET` | `/api/admin/reviews` | ADMIN |
| `PATCH` | `/api/admin/reviews/{id}/hide` | ADMIN |
| `DELETE` | `/api/admin/reviews/{id}` | ADMIN |

**Notable internals**
- `Review (rating 1–5, title, comment, isVerifiedStay, isAnonymous, helpfulCount)` + unique `reviewCode` (`R-…`), `uk_reviews_booking_id` (one review per stay).
- `ReviewStatus (PENDING, APPROVED, REJECTED, HIDDEN)`; `ReviewSummary` aggregates hotel/room averages.
- Publishes `review.created` / `review.hidden` / `review.deleted`.

---

## 📨 Domain Events Catalog

| Event | Routing Key | Publisher |
|---|---|---|
| `BOOKING_CREATED` | `booking.created` | booking-service |
| `BOOKING_CONFIRMED` | `booking.confirmed` | booking-service |
| `BOOKING_CANCELLED` | `booking.cancelled` | booking-service |
| `BOOKING_EXPIRED` | `booking.expired` | booking-service |
| `BOOKING_NO_SHOW` | `booking.noshow` | booking-service (no-show scheduler) |
| `PAYMENT_CREATED` | `payment.created` | payment-service |
| `PAYMENT_SUCCESS` | `payment.success` | payment-service → **invoice-service** |
| `PAYMENT_FAILED` | `payment.failed` | payment-service |
| `PAYMENT_EXPIRED` | `payment.expired` | payment-service |
| `PAYMENT_CANCELLED` | `payment.cancelled` | payment-service |
| `REFUND_REQUESTED` / `SUCCESS` / `FAILED` | `refund.requested` / `refund.success` / `refund.failed` | booking-service + payment-service |
| `INVOICE_ISSUED` / `VOIDED` / `REFUNDED` | `invoice.issued` / `invoice.voided` / `invoice.refunded` | invoice-service |
| `CHECKIN_REMINDER` / `SUCCESS` / `CHECKOUT_REMINDER` / `SUCCESS` | `stay.checkin.*` / `stay.checkout.*` | booking-service (+ reminder scheduler) |
| `HOUSEKEEPING_TASK_CREATED` / `STARTED` / `COMPLETED` | `housekeeping.task.*` | housekeeping-service |
| `ROOM_READY` | `housekeeping.room.ready` | room-service |
| `REVIEW_CREATED` / `HIDDEN` / `DELETED` | `review.*` | review-service |

**Consumers:** `notification-service` (wildcard `booking.# payment.# refund.# invoice.# stay.# housekeeping.#`) · `invoice-service` (`payment.success`, `refund.success`).

---

## 🔐 Security Model

1. **JWT (HS256)** — `Authorization: Bearer` **or** `access_token` HttpOnly cookie (`SameSite=Lax`, configurable `Secure`). Claims: `userId`, `role`, `type (ACCESS|REFRESH)`, `hotelId`.
2. **Refresh rotation** — every refresh issues a new pair; the old token is compared against Redis, mismatch = reuse-attack alarm.
3. **Admin OTP** — 6-digit, BCrypt-hashed, Redis TTL 5 min, delivered by email.
4. **Zero-trust internal mesh** — `/api/internal/**` requires `X-Internal-Token` (constant-time compare); OpenFeign interceptors attach it automatically.
5. **Ownership enforcement** — booking, payment, notification & invoice reads are always filtered by the authenticated `UserPrincipal`; `ADMIN/RECEPTIONIST` overrides.
6. **Input integrity** — payment create re-validates amount/currency/user against the booking; booking create rejects a spoofed `userId` for CUSTOMERs; check-in enforces hotel local check-in time.
7. **CORS** — per-service, default origin `http://localhost:5173`.

---

## 🚦 Distributed Rate Limiting

Two complementary layers:

| Layer | Where | Mechanism | Scope |
|---|---|---|---|
| Edge | `gateway` (`GatewayRateLimitFilter`, `Order=-1`) | In-memory sliding-window counter per client IP; idle counters evicted every 5 min | Anonymous traffic (JWT-bearing requests skip) |
| Service | auth / hotel / room | **Bucket4j + Redis** (`Bucket4jLettuce.casBasedBuilder`, `ExpirationAfterWriteStrategy` 24h) | Per-user (`user:<email>`) or per-IP, keyed by path |

Sample limits (auth-service): `login 5/min` · `google 5/min` · `register 3/min` · `verify-otp 5/min` · `refresh 20/min` · `me 60/min` · default `100/min`.

On breach: `429` + `Retry-After` + `X-Rate-Limit-Remaining` headers.

---

## 🗃️ Database & Migrations

- **One PostgreSQL 16 database** (`hotel_management_db`) shared by all services — each schema is versioned by its **own Flyway history table** and `ddl-auto: validate`, so domain boundaries stay enforced at the data layer.
- History tables: `flyway_schema_history_auth`, `…_hotel`, `…_room`, `…_housekeeping`, `…_notification`, `…_invoice`, `…_review`.
- Sample migrations: `V1__create_users_table.sql`, `V2__add_status_and_hotel_id_to_users.sql`, `V1__create_hotel_tables.sql` (hotel), room-service `V1–V10` (units, prices, policies, images, availability, compositions), invoice `V1–V4` (invoices, items, audit, sequences).

---

## 🚀 Getting Started

### Prerequisites
- **JDK 21** · Maven 3.9+
- **Docker Desktop** (recommended for infra) or local **PostgreSQL 16, Redis 7, RabbitMQ 3**

### 1. Infrastructure (one command)
```bash
docker compose up -d
```
Starts PostgreSQL (host `5433`), Redis (`6379`), RabbitMQ (`5672` + mgmt `15672`), then the whole fleet with health-gated `depends_on`.

### 2. Build (root reactor builds all 12 modules)
```powershell
# Windows
.\mvnw.cmd clean install -DskipTests

# Linux/macOS
./mvnw clean install -DskipTests
```
> `-DskipTests` is only for speed; tests exist in the auth & discovery modules.

### 3. Boot order (or use `docker compose`)
1. `discovery-service` (:8761) — wait for "Started" / `curl :8761/actuator/health`
2. `gateway` (:8080)
3. `auth-service` (:8081)
4. The rest (`hotel` → `room` → `booking` → `payment` → `notification` → `housekeeping` → `invoice` → `review`)

### 4. Verify
```bash
curl http://localhost:8080/discovery-service/actuator/health
curl "http://localhost:8080/hotel-service/api/hotels?keyword=bali&page=0&size=10"
curl "http://localhost:8080/room-service/api/rooms?hotelId=1&minCapacity=2&maxPrice=3000000"
```

> The gateway routes dynamically as `/` + lower-cased service-id + original path (Eureka discovery locator). Frontend origin `http://localhost:5173` is CORS-whitelisted.

---

## 🔑 Environment Variables

| Variable | Purpose | Default |
|---|---|---|
| `POSTGRES_DB` / `_USER` / `_PASSWORD` | PostgreSQL credentials | `hotel_management_db` / `postgres` / `password123` |
| `JWT_SECRET` | HMAC signing key | `ThisIsMySuperSecretKeyForHotelManagementApplication2026` |
| `JWT_ACCESS_EXPIRATION_MS` / `_REFRESH_` | Token TTLs | `86400000` (24h) / `604800000` (7d) |
| `INTERNAL_TOKEN_SECRET` | `X-Internal-Token` value | `Roomly-Internal-Service-Secret-2026` |
| `RABBITMQ_USERNAME` / `_PASSWORD` / `_HOST` / `_PORT` | Broker | `roomly` / `roomly123` / `rabbitmq` / `5672` |
| `ROOMLY_EVENTS_ENABLED` | Event publishing toggle | `true` |
| `MIDTRANS_SERVER_KEY` / `_CLIENT_KEY` | Midtrans sandbox keys | — |
| `CLOUDINARY_CLOUD_NAME` / `_API_KEY` / `_API_SECRET` | CDN uploads | — |
| `MAIL_USERNAME` / `_PASSWORD` / `_FROM` / `_FROM_NAME` | Gmail SMTP app password | — |
| `ADMIN_EMAIL` / `ADMIN_PASSWORD` | Bootstrap admin | `admin@roomly.com` / `Admin@123` |
| `APP_CORS_ALLOWED_ORIGIN` | Allowed frontend origin | `http://localhost:5173` |
| `APP_COOKIE_SECURE` / `_SAME_SITE` | Cookie flags | `false` / `Lax` |
| `APP_SEEDER_ENABLED` | room-service catalog seeders (rooms, Unsplash images, units, …) | `false` (Compose: `true`) |
| `INVOICE_NUMBER_PREFIX` / `_PADDING` | Invoice number format | — |

Copy `.env.example` → `.env` and fill in the secrets before `docker compose up`.

---

## 🧪 API Examples

**Register**
```bash
curl -X POST http://localhost:8080/auth-service/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Budi","email":"budi@mail.com","password":"Passw0rd!"}'
```

**Create booking**
```bash
curl -X POST http://localhost:8080/booking-service/api/bookings \
  -H "Cookie: access_token=<JWT>" \
  -H "Content-Type: application/json" \
  -d '{"userId":2,"roomId":5,"checkInDate":"2026-08-10","checkOutDate":"2026-08-13",
       "adultCount":2,"childCount":1,"guests":[{"fullName":"Budi","email":"budi@mail.com"}]}'
```

**Create payment → get Midtrans Snap token**
```bash
curl -X POST http://localhost:8080/payment-service/api/payments \
  -H "Cookie: access_token=<JWT>" -H "Content-Type: application/json" \
  -d '{"bookingId":42}'
```

**Cancel booking (refund policy evaluated from snapshot)**
```bash
curl -X POST http://localhost:8080/booking-service/api/bookings/42/cancel \
  -H "Cookie: access_token=<JWT>" \
  -d '{"reason":"Change of plans"}'
```

**Download invoice PDF**
```bash
curl -OJ http://localhost:8080/invoice-service/api/invoices/7/pdf \
  -H "Cookie: access_token=<JWT>"
```

---

## 📁 Project Structure

```
Roomly/
├── pom.xml                       # Maven reactor (12 modules)
├── docker-compose.yml            # Postgres 16 + Redis 7 + RabbitMQ 3 + full fleet
├── .env                          # Runtime secrets
├── common/                       # Shared: messaging, JWT, security, exceptions
├── discovery-service/
│   └── discovery-service/        # Eureka server (:8761)
├── gateway/
│   └── gateway/                  # Reactive gateway (:8080)
├── auth-service/
│   └── hotel-management-system/  # Identity (:8081)
├── hotel-service/
│   └── hotel-service/            # Property catalog (:8082)
├── room-service/                 # Rooms, pricing, availability engine (:8083)
├── booking-service/              # Bookings, cancellation & refunds (:8084)
├── payment-service/              # Midtrans engine (:8085)
├── notification-service/         # Event consumer → IN_APP/EMAIL (:8086)
├── housekeeping-service/         # Task orchestration (:8087)
├── invoice-service/              # Immutable invoices + PDF (:8088)
├── review-service/               # Verified-stay reviews (:8089)
└── uploads/                      # Local image fallback storage
```

---

<div align="center">

**Roomly** — *Designed with modularity. Coded for the future.*

</div>
