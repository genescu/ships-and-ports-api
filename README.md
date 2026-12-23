# ships-and-ports-api

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-6DB33F?logo=springboot&logoColor=white)
![Hibernate](https://img.shields.io/badge/Hibernate-6.6-59666C?logo=hibernate&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-3.9.16-C71A36?logo=apachemaven&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)
![License](https://img.shields.io/badge/License-MIT-green)

---

## Overview

A Spring Boot REST API that imports ship port calls from CSV into PostgreSQL and answers port questions.
For teams that need a compact, tested example of Spring Data JPA, native PostgreSQL queries and safe file uploads.

| Entry point | Local URL |
|-------------|-----------|
| CSV upload page | <http://localhost:8090/upload> |
| Ship REST API | <http://localhost:8090/ships> |
| Spring Data REST | <http://localhost:8090/api> |

```console
$ curl -F file=@ships.csv http://localhost:8090/upload
$ curl "http://localhost:8090/port/2/04.01.2016%2012:00"
[{"id":1,"name":"Alpha","imo":1111111,"length":"120","time_started":"2016-01-04 10:00"}]
```

---

## What it does

- **CSV import** — through an upload page (`/upload`); columns in any order, header row required.
- **Ships in port** — which ships were in a port at a given moment, including ships still in port (no end time):
  `GET /port/{id}/{time}`.
- **Port summary** — for a time window: distinct ships, average, shortest and longest stay with the IMO numbers:
  `GET /port/{id}/{start}/{end}` (native PostgreSQL query).
- **Ship CRUD** — `GET/POST /ships`, `GET/PUT/DELETE /ships/{id}`, and the ship table through Spring Data REST under
  `/api`.
- **Upload hardening** — only plain file names; folders, `..` and absolute paths are rejected with HTTP 400.
- **No credentials in the code** — database settings come only from environment variables.

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Language | Java 21 |
| Framework | Spring Boot `3.5.16` (Spring Framework 6.2.19), Spring Web, Spring Data JPA, Spring Data REST 4.5.13 |
| Persistence | Hibernate ORM 6.6.53, PostgreSQL JDBC 42.7.11 |
| Database | PostgreSQL 17 (Docker); H2 2.3.232 for the tests and the quick run |
| Templates | Thymeleaf 3.1.5 (upload page) |
| CSV | Jackson `jackson-dataformat-csv` 2.21.4 |
| Server | Embedded Tomcat 10.1.55, port 8090 |
| Build | Maven Wrapper (Maven 3.9.16) |
| Test tooling | JUnit 5.12 via `spring-boot-starter-test` |

---

## Architecture

```
ships-and-ports-api/
├── .mvn/wrapper/                       # Maven Wrapper settings (Maven 3.9.16)
├── docker-compose.yml                  # Local PostgreSQL 17
├── mvnw, mvnw.cmd                      # Maven Wrapper scripts
├── pom.xml                             # Spring Boot parent 3.5.16, dependencies
├── scripts/test-with-postgres.sh       # Tests against a throwaway local PostgreSQL (no Docker)
└── src/
    ├── main/java/dev/shipsandports/
    │   ├── Application.java            # Entry point
    │   ├── api/                        # Ship REST resource and port queries
    │   ├── controller/                 # Upload page, file download, port query helpers
    │   ├── entity/                     # ShipEntity, ShipInPort query result
    │   ├── exceptions/                 # 404 exception
    │   ├── repository/                 # Spring Data repository with the native queries
    │   ├── service/                    # CSV and date helpers
    │   └── storage/                    # File storage with path checks
    ├── main/resources/
    │   ├── application.properties      # PostgreSQL settings from the environment
    │   ├── application-h2.properties   # In-memory H2 profile
    │   └── templates/                  # Upload page (Thymeleaf)
    └── test/                           # JUnit 5 tests, H2 test profile
```

---

## Requirements

- Java 21 **JDK** (`javac` on the path or `JAVA_HOME` set); Maven is downloaded by `./mvnw`
- For PostgreSQL: Docker with Docker Compose, or any PostgreSQL server

---

## Installation

### 1. Clone the repository

```bash
git clone https://github.com/genescu/ships-and-ports-api.git
cd ships-and-ports-api
```

### 2. Start the application

Without a database server (in-memory H2, data lost on restart):

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

Or with PostgreSQL in Docker:

```bash
cp .env.example .env                 # example values: demo_user / demo_password, database demo_ships
docker compose up -d                 # PostgreSQL 17 on 127.0.0.1:5432, reads .env
set -a; . ./.env; set +a             # the application reads DB_URL, DB_USERNAME, DB_PASSWORD
./mvnw spring-boot:run
```

### 3. Import a CSV

Upload a file at <http://localhost:8090/upload>:

```csv
name,imo,length,port_id,time_started,time_finished
Alpha,1111111,120,2,2016-01-04 10:00,2016-01-05 08:00
```

### 4. Query it

Dates in the URL as `dd.MM.yyyy HH:mm` or `yyyy-MM-dd HH:mm`, with the space encoded as `%20` (a `/` date cannot be
used: it splits the path, and Tomcat rejects an encoded `%2F` with HTTP 400):

```bash
curl "http://localhost:8090/ships"
curl "http://localhost:8090/port/2/04.01.2016%2012:00"
curl "http://localhost:8090/port/2/01.01.2016%2012:00/04.01.2017%2020:55"   # PostgreSQL only
```

With three stays in port 2 — Alpha `1111111` (22 h), Bravo `2222222` (2 days), Charlie `3333333` (6 h) — the summary
names the ships with the shortest and the longest stay:

```json
{"unique":3,"minTime":"0000-00-00 06:00:00","maxTime":"0000-00-02 00:00:00","avgTime":"0000-00-01 01:20:00","minTime_imo":3333333,"maxTime_imo":2222222}
```

A ship without an end time (still in port, or an empty `time_finished` cell) counts in `unique` but not in the
stay times. In `GET /port/{id}/{time}` such a ship is listed for every moment from its arrival on.

### Configuration

| Variable | Default |
|----------|---------|
| `DB_URL` | `jdbc:postgresql://localhost:5432/demo_ships` |
| `DB_USERNAME` | `demo_user` |
| `DB_PASSWORD` | none, must be set (`demo_password` in `.env.example`) |

Uploads go to `upload-dir/` (`storage.location`), emptied on every start.

`demo_user`, `demo_password` and `demo_ships` are example values; the application only uses what is set in the
environment (or in `.env` for Docker Compose).

---

## Docker Setup

| Service | Image | Port | Credentials |
|---------|-------|------|-------------|
| `postgres` | `postgres:17` | `127.0.0.1:5432` | user `${DB_USERNAME:-demo_user}`, password `${DB_PASSWORD:-demo_password}`, database `${DB_NAME:-demo_ships}` |

Data is kept in the named volume `postgres-data`; a health check runs `pg_isready`. `demo_user` /
`demo_password` are example values for local development only. `docker compose down -v` removes the container and the data.

---

## Development Commands

| Command | Purpose |
|---------|---------|
| `./mvnw spring-boot:run -Dspring-boot.run.profiles=h2` | Run with in-memory H2 |
| `./mvnw spring-boot:run` | Run against PostgreSQL (`DB_*` variables) |
| `./mvnw test` | Run the tests |
| `./mvnw verify` | Compile, test and package `target/ships-and-ports-api-0.0.1-SNAPSHOT.jar` |
| `java -jar target/ships-and-ports-api-0.0.1-SNAPSHOT.jar` | Run the packaged jar |

---

## Testing

```bash
./mvnw verify
```

42 JUnit 5 tests. 35 run on in-memory H2 in PostgreSQL mode (no Docker needed): storage service including
path-traversal attempts, upload and download controller, ship REST API, date and CSV helpers, the ships-in-port
query, and the application context.

The other 7 test the PostgreSQL-only summary query (`/port/{id}/{start}/{end}`) and the ships-in-port query on a real
PostgreSQL and are skipped unless `TEST_POSTGRES_URL` is set. Point it at a throwaway database (the tests create and
drop the table `ship`):

```bash
TEST_POSTGRES_URL=jdbc:postgresql://localhost:5432/ships_test \
TEST_POSTGRES_USERNAME=demo_user TEST_POSTGRES_PASSWORD=demo_password ./mvnw verify
```

With the Docker setup above, create the database first:
`docker compose exec postgres createdb -U demo_user ships_test`. Without Docker, `bash scripts/test-with-postgres.sh`
starts a throwaway cluster from a local PostgreSQL installation (`initdb`, `pg_ctl`; set `PG_BIN` if they are not on
`PATH`), runs `./mvnw verify` against it and removes it again. No static-analysis or style tool is configured in
the build yet.

---

## License

MIT — see [LICENSE](LICENSE).
