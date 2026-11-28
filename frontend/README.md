# MediCare frontend (React + Vite)

Talks only to the API gateway (default http://localhost:8080).

## Run
Needs Node.js 18 or newer.

    npm install
    npm run dev

Open http://localhost:5173 and log in.

- Start the backend first (Eureka, auth, doctor, billing, appointment, gateway) and MySQL.
- Default admin: `admin` / `admin123`. Patients register themselves on the Register tab.
- Gateway on another host or port? Edit `VITE_API_URL` in `.env` and restart `npm run dev`.
- The gateway only allows the origins http://localhost:5173 and http://localhost:3000
  (see `globalcors` in api-gateway `application.yml`). If you run the frontend on another port, add it there.

## What each role can do
| | Patient | Doctor / Admin |
|---|---|---|
| Browse doctors, view and book free slots | yes | yes |
| Add / delete doctors, add slots | no | yes |
| Appointments page | own bookings, can cancel | all bookings, search by patient, cancel, complete |
| Complete appointment (creates invoice) | no | yes |
| Invoices page | own invoices, pay | all invoices, pay |

## Structure
    src/api.js               fetch wrapper: base URL, Bearer token, error messages, auto-logout on 401
    src/AuthContext.jsx      login state (kept in localStorage)
    src/components/          Layout (navbar + route guard), SlotsPanel, Notice, StatusBadge
    src/pages/               AuthPage, Doctors, Appointments, Invoices
    src/styles.css           all styling

## Build / deploy
    npm run build            static files in dist/
    docker build -t medicare-frontend .   (nginx image; the API URL is fixed at build time,
                                           use --build-arg VITE_API_URL=http://your-gateway:8080)
The medicare-deploy docker-compose.yml starts it on http://localhost:3000.
