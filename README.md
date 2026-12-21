# ships-and-ports-api

A Spring Boot REST API that imports ship port calls from CSV into PostgreSQL and answers port questions.
For teams that need a compact, tested example of Spring Data JPA, native PostgreSQL queries and safe file uploads.

```console
$ curl -F file=@ships.csv http://localhost:8090/upload
$ curl "http://localhost:8090/port/2/04.01.2016%2012:00"
[{"id":1,"name":"Alpha","imo":1111111,"length":"120","time_started":"2016-01-04 10:00"}]
```

## Features

- CSV import through an upload page (`/upload`); columns in any order, header row required.
- Which ships were in a port at a given moment: `GET /port/{id}/{time}`.
- Port summary for a time window — distinct ships, average, shortest and longest stay with the IMO numbers:
  `GET /port/{id}/{start}/{end}` (native PostgreSQL query).
- CRUD for ships (`GET/POST /ships`, `GET/PUT/DELETE /ships/{id}`) and the ship table through Spring Data REST
  under `/api`.
- Upload hardening: only plain file names; folders, `..` and absolute paths are rejected with HTTP 400.
- Credentials only from environment variables.

## Stack

Java 21 · Spring Boot 3.5.16 (Spring Framework 6, Hibernate 6, Jakarta EE) · Spring Data JPA / REST · Thymeleaf ·
Jackson CSV · PostgreSQL 17 (H2 for tests and the quick run) · Maven Wrapper 3.9.16 · JUnit 5

## Quick start

Needs a Java 21 **JDK** (`javac` on the path or `JAVA_HOME` set). Maven is downloaded by `./mvnw`.

Without a database server (in-memory H2, data lost on restart):

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

With PostgreSQL in Docker:

```bash
docker compose up -d                 # PostgreSQL 17 on 127.0.0.1:5432
export DB_PASSWORD=docker            # local-dev default from docker-compose.yml
./mvnw spring-boot:run
```

Then upload a CSV at <http://localhost:8090/upload>:

```csv
name,imo,length,port_id,time_started,time_finished
Alpha,1111111,120,2,2016-01-04 10:00,2016-01-05 08:00
```

and query it (dates as `dd.MM.yyyy HH:mm`, `dd/MM/yyyy HH:mm` or `yyyy-MM-dd HH:mm`):

```bash
curl "http://localhost:8090/ships"
curl "http://localhost:8090/port/2/04.01.2016%2012:00"
curl "http://localhost:8090/port/2/01.01.2016%2012:00/04.01.2017%2020:55"   # PostgreSQL only
```

## Configuration

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/postgres` |
| `DB_USERNAME` | `postgres` |
| `DB_PASSWORD` | none, must be set |

The app listens on port 8090. Uploads go to `upload-dir/` (`storage.location`), emptied on every start. The
password `docker` in `docker-compose.yml` is a local-development default only.

## Tests

```bash
./mvnw verify
```

33 JUnit 5 tests, all passing, on in-memory H2 (no Docker needed): storage service including path-traversal
attempts, upload and download controller, ship REST API, date and CSV helpers, the ships-in-port query.
The PostgreSQL-only summary query is not covered by the H2 tests.

## Project structure

```text
src/main/java/dev/shipsandports/
├── Application.java       entry point
├── controller/            upload page, ship and port endpoints
├── api/                   ship REST resource
├── entity/                ShipEntity, ShipInPort query result
├── repository/            Spring Data repository with the native queries
├── service/               CSV and date helpers
└── storage/               file storage with path checks
src/main/resources/        application.properties, H2 profile, upload template
src/test/                  JUnit 5 tests
docker-compose.yml         local PostgreSQL 17
```

## Next steps

- Testcontainers run of the summary query against real PostgreSQL in CI.
- Spring Boot 4 / Spring Framework 7.
- `java.time` instead of `SimpleDateFormat` / `Timestamp` in the CSV and date helpers.

## License

MIT — see [LICENSE](LICENSE).
