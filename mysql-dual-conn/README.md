# MySQL Dual Connection

Spring Boot + JDBC sample that queries **two** MySQL datasources (`oms` and
`camunda`, each with its own HikariCP pool) from one application. It exists
to reproduce the multi-handshake scenario during Keploy replay: with the
databases unreachable, the app opens connections from both pools, so
replay must answer two distinct `HandshakeResponse41` packets (different
username/database/capability flags) from the recording.

## Endpoints

| Endpoint | What it does |
|---|---|
| `GET /api/query-both` | Queries both datasources (forces a connection from each pool) |
| `GET /api/oms` | Queries only the `oms` datasource |
| `GET /api/camunda` | Queries only the `camunda` datasource |
| `GET /api/oms/numerics` | Numeric reads on `oms` |
| `GET /api/oms/float-param/{v}` | Float parameter binding on `oms` |
| `GET /api/oms/stmt-reset/{n}` | Statement reset behaviour on `oms` |

See `QueryController` for the full list.

## Run the sample

```bash
git clone https://github.com/keploy/samples-java.git && cd samples-java/mysql-dual-conn
docker compose up -d        # one MySQL 8.0 instance on :3306; both datasources connect to it with different schemas/users (seeded from init.sql)
mvn spring-boot:run         # app on http://localhost:8080
```

Point the two datasources in `src/main/resources/application.properties`
at your MySQL instances if you are not using the compose services.

## Record and replay with Keploy

```bash
# Stop the standalone app from the Run step first (same port 8080), then:
# Terminal 1: record (MySQL must be up)
sudo keploy record -c "mvn spring-boot:run"

# Terminal 2: drive both pools while recording
curl http://localhost:8080/api/query-both
curl http://localhost:8080/api/oms
curl http://localhost:8080/api/camunda

# Ctrl+C in the recording terminal to stop recording. Stop the
# databases, then replay offline:
sudo keploy test -c "mvn spring-boot:run" --delay 10
```

Replay must serve both handshakes (and the queries behind them) from the
recording with MySQL down — that dual-handshake pairing is the behaviour
under test.
