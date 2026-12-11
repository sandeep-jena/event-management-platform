# Event Management & Registration Platform

## Project Overview

Organizations can create events, build event pages, and collect registrations.
Visitors can open a published event page and register without an account.
Organizers can view participants and download their details as CSV.

## Tech Stack

- Java 25 and Spring Boot 4 build the backend APIs.
- Spring Data JPA stores application data in PostgreSQL 17.
- Spring Security and JWT protect organizer APIs. BCrypt hashes passwords.
- React builds the organizer screens and public event pages.
- Vite runs the frontend locally and creates the frontend build.
- Tailwind CSS provides responsive layouts and shared styling.
- Maven Wrapper runs backend builds without a global Maven installation.

## Project Architecture

The diagram below shows how the frontend, backend, and database are connected.

![Project architecture](docs/architecture.png)

## Features Implemented

- Organization signup, login, and client-side logout.
- Event creation, editing, listing, details, and publishing/unpublishing.
- Backend event deletion API.
- Landing page heading, highlights, colors, fonts, and editable sections.
- Event Description is used in the landing page and preview.
- Custom registration fields with ordering, options, and required flags.
- Field types: TEXT, EMAIL, PHONE, NUMBER, DROPDOWN, RADIO, CHECKBOX, DATE.
- PHONE answers use exactly 10 digits when supplied.
- Optional free ticket categories with category and event capacity limits.
- Public event pages and participant registration with a unique registration ID.
- Checks registration dates and duplicate emails. Prevents registrations when seats are full.
- Sends confirmation emails after registration when email delivery is enabled.
- Participant counts, email search, ticket filters, answers, and CSV export.
- Organizers can manage only their own events.

## Project Structure

- `backend/` contains Spring Boot code, configuration, and tests.
- Backend packages cover organizations, events, landing pages, forms, tickets,
  and participants, using controllers, services, repositories, entities, and DTOs.
- `frontend/` contains the React app, Vite setup, and Tailwind styles.
- `frontend/src/` contains organizer editors and public registration screens.
- `.env.example` lists example settings. It contains no working credentials.

## Database

- `organizations` stores organizer account details.
- `events` belongs to an organization and has a unique public slug.
- `landing_pages` stores an event's optional page settings.
- `landing_page_sections` stores sections belonging to a landing page.
- `registration_form_fields` belongs to an event.
- `registration_field_options` stores choices for a registration field.
- `ticket_categories` belongs to an event.
- `participant_registrations` belongs to an event and optionally a ticket category.
- Participant answers are stored as JSONB in the registration row, using field IDs.
- An email can register only once per event.
- Hibernate updates the local schema. Startup SQL allows ticketless registrations
  by removing NOT NULL from the registration ticket-category column.
- The database user needs permission to create and alter application tables.

## How to Run Locally

- Install JDK 25, PostgreSQL 17, and a current Node.js LTS release with npm.
- The following commands use Windows PowerShell.
- Start PostgreSQL and connect using your local database user:

```powershell
psql -h localhost -p 5432 -U postgres
```

- Create the database once, then exit psql:

```sql
CREATE DATABASE event_management_db;
\q
```

- Set environment variables in the terminal that will start the backend:

```powershell
$env:DB_HOST = 'localhost'
$env:DB_PORT = '5432'
$env:DB_NAME = 'event_management_db'
$env:DB_USERNAME = 'your-local-postgres-user'
$env:DB_PASSWORD = '<your-local-database-password>'
$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$rng.Dispose()
$env:APP_MAIL_ENABLED = 'false'
```

- Replace placeholders locally. Never commit real passwords or JWT secrets.
- Defaults are localhost, port 5432, database event_management_db, and user postgres.
- Backend HTTP port defaults to 8080. `SERVER_PORT` can override it.
- `.env.example` is a reference. Spring Boot does not load the root `.env` automatically.
- Start the backend from the project root:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

- In another terminal, start the frontend from the project root:

```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```

- Organizer login/signup: `http://localhost:5173/`.
- Public event page: `http://localhost:5173/event/<published-event-slug>`.
- Backend health: `http://localhost:8080/api/health`.
- Vite may use another port if 5173 is busy; check its terminal output.
- The Vite development server forwards `/api` requests to localhost:8080.
- For another backend address, set `VITE_API_BASE_URL` in the frontend terminal
  before starting Vite. Vite reads this value from the terminal environment.

### Optional Gmail Confirmation Emails

- Enable Google 2-Step Verification and create a Gmail App Password.
- Use the App Password, not your normal Gmail password.
- Set these in the backend terminal before starting or restarting Spring Boot:

```powershell
$env:APP_MAIL_ENABLED = 'true'
$env:MAIL_USERNAME = '<your-gmail-address>'
$env:MAIL_PASSWORD = '<your-gmail-app-password>'
```

- Mail uses smtp.gmail.com, port 587, authentication, and required STARTTLS.
- Sending is disabled by default. Registration still succeeds if email delivery fails.

## Test Account

- Email: demo@example.com
- Password: Demo@8260

For a fresh local setup, create an organization using the signup page with these credentials.

## Testing

- Backend tests and package build, from `backend/`:
  `.\mvnw.cmd test package -q`
- Frontend production build, from `frontend/`: `npm.cmd run build`.
- Tests cover service validation and selected API/security behavior.
- Most backend tests use mock database calls. Live PostgreSQL and Gmail need separate testing.

## Features Not Implemented

- Separate administrator panel, QR tickets, paid tickets, or payments.
- Password reset, refresh tokens, and confirmation email retries.
- File uploads. Existing image fields accept URLs.
- A deployed environment is not configured in this repository.

## Known Issues / Limitations

- Organizer login is kept in memory. Refreshing the browser requires login again.
- Unsaved editor changes are lost when leaving the selected event.
- Participant data is not paginated.
- Edited or deleted form fields do not preserve old field labels for reporting.
- Creating events with the same name at the same time may cause a duplicate slug error.
- Events or tickets linked to existing participants may not be deleted.
- Production hosting needs an `/event/*` frontend fallback and `/api` forwarding.
- There is no automated frontend test or lint script in package.json.

## Assumptions

- All tickets are free, and ticket categories are optional.
- PostgreSQL runs locally for this assignment.
- An event's end time follows its start time on the same day.
- Registration start and end times are checked. The editor accepts local time.
- Submitted answers are checked against the event's form using field IDs.
- Emails are sent after registration is saved. Failed emails are not retried automatically.

## Demo Video

[Watch the project demo on YouTube](https://youtu.be/odPueEFIf9c)

The video demonstrates the main event creation and registration flow.