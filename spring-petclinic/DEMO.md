# Spring PetClinic — Live Demo Walkthrough (macOS & Linux)

This guide walks through recording real user journeys in Spring PetClinic with `@keploy/capture-sdk` and replaying them deterministically with `keploy ui run` — with no backend needed during replay.

Total setup time: ~4–5 minutes (cached) / ~6–8 minutes (first build).
Live demo presentation time: ~5 minutes.

---

## Prerequisites

Verify these tools before starting:

| Tool | Recommended Version | Check Command |
| --- | --- | --- |
| Node.js | 20.19+ or 22.12+ (LTS) | `node -v` |
| npm | 10+ | `npm -v` |
| OpenJDK | 17 (required for local HSQLDB quick start) | `java -version` |
| Maven | 3.8+ (only if not using Docker) | `mvn -v` |
| Docker | Docker Desktop 4.25+ or Docker Engine (optional, for Postgres) | `docker --version` |
| Google Chrome / Chromium | Recent stable (disable Do Not Track / Global Privacy Control for recording) | — |
| Playwright Chromium | Installed once via `npx playwright install chromium` (macOS) or `npx playwright install --with-deps chromium` (Linux) after `npm install` (`@playwright/test` is included in `devDependencies`) | `npx --no-install playwright --version` |

