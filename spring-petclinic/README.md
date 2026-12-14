# Spring PetClinic (Angular + Spring Boot REST)

This sample application pairs an Angular 16 frontend (`spring-petclinic-angular`) with a Spring Boot 3 REST backend (`spring-petclinic-rest`). You can use it with Keploy for both **UI Capture & Replay** ([Keploy UI Capture docs](https://keploy.io/docs/ui-capture/)) and **API record & replay** testing.

For a complete, copy-paste live walkthrough (macOS and Linux), see [DEMO.md](./DEMO.md).

## Install Keploy

Install the Keploy CLI (supports both API and UI testing):

```bash
curl -sSL https://keploy.io/install.sh | bash
```

Verify the installation:

```bash
keploy --version
```

---

## Setup the Frontend (`spring-petclinic-angular`)

Prerequisites:
- Node.js 20.19+ or 22.12+ (LTS) and npm

```bash
git clone https://github.com/keploy/samples-java.git
cd samples-java/spring-petclinic/spring-petclinic-angular
npm install
```

### Enable Keploy UI Capture (optional)

`@keploy/capture-sdk` is already wired in [`src/keploy.ts`](./spring-petclinic-angular/src/keploy.ts) and loaded before Angular bootstraps in [`src/main.ts`](./spring-petclinic-angular/src/main.ts). By default `KEPLOY_INGEST_KEY` is empty so the app runs normally without sending recordings.

To record real user sessions into Keploy:

1. Create an ingest key in the Keploy Console under **UI Testing → UI Flows → Create ingest key** (see [Install the Keploy capture SDK](https://keploy.io/docs/ui-capture/install-sdk/)).
2. Set `KEPLOY_INGEST_KEY` (and `KEPLOY_INGEST_ENDPOINT` if self-hosted) in `src/environments/environment.ts`:

```ts
export const environment = {
  production: false,
  REST_API_URL: 'http://localhost:9966/petclinic/api/',
  KEPLOY_INGEST_ENDPOINT: 'https://api.keploy.io/ui/v1/ingest',
  KEPLOY_INGEST_KEY: 'kep_YOUR_INGEST_KEY'
};
```

### Start or Build the Frontend

Start the dev server on `http://localhost:4200`:

```bash
npm run start
```

Or run a production build:

```bash
npx ng build --configuration production
```

### Replay Recorded UI Journeys with Keploy

Install Playwright's Chromium browser once (`npx playwright install --with-deps chromium` on Linux, or `npx playwright install chromium` on macOS). Once you have recorded sessions and generated a journey plan in the Keploy Console, replay those journeys against your local Angular server with no backend required:

```bash
keploy ui run --app <app-id> --base-url http://localhost:4200
```

---

## Setup the Backend (`spring-petclinic-rest`)

Move to the backend directory:

```bash
cd ../spring-petclinic-rest
```

You can start the backend in three ways:
1. [Zero-DB Quick Start (HSQLDB, auto-seeded)](#zero-db-quick-start-hsqldb) — fastest way to run locally (no Docker or Postgres required)
2. [Binary + PostgreSQL](#binary-guide) — run the JAR locally against a PostgreSQL container
3. [Docker Compose](#docker-guide) — build and start both backend and PostgreSQL in one command

---

## Zero-DB Quick Start (HSQLDB) <a name="zero-db-quick-start-hsqldb"></a>

Prerequisites:
- OpenJDK 17
- Maven 3.8+ (or the included `./mvnw` wrapper)

Build the JAR once:

```bash
mvn clean package -Dmaven.test.skip=true
```

Start with the in-memory `hsqldb` profile (automatically seeded with 10 owners, 6 veterinarians, and 6 pet types):

```bash
java -jar target/spring-petclinic-rest-3.0.2.jar --spring.profiles.active=hsqldb,spring-data-jpa
```

Verify the API is seeded:

```bash
curl -s http://localhost:9966/petclinic/api/owners | head -c 200
```

---

## Instructions for Starting Using Binary + PostgreSQL <a name="binary-guide"></a>

Prerequisites:
1. Node.js 20.19+ or 22.12+ (LTS)
2. OpenJDK 17
3. Maven 3.8+
4. Docker (for PostgreSQL)

### 1. Build the JAR

```bash
mvn clean package -Dmaven.test.skip=true
```

### 2. Spin up PostgreSQL

```bash
docker run -d \
  -e POSTGRES_USER=petclinic \
  -e POSTGRES_PASSWORD=petclinic \
  -e POSTGRES_DB=petclinic \
  -p 5432:5432 \
  --name mypostgres \
  postgres:15.2
```

### 3. Start the Backend (seeded)

Pass `SPRING_DATASOURCE_URL` for localhost and activate the `seed` profile to initialize the schema and load the 10 owners, 6 veterinarians, and 6 pet types automatically:

```bash
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/petclinic \
java -jar target/spring-petclinic-rest-3.0.2.jar \
  --spring.profiles.active=postgresql,spring-data-jpa,seed
```

### 4. Record and Replay API Test Cases with Keploy

Record traffic while interacting with the UI:

```bash
keploy record -c "java -jar target/spring-petclinic-rest-3.0.2.jar --spring.profiles.active=postgresql,spring-data-jpa,seed --spring.datasource.url=jdbc:postgresql://localhost:5432/petclinic"
```

Keploy saves recorded test cases and database mocks under `./keploy/`.

Replay recorded test cases (PostgreSQL can even be stopped):

```bash
keploy test -c "java -jar target/spring-petclinic-rest-3.0.2.jar --spring.profiles.active=postgresql,spring-data-jpa,seed --spring.datasource.url=jdbc:postgresql://localhost:5432/petclinic" --delay 20
```

---

## Instructions for Starting Using Docker Compose <a name="docker-guide"></a>

Prerequisites:
- Docker Desktop (or Docker Engine with the Compose plugin)

`docker-compose.yaml` defines its own `keploy-network` bridge network, waits for PostgreSQL health, and activates the `seed` profile automatically — no manual `docker network create` or SQL import is required.

Start both the backend (`http://localhost:9966/petclinic`) and PostgreSQL:

```bash
docker compose up --build
```

To record and replay with Keploy using Docker Compose:

```bash
keploy record -c "docker compose up" --containerName javaApp --buildDelay 100
```

```bash
keploy test -c "docker compose up" --containerName javaApp --buildDelay 50 --delay 20
```

- `--delay` is how long Keploy waits for the application to accept requests before running tests.
- `--buildDelay` is how long Keploy waits for the container image build to complete.

Stop and clean up containers:

```bash
docker compose down -v
```

---

Need help? Check the [Keploy UI Capture documentation](https://keploy.io/docs/ui-capture/) or reach out on [Slack](https://keploy.io/slack).
