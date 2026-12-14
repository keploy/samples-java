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
| Playwright | Installed once via `npx` or project devDependency | `npx playwright --version` |

> **macOS note:** Install JDK 17 and Node 20 with Homebrew if needed:
> ```bash
> brew install openjdk@17 maven node@20
> ```
> **Linux (Debian/Ubuntu) note:**
> ```bash
> sudo apt-get update && sudo apt-get install -y openjdk-17-jdk maven curl
> ```

---

## Step 1 — Install Keploy CLI (`v3.13.1+`) (~20s)

Run on macOS or Linux:

```bash
curl -sSL https://keploy.io/install.sh | bash
```

Verify the version:

```bash
keploy version
```

Expected output:

```text
Keploy 3.13.1 ...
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

---

## Step 6 — Record Real User Journeys in Chrome (~2 min)

1. Open `http://localhost:4200` in Chrome (standard window with Do Not Track / Global Privacy Control off).
2. Open DevTools → **Console** and confirm capture started:
   ```text
   [petclinic] Keploy UI capture is recording session <session-id>
   ```
3. Perform 2–3 core clinic journeys (open a fresh tab or reload between distinct journeys so each produces a clean session):
   - **Browse & Inspect Owners:** Click **Owners → Search** → click **George Franklin** to open owner details and view his pets.
   - **Browse Veterinarians & Pet Types:** Click **Veterinarians → All** → click **Pet Types** → click **Specialties**.
   - **Add a New Owner:** Click **Owners → Add New** → enter First Name (`Jane`), Last Name (`Doe`), Address (`123 Oak St`), City (`Madison`), Telephone (`6085551234`) → click **Add Owner**.
4. Wait ~5–10 seconds for the final SDK batch (`POST /ui/v1/ingest` → `200`) to flush.
5. In Keploy Console under **UI Testing → UI Flows**, confirm your sessions arrived and click **Generate Journey Plan** (or wait for the plan to build).

---

## Step 7 — Replay Journeys with `keploy ui run` (No Backend Needed!) (~30–60s)

You can now **stop the Spring Boot backend** (`Ctrl+C` in the backend terminal) to demonstrate that UI replay answers every API call from the recorded session mocks.

Keep `npm run start` (`http://localhost:4200`) running, and in `spring-petclinic-angular` run:

```bash
keploy ui run \
  --app <app-id> \
  --base-url http://localhost:4200 \
  --screenshots
```

Expected output:

- Each journey in the plan replays in headless Chromium against `http://localhost:4200`.
- All recorded journeys report **PASS** with `exit 0`.
- Verdict JSON and Playwright HTML report are written to `.keploy-ui-results/`.

Open the HTML report:

```bash
# macOS
open .keploy-ui-results/playwright-report/index.html

# Linux
xdg-open .keploy-ui-results/playwright-report/index.html
```

---

## Step 8 — Introduce a 1-Line Regression and Watch Keploy Catch It (~30s)

Break the **Owners** table in `src/app/owners/owner-list/owner-list.component.html` (line 44) by changing `*ngIf="owners"` to `*ngIf="false"` (or disable **Add Owner** in `src/app/owners/owner-add/owner-add.component.html` line 77 by changing `[disabled]="!ownerForm.valid"` to `[disabled]="true"`):

```bash
# macOS (BSD sed)
sed -i '' 's/\*ngIf="owners"/*ngIf="false"/' src/app/owners/owner-list/owner-list.component.html

# Linux (GNU sed)
sed -i 's/\*ngIf="owners"/*ngIf="false"/' src/app/owners/owner-list/owner-list.component.html
```

Angular dev server recompiles automatically (~2s). Re-run:

```bash
keploy ui run \
  --app <app-id> \
  --base-url http://localhost:4200 \
  --screenshots
```

Expected output:

- Affected owner journeys **FAIL** (non-zero exit code) with the exact failing step and screenshot captured in `.keploy-ui-results/`.
- Unaffected journeys (such as Veterinarians / Pet Types) continue to **PASS**, pinpointing the exact regression.

---

## Step 9 — Reset Cleanly (~5s)

Revert the regression and any local ingest key edit:

```bash
git checkout -- src/app/owners/owner-list/owner-list.component.html src/environments/environment.ts
rm -rf .keploy-ui-tests .keploy-ui-results
```

If you used Docker Compose for the backend:

```bash
cd ../spring-petclinic-rest
docker compose down -v
```

---

## What to Show (5-Minute Talk Track)

1. **Zero-friction setup (30s):** Show `src/keploy.ts` — a single `KeployCapture.init()` call with `privacyMode: 'balanced'` and no manual test scripts written.
2. **Real traffic capture (60s):** Click through PetClinic in Chrome with DevTools open showing `[petclinic] Keploy UI capture is recording session ...` and `POST /ui/v1/ingest` returning `200`.
3. **Auto-discovered journeys (60s):** Switch to Keploy Console and show the recorded sessions grouped into ranked user journeys by real session share.
4. **Backend-free deterministic replay (60s):** Stop the Java backend completely, run `keploy ui run --app <app-id> --base-url http://localhost:4200`, and show all journeys passing with API calls served from recorded mocks.
5. **Instant regression detection (60s):** Apply the 1-line template bug, re-run `keploy ui run`, open the HTML report + screenshot showing the exact broken step, then `git checkout` back to green.
