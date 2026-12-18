# TiDB Statement Cache

Spring Boot + JDBC sample that drives prepared-statement traffic against
TiDB (MySQL wire protocol, port 4000) to exercise Keploy's handling of
**orphan EXECUTE** mocks — the case where Connector/J's client-side
prepared-statement cache makes the app emit `COM_STMT_EXECUTE` on a
connection whose `COM_STMT_PREPARE` was recorded on a different
(HikariCP-pooled) connection.

The scenario, per endpoint call:

1. The first call on a connection prepares a statement
   (`cachePrepStmts` + `useServerPrepStmts` on) — recorder captures
   PREPARE and EXECUTE under the same connection/stmt pair.
2. Later calls reuse the cached client-side statement and emit only
   EXECUTE with the cached stmtID, possibly on a rotated pool connection.
3. At replay, the matcher must pair that EXECUTE-only traffic correctly
   instead of failing the connection with "no matching mock".

Endpoints (`QueryController`):

| Endpoint | What it does |
|---|---|
| `GET /api/health` | Liveness |
| `GET /api/kv/{v}` | `SELECT ? AS v` through a cached prepared statement |
| `GET /api/kv/insert-select/{v}` | Insert-select variant (different SQL shape) |
| `GET /api/cross/{v}` | Cross-connection variant |
| `GET /api/blob/{size}` | Blob-sized value round-trip |

Two SQL shapes are exposed on purpose, so the matcher cannot pass by
memorizing a single stmtID.

## Run the sample

```bash
git clone https://github.com/keploy/samples-java.git && cd samples-java/tidb-stmt-cache
docker compose up -d        # TiDB v8.5.6 on :4000
mvn spring-boot:run         # app on http://localhost:8080
```

## Record and replay with Keploy

```bash
# Terminal 1: record (TiDB up)
sudo keploy record -c "mvn spring-boot:run"

# Terminal 2: hit the kv endpoints repeatedly (same-value calls are
# where the statement cache kicks in)
curl http://localhost:8080/api/kv/hello
curl http://localhost:8080/api/kv/hello
curl http://localhost:8080/api/kv/insert-select/hello

# Stop TiDB, then replay offline:
sudo keploy test -c "mvn spring-boot:run" --delay 10
```

Replay succeeding on the repeated calls — with TiDB down — is the
behaviour under test.