> **macOS note:** Install JDK 17, Maven, and Node 20 with Homebrew if needed (Homebrew's `openjdk@17` is keg-only, so add it to `PATH`; macOS commands below follow BSD syntax and were verified on Linux):
> ```bash
> brew install openjdk@17 maven node@20
> export PATH="$(brew --prefix openjdk@17)/bin:$PATH"
> ```
> **Linux (Debian/Ubuntu) note:**
> ```bash
> sudo apt-get update && sudo apt-get install -y openjdk-17-jdk maven curl
> ```

---

## Step 1 — Install Keploy CLI (`v3.13.1+`) (~20s)

Run on macOS or Linux (append `-s -- -noRoot` if you prefer a user-local install without `sudo`):

```bash
curl -sSL https://keploy.io/install.sh | bash
```

Verify the version:

```bash
keploy --version
```

Expected output (`Keploy 3.13.1` or later):

```text
Keploy 3.13.1
```

Sign in to Keploy Console (opens browser authentication or sets up your token):

```bash
keploy login
```

---

## Step 2 — Clone the Repository (~10s)

```bash
git clone https://github.com/keploy/samples-java.git
cd samples-java/spring-petclinic
```

---

## Step 3 — Start the Backend (~30–60s first build, ~5s startup)

Choose **Option A (Zero-DB HSQLDB, fastest)** or **Option B (Docker Compose + PostgreSQL)**.

### Option A: Zero-DB Quick Start with HSQLDB (Recommended for Live Demo)

```bash
cd spring-petclinic-rest
mvn clean package -Dmaven.test.skip=true
java -jar target/spring-petclinic-rest-3.0.2.jar --spring.profiles.active=hsqldb,spring-data-jpa
```

### Option B: Docker Compose + PostgreSQL

```bash
cd spring-petclinic-rest
docker compose up --build
```

Expected log line once ready (~5s):

```text
Started PetClinicApplication in ... seconds
```

Verify the seeded dataset (10 owners, 6 veterinarians, 6 pet types) in a new terminal:

```bash
curl -s http://localhost:9966/petclinic/api/owners | grep -o '"firstName"' | wc -l
# Expected: 10
curl -s http://localhost:9966/petclinic/api/vets | grep -o '"firstName"' | wc -l
# Expected: 6
curl -s http://localhost:9966/petclinic/api/pettypes | grep -o '"name"' | wc -l
# Expected: 6
```

---

## Step 4 — Create an Ingest Key in Keploy Console (~30s)

1. Open [Keploy Console](https://app.keploy.io) and sign in.
2. Select or create an app (for example, `spring-petclinic`) and note its **App ID** (`<app-id>`).
3. Go to **UI Testing → UI Flows** and click **Create ingest key**.
4. Copy the generated ingest key (`kep_...`) and ingest endpoint (`https://api.keploy.io/ui/v1/ingest` on Keploy Cloud).

---

## Step 5 — Configure and Start the Angular Frontend (~45s first install, ~10s startup)

Open a new terminal:

```bash
cd samples-java/spring-petclinic/spring-petclinic-angular
npm install
```

Install Playwright's Chromium browser once if you have not run Playwright on this machine before:

```bash
# Linux (installs system browser dependencies too)
npx playwright install --with-deps chromium

# macOS
npx playwright install chromium
```

Paste your ingest key into `src/environments/environment.ts` (one-line edit; leave `KEPLOY_INGEST_ENDPOINT` as-is on Keploy Cloud):

```ts
export const environment = {
  production: false,
  REST_API_URL: 'http://localhost:9966/petclinic/api/',
  KEPLOY_INGEST_ENDPOINT: 'https://api.keploy.io/ui/v1/ingest',
  KEPLOY_INGEST_KEY: 'kep_YOUR_INGEST_KEY'
};
```

Start the Angular dev server:

```bash
npm run start
```

Expected output (~10s):

```text
✔ Compiled successfully.
** Angular Live Development Server is listening on localhost:4200, open your browser on http://localhost:4200/ **
```

> **Notes:**
> - `src/tsconfig.app.json` temporarily sets `"skipLibCheck": true` while `@keploy/capture-sdk@3.5.0` ships a `.d.ts` fix in `3.5.1`.
> - `src/keploy.ts` temporarily skips capture when `navigator.webdriver` is `true` until the fix ships so `keploy ui run` does not reject the SDK's own `POST /ui/v1/ingest` calls during replay; for automated/CI capture-health checks, set `window.__KEPLOY_ALLOW_WEBDRIVER__ = true` before boot (remove the guard once `keploy ui run` passes with it deleted).
> - In Chrome DevTools you may see one non-fatal `KUI_E_BODY_WORKER_UNAVAILABLE` warning in Angular 16 — capture safely falls back to main-thread redaction for payloads up to 64 KiB.

---

## Step 6 — Record Real User Journeys in Chrome (~2 min)

1. Open `http://localhost:4200` in Chrome (standard window with Do Not Track / Global Privacy Control off).
2. Open DevTools → **Console** and confirm capture started, and note each `<session-id>`:
   ```text
   [petclinic] Keploy UI capture is recording session <session-id>
   ```
3. Record 3 clean journeys (open a fresh tab or hard-reload between journeys so each gets its own `<session-id>`):
   - **Journey 1 — Browse Owners & Inspect Owner Detail:** Click **Owners → Search** → click **Find Owner** (leave Last name blank) → click **George Franklin** to open his detail page and view his pet Leo.
   - **Journey 2 — Add a New Owner:** Click **Owners → Add New** → enter First Name (`Jane`), Last Name (`Doe`), Address (`123 Oak St`), City (`Madison`), Telephone (`6085551234`) → click **Add Owner**.
   - **Journey 3 — Browse Veterinarians, Pet Types & Specialties:** Click **Veterinarians → All** → click **Pet Types** → click **Specialties**.
   *(Other verified deterministic journeys: **Edit Owner** and **Add Pet** on George Franklin with the Angular Material datepicker and pet-type dropdown.)*
   > **Current caveat on `@keploy/capture-sdk@3.5.0`:** Leave the **Last name** search box blank on the Owners search page during this demo (masked search query-parameter linking in Angular 16 is being fixed in the next SDK release).
4. Wait ~5 seconds for the final `POST /ui/v1/ingest` (`200`) batch to flush, then **complete each session immediately** so flow extraction runs right away (instead of waiting for the 30-minute idle timeout):
   ```bash
   curl -sS -X POST "https://api.keploy.io/ui/v1/sessions/<session-id>/complete" \
     -H "X-API-Key: kep_YOUR_INGEST_KEY"
   ```
5. Check extraction and journey plan readiness from your terminal (or refresh Keploy Console → **UI Testing → UI Flows**):
   ```bash
   keploy ui status --app <app-id>
   ```
   Wait until `keploy ui status` reports `FLOWS_READY` with runnable journeys (~10–15 seconds).
   > **Current plan note:** On the current journey planner (until the planner selection update ships), recording these 3 sessions selects 2 runnable journeys (**Add Owner** and **Vets / Pet Types / Specialties**) in `keploy ui run`.

---

## Step 7 — Replay Journeys with `keploy ui run` (No Backend Needed!) (~15–30s)

You can now **stop the Spring Boot backend** (`Ctrl+C` in the backend terminal) to prove that UI replay serves every API call from the recorded session mocks.

Keep `npm run start` (`http://localhost:4200`) running, and in `spring-petclinic-angular` run:

```bash
keploy ui run \
  --app <app-id> \
  --base-url http://localhost:4200 \
  --screenshots
```

Expected output (~6–12 seconds):

- Each selected journey replays in headless Chromium against `http://localhost:4200` with zero calls reaching the stopped Java backend.
- All journeys report **PASSED** with `exit 0`.
- Keploy prints a JSON summary naming `.keploy-ui-results/verdict-document.json` and a status line `keploy ui run: run <run-id>: passed; ... (exit 0)` (open `https://app.keploy.io/ui-testing/runs/<run-id>` in Keploy Console to inspect the run in the dashboard), and writes local artifacts to `.keploy-ui-results/`:
  - `.keploy-ui-results/verdict-document.json` — full verdict, mock ledger, and timing per journey
  - `.keploy-ui-results/playwright-report.json` — raw Playwright execution report
  - `.keploy-ui-results/screenshots/*.png` — end-state viewport screenshot per journey (pass `--step-screenshots` for per-step screenshots)

Inspect the local verdict and screenshots:

```bash
cat .keploy-ui-results/verdict-document.json
ls -la .keploy-ui-results/screenshots/
```

> **Console tip:** After `keploy ui run` finishes, refresh the Console page (`Cmd+R` / `Ctrl+R`) to view the completed test run and step verdicts.

---

## Step 8 — Introduce a 1-Line Regression and Watch Keploy Catch It (~30s)

Rename the submit button text in `src/app/owners/owner-add/owner-add.component.html` from `Add Owner` to `Create Owner Account`:

```bash
# macOS (BSD sed)
sed -i '' 's/>Add Owner</>Create Owner Account</' src/app/owners/owner-add/owner-add.component.html

# Linux (GNU sed)
sed -i 's/>Add Owner</>Create Owner Account</' src/app/owners/owner-add/owner-add.component.html
```

Angular dev server recompiles automatically (~2s). Re-run:

```bash
keploy ui run \
  --app <app-id> \
  --base-url http://localhost:4200 \
  --screenshots
```

Expected output:

- `keploy ui run` exits with non-zero status (`1`).
- The **Add Owner** journey **FAILS** at the exact submit-button step (`STEP_FAILED`), while other selected journeys remain **PASSED**.
- Inspect the machine-readable diagnosis and failing screenshot:

```bash
keploy ui explain --app <app-id>
ls -la .keploy-ui-results/screenshots/
```

---

## Step 9 — Reset Cleanly and Confirm Back to Green (~15s)

Revert the 1-line regression:

```bash
git checkout -- src/app/owners/owner-add/owner-add.component.html
```

Re-run `keploy ui run --app <app-id> --base-url http://localhost:4200` to confirm all journeys return to **PASSED** (`exit 0`).

When you are finished with the demo, remove the local ingest key edit and generated artifacts:

```bash
git checkout -- src/environments/environment.ts
rm -rf .keploy-ui-tests .keploy-ui-results
```

If you used Docker Compose for the backend:

```bash
cd ../spring-petclinic-rest
docker compose down -v
```

---

## What to Show (5-Minute Talk Track)

1. **Zero-friction setup (30s):** Show `src/keploy.ts` — a single `KeployCapture.init()` call with `privacyMode: 'balanced'` and zero manually authored test scripts.
2. **Real traffic capture (60s):** Click through PetClinic in Chrome with DevTools open showing `[petclinic] Keploy UI capture is recording session ...` and `POST /ui/v1/ingest` returning `200`, then complete the sessions via `POST /ui/v1/sessions/<id>/complete`.
3. **Auto-discovered journeys (60s):** Open Keploy Console (`UI Testing → Journeys`) and show the recorded sessions grouped into ranked user journeys by session share.
4. **Backend-free deterministic replay (60s):** Stop the Java backend completely, run `keploy ui run --app <app-id> --base-url http://localhost:4200 --screenshots`, and show all journeys passing in ~10s with API calls served from recorded mocks (and show `.keploy-ui-results/screenshots/`).
5. **Instant regression detection (60s):** Apply the 1-line button rename in `owner-add.component.html`, re-run `keploy ui run`, show the exact failing step via `keploy ui explain` and Keploy Console, then `git checkout` back to green.
