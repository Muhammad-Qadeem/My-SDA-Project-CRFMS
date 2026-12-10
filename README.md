# DriveEasy CRFMS (Car Rental & Fleet Management System)

Spring Boot 3 (Java 17) + Thymeleaf + Bootstrap 5 + Spring Security + JPA/Hibernate + PostgreSQL (H2 profile for a quick demo).

## Run
Option A - PostgreSQL:
    docker compose up -d
    mvn spring-boot:run
Option B - no database install (H2 file DB, PostgreSQL mode):
    mvn spring-boot:run -Dspring-boot.run.profiles=h2

Open http://localhost:8080 (Bootstrap loads from CDN, so internet is needed for styling).
Sample data is seeded on first start. All demo passwords: `password123`

| Role | Login |
|---|---|
| Admin | admin@driveeasy.pk |
| Branch staff | staff@driveeasy.pk |
| Fleet manager | fleet@driveeasy.pk |
| Driver | driver1@driveeasy.pk, driver2@driveeasy.pk |
| Customer (verified) | customer@driveeasy.pk |
| Customer under 21 | young@driveeasy.pk (self-drive blocked) |
| Unverified customer | new@driveeasy.pk |

## Demo flow
1. Customer: Search & Book -> pick dates -> live availability/price -> pay simulated deposit (any 16 digits).
2. Customer: My Bookings -> sign agreement.  (new@ : upload CNIC+license under Documents.)
3. Staff: Verification (approve/reject), Customers (blacklist), Bookings -> assign driver -> record pickup (photos, fuel, odometer).
4. Driver: My Trips -> update status (EN_ROUTE, ARRIVED, TRIP_STARTED, TRIP_COMPLETED).
5. Staff: Bookings -> Record return -> bill is computed, deposit deducted, invoice generated.
6. Customer: rate the rental / file complaint; Staff resolves under Complaints.
7. Fleet/Admin: dashboard, CSV exports, vehicles CRUD, maintenance (start = vehicle unbookable).
8. Admin: branches, users, categories & rates.

## Business rules
- Billing: rent = days x vehicle daily rate (days = ceil(hours/24)); driver = days x category driver rate; late fine = ceil(late hours) x category rate;
  fuel shortfall = (pickup% - return%) x Rs 10; extra km beyond included km/day x extra-km rate; damage entered by staff; different return branch fee Rs 1,500.
  Refund = deposit - total (if negative, a balance due is shown).
- Cancellation: free if 24h+ before pickup, else 20% of the deposit is kept.
- Double booking is prevented by a pessimistic row lock on the vehicle plus a date-overlap check inside one transaction.
- Vehicle status (AVAILABLE / BOOKED / RENTED / UNDER_MAINTENANCE) is derived automatically from bookings and maintenance events.
- A scheduler (every minute) creates pickup/return reminders, late-return alerts and service-due alerts.
