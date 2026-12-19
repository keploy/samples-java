# TiDB Statement Cache

Spring Boot + JDBC sample that drives prepared-statement traffic against
TiDB (MySQL wire protocol, port 4000) to exercise Keploy's handling of
**orphan EXECUTE** mocks — `COM_STMT_EXECUTE` commands whose matching
`COM_STMT_PREPARE` is not visible to the replay matcher (see
`QueryController`'s javadoc for the full sequence). Connector/J's
prepared-statement cache is **per physical connection**: a cache hit
reuses the statement on that same connection and emits only EXECUTE,
while a rotated connection is a cache miss and re-prepares.

The scenario, per endpoint call:

1. The first call on a connection prepares a statement
   (`cachePrepStmts` + `useServerPrepStmts` on) — recorder captures
   PREPARE and EXECUTE under the same connection/stmt pair.
2. A later call landing on the same connection (HikariCP LIFO) hits
   the per-connection cache and emits only EXECUTE with the cached
   stmtID — an EXECUTE-only mock.
3. At replay, if that EXECUTE's PREPARE is not visible to the
   matcher's recorded-prepare index for the stmtID, the EXECUTE must
   still pair on its parameters instead of failing the connection
   with "no matching mock" — that pairing is the behaviour under
   test (see the javadoc's conditional).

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
# Stop the standalone app from the Run step first (same port 8080), then:
# Terminal 1: record (TiDB up)
sudo keploy record -c "mvn spring-boot:run"

# Terminal 2: hit the kv endpoints repeatedly (the {v} parameters are
# ints — the controller binds them as int, so non-numeric values 400
# before any JDBC runs)
curl http://localhost:8080/api/kv/42
curl http://localhost:8080/api/kv/42
curl http://localhost:8080/api/kv/insert-select/42

# Ctrl+C in the recording terminal to stop recording. Stop TiDB,
# then replay offline:
sudo keploy test -c "mvn spring-boot:run" --delay 10
```

Replay succeeding on the repeated calls — with TiDB down — is the
behaviour under test.
