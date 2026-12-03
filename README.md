# Hotel Management System (Final Submission Version)

Full-stack hotel project with secure login, role-based access, room control, booking flow, check-in/check-out, billing receipt, and image-based room gallery.

## Tech Stack

- Backend: Spring Boot 3, JPA/Hibernate, MySQL
- Frontend: React + Vite

## Major Features

- User signup/login and admin login
- Role-based access:
  - `ADMIN`: full control (rooms, all bookings, checkout, dashboard)
  - `USER`: room browsing, own check-in/check-out, own receipt and bookings
- Room module with images
- Booking module with check-in/check-out workflow
- Billing receipt generation after checkout
- Dashboard KPIs (rooms, check-ins, bookings, revenue, pending amount)

## Default Demo Accounts

- Admin: `admin@hotel.com` / `Admin@123`
- User: `user@hotel.com` / `User@123`

## Run Backend

```powershell
cd backend
mvn spring-boot:run
```

Backend URL: `http://localhost:8080`

MySQL default connection is in `backend/src/main/resources/application.properties`.
If needed set:

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_password"
```

## Run Frontend

```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```

Frontend URL: `http://localhost:5173`

## Main APIs

- Auth:
  - `POST /api/auth/signup`
  - `POST /api/auth/login`
  - `POST /api/auth/admin/signup`
- Rooms:
  - `GET /api/rooms`
  - `POST /api/rooms` (admin)
  - `PUT /api/rooms/{id}` (admin)
  - `DELETE /api/rooms/{id}` (admin)
- Bookings:
  - `POST /api/bookings/check-in`
  - `POST /api/bookings/{id}/check-out`
  - `GET /api/bookings` (admin)
  - `GET /api/bookings/my` (user)
  - `GET /api/bookings/{id}/receipt`
- Dashboard:
  - `GET /api/dashboard` (admin)

All protected endpoints require:

```http
Authorization: Bearer <token>
```
