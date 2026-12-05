# ExamEase

ExamEase is a small exam hall seating and invigilation portal built with Java 17, Spring Boot, plain HTML/CSS/JavaScript, and CSV-backed storage.

## Requirements

- Java 17 or newer
- No system Maven installation is needed; use the included Maven Wrapper
- Docker is optional

## Run locally

From the project directory:

```bash
export ADMIN_PASSWORD='replace-with-a-local-password'
./mvnw spring-boot:run
```

Open [http://localhost:8080](http://localhost:8080). Sign in through **Admin login** before uploading data or using admin pages. If `ADMIN_PASSWORD` is not set, admin login remains disabled.

Uploaded data is stored in `./data` by default. Change the directory with `DATA_DIR`. Every upload replaces the uploaded data type; replacing students, halls, or exams clears seat and duty assignments. Replacing invigilators clears duties.

After a successful upload, the browser keeps a copy of that CSV in the current tab's `sessionStorage` until the tab closes. Each new admin sign-in clears the server's previous dataset; if the same tab is still open, its CSV backups are restored after sign-in. Closing the tab discards those backups, so the next sign-in starts fresh. This is a convenience for demos, not durable storage; it is tab-specific and should not be used on shared devices with real student data.

## Sample data

The made-up dataset in [`sample-data/`](./sample-data/) contains 60 students across three branches, four halls with 96 total seats, seven invigilators, and three exams scheduled for `2026-12-10` in the Morning session. The remaining three halls can still hold the sample class if one hall is marked unavailable.

1. Sign in, then upload `students.csv`, `halls.csv`, `invigilators.csv`, and `exams.csv` from `sample-data/`.
2. Allocate seats for `2026-12-10`, session `Morning`.
3. Assign invigilators and open Reports to view or download the charts.
4. Use **Find my seat** with a USN such as `USN001`.

The [`sample-data/overflow/`](./sample-data/overflow/) files are a separate two-student example. Both students are from the same branch and only one bench is available, so allocation must return a capacity/spacing error. Upload those files separately when trying the overflow case.

CSV headers must match the sample formats shown on the Upload page. Dates use `YYYY-MM-DD`; subject-code lists use semicolons inside the CSV field.

## Tests and build

```bash
./mvnw test
./mvnw package
```

The tests cover CSV validation and persistence, branch and consecutive-USN spacing, the 60-student sample allocation, overflow, invigilator eligibility/workload, and admin session protection.

## API

Admin routes require the session cookie created by `POST /api/auth/login`.

| Method | Path | Purpose |
|---|---|---|
| `GET` | `/api/public/dashboard` | Counts for students, halls, invigilators, and exams |
| `GET` | `/api/public/students/{usn}/seat` | Public student seat lookup |
| `POST` | `/api/auth/login` | Sign in with `{"password":"..."}` |
| `GET` | `/api/auth/status` | Check whether the session is signed in |
| `POST` | `/api/auth/logout` | End the admin session |
| `POST` | `/api/admin/upload/{students\|halls\|invigilators\|exams}` | Upload a multipart CSV field named `file` |
| `GET` | `/api/admin/halls` | List halls and availability |
| `GET` | `/api/admin/allocations?date=YYYY-MM-DD&session=Morning` | Read saved seat assignments |
| `POST` | `/api/admin/allocations?date=YYYY-MM-DD&session=Morning` | Create or replace a seating allocation |
| `PUT` | `/api/admin/halls/{hallId}/availability?available=false&date=YYYY-MM-DD&session=Morning` | Change availability and reallocate |
| `POST` | `/api/admin/invigilation/assign?date=YYYY-MM-DD&session=Morning` | Assign eligible invigilators |
| `GET` | `/api/admin/invigilation?date=YYYY-MM-DD&session=Morning` | List duties and total workload counts |
| `GET` | `/api/admin/reports/seating?date=YYYY-MM-DD&session=Morning` | Get a printable seating chart |
| `GET` | `/api/admin/reports/attendance?date=YYYY-MM-DD&session=Morning&hallId=HALL-A` | Get an attendance sheet |
| `GET` | `/api/admin/reports/seating.csv?date=YYYY-MM-DD&session=Morning` | Download the seating CSV |
| `GET` | `/api/admin/reports/attendance.csv?date=YYYY-MM-DD&session=Morning` | Download the attendance CSV |

Errors use a consistent JSON shape:

```json
{
  "timestamp": "2026-12-05T05:30:00Z",
  "status": 422,
  "error": "Unprocessable Entity",
  "message": "Could not seat all students under the spacing rules.",
  "path": "/api/admin/allocations"
}
```

## Screenshots

Replace these placeholders with screenshots captured from the running app:

![Dashboard screenshot placeholder](./docs/screenshots/dashboard.png)

![Seat allocation screenshot placeholder](./docs/screenshots/allocation.png)

![Reports screenshot placeholder](./docs/screenshots/reports.png)

## Docker

Build and run locally:

```bash
docker build -t examease .
docker run --rm -p 8080:8080 \
  -e ADMIN_PASSWORD='replace-with-a-local-password' \
  -v examease-data:/app/data \
  examease
```

The container uses Java 17, reads the listening port from `PORT`, and stores CSV files in `DATA_DIR` (default `/app/data` in the image).

## Push to GitHub

This folder is already initialized as a local Git repository on the `main` branch. Create an empty GitHub repository, then run these commands from this project directory. Replace the URL with your own repository URL:

```bash
git add .
git commit -m "Build ExamEase exam allocation portal"
git remote add origin https://github.com/YOUR-USERNAME/ExamEase.git
git push -u origin main
```

Do not add real student data, `.env` files, or passwords to Git. The included `.gitignore` excludes local data and environment files.

## Deploy on Render

1. Push the project to GitHub and connect that repository in the Render dashboard.
2. Create a **Web Service**, select **Docker**, and use the repository root `Dockerfile`.
3. Add `ADMIN_PASSWORD` as a secret environment variable in Render. Set `DATA_DIR` to `/app/data`.
4. Deploy, open the service URL, sign in, and upload the sample CSV files. The app binds to Render's `PORT` environment variable.
5. To retain CSV uploads across restarts, attach a persistent disk mounted at `/app/data` and keep `DATA_DIR=/app/data` (persistent disks require an eligible paid service).

Render's [current free-instance documentation](https://render.com/docs/free) says free web services spin down after 15 minutes without inbound traffic and take about a minute to start again. Free instances receive 750 instance hours per workspace each calendar month; the documented free compute size is 0.1 CPU and 512 MB RAM. Free web services do not support persistent disks. Their local filesystem is ephemeral, so uploaded CSV files can be lost when the service restarts, redeploys, or spins down. Render also applies monthly outbound-bandwidth and build-pipeline limits. See the [persistent disk documentation](https://render.com/docs/disks) and [Docker deployment documentation](https://render.com/docs/docker) before deploying; free plans are intended for testing and hobby projects, not production.

## Data safety note

Only fictional sample records are included. Keep real student records private and use persistent storage with appropriate access controls before using the system for actual exams.
