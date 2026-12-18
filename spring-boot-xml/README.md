# Spring Boot XML

A Spring Boot REST API that serves XML (`application/xml`) responses:
`GET /api/user`, `GET /api/users`, and `GET /api/people` from
`UserController`, backed by the `User`/`UserList`/`People` entity
classes.

The application itself lives in [`naive-spring-boot/`](naive-spring-boot/),
which has its own README (run instructions, endpoints, and the expected
XML for each route) — start there:

```bash
git clone https://github.com/keploy/samples-java.git && cd samples-java/spring-boot-xml/naive-spring-boot
mvn clean install
mvn spring-boot:run         # http://localhost:8080
curl -H "Accept: application/xml" http://localhost:8080/api/user
```

## Record and replay with Keploy

```bash
sudo keploy record -c "mvn spring-boot:run"
# drive the XML endpoints while recording:
curl -H "Accept: application/xml" http://localhost:8080/api/users

sudo keploy test -c "mvn spring-boot:run" --delay 10
```

There are no external dependencies to mock; this sample exists to
exercise XML body recording, matching, and diffing end to end.
