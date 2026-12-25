# SnapLink

A full-stack URL shortener: create short links with custom aliases and expiry dates, then see when, where and on what device they were clicked.

**Stack:** Java 21, Spring Boot 3, Spring Security (JWT), Spring Data JPA, MySQL 8, Flyway, React 19, Vite

![Dashboard](docs/screenshots/dashboard.jpg)
![Analytics for one link, with sample data](docs/screenshots/analytics.jpg)

## Features

- Register and sign in; each user sees and manages only their own links
- Random 7-character codes or custom aliases, optional expiry, on/off switch
- Search, sorting and pagination done in the database
- Analytics per link: clicks per day, top referrers, devices and browsers
- Swagger UI for trying the API

## Run it

You need Java 21+, Maven, Node 22+ and MySQL 8.

**API** (http://localhost:8080). Flyway creates the tables on first start.

```bash
export SPRING_DATASOURCE_PASSWORD=your_mysql_password   # PowerShell: $env:SPRING_DATASOURCE_PASSWORD="..."
mvn spring-boot:run
```

Or run the API and MySQL together with Docker: `docker compose up --build`

**Frontend** (http://localhost:5173)

```bash
cd frontend
npm install
npm run dev
```

Swagger UI: http://localhost:8080/swagger-ui/index.html

## Tests

```bash
mvn test                        # 56 tests, no setup needed (in-memory H2)
cd frontend && npm test         # 20 tests
```

`SnapLinkApiTest` sends HTTP requests through the real security filters, services and SQL. CI runs it again on MySQL 8, because H2 and MySQL do not behave identically.

## How it works

```mermaid
flowchart LR
  B[React app] -->|JSON + JWT| F[JwtFilter]
  V[Visitor] -->|GET /code| F
  F --> C[Controllers] --> S[Services] --> R[Repositories] --> D[(MySQL)]
```

`users` 1 → many `urls` 1 → many `click_events`

### Design decisions

| Decision | Reason |
|---|---|
| `UPDATE ... SET click_count = click_count + 1` | Reading the count in Java and saving it back loses clicks when visitors arrive together. A test sends 100 clicks from 8 threads and expects exactly 100. |
| `click_count` as well as `click_events` | The list and totals need a fast number; the charts need detail. Both are written in one transaction, so they agree. |
| 302 redirect, not 301 | Browsers cache a 301, so repeat clicks would never reach the server. |
| Expiry calculated from `expires_at` | A second stored flag could disagree with the date. |
| Case-sensitive collation for codes | MySQL ignores case by default, which would make `abC` and `ABc` the same code. |
| User id as the JWT subject | An email can change; an id cannot. |
| Unique constraints behind the "is it taken?" check | Two requests can pass the check together. The database stops the second, and the API returns 409. |
| Only host, device and browser stored per click | Enough for the charts without keeping IP addresses. |

### API

| Method | Path | Purpose |
|---|---|---|
| POST | `/auth/register`, `/auth/login` | Get a token |
| GET, PUT | `/users/profile` | Read or change the profile |
| POST, GET | `/urls` | Create; list with `page`, `size`, `sortBy`, `sortDirection`, `search` |
| GET, PUT, DELETE | `/urls/{id}` | One link |
| GET | `/urls/stats` | Totals across all of the user's links |
| GET | `/urls/{id}/analytics?days=14` | Click breakdown, 1 to 90 days |
| GET | `/{code}` | Public redirect: 302, 404 if unknown, 410 if expired or off |

## Deploying

Set `SPRING_PROFILES_ACTIVE=prod`. The app then refuses to start unless these are set: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_SECRET` (`openssl rand -base64 48`), `APP_BASE_URL`, `CORS_ALLOWED_ORIGINS`. Build the frontend with `VITE_API_URL` pointing at the API.

## Known limits

- No rate limiting on sign-in or link creation yet
- Tokens last one day and cannot be revoked early
- Every redirect reads and writes MySQL; heavy traffic would call for a cache and batched click writes
