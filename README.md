# spring-boot-postgresql

A small Spring Boot demo that imports ship port calls from a CSV file into PostgreSQL
and answers questions about them over a JSON API:

- which ships were in a port at a given moment;
- for a port and a time window: how many distinct ships called, and the average,
  shortest and longest stay (with the IMO number of the shortest and longest stay).

It also offers a simple upload page for the CSV file and exposes the ship table
through Spring Data REST under `/api`.

## Requirements

- Java 21 JDK (a runtime alone cannot compile; point `JAVA_HOME` at a JDK if `javac` is missing)
- No Maven installation needed: the Maven Wrapper (`./mvnw`) downloads Maven 3.9.16
- For the PostgreSQL run: Docker with Docker Compose, or any PostgreSQL server

Stack: Spring Boot 3.5.16 (Spring Framework 6, Hibernate 6, Jakarta EE), Thymeleaf,
Jackson CSV, PostgreSQL JDBC driver, H2 for tests and the quick local run.

## Configuration

Database credentials are read only from environment variables:

| Variable      | Default                                   |
|---------------|-------------------------------------------|
| `DB_URL`      | `jdbc:postgresql://localhost:5432/postgres` |
| `DB_USERNAME` | `postgres`                                |
| `DB_PASSWORD` | none, must be set                         |

Uploaded files are stored in `upload-dir/` (property `storage.location`). The folder is
emptied on every start. The application listens on port 8090.

## Run with H2 (no database needed)

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

The `h2` profile uses an in-memory H2 database in PostgreSQL mode; data is lost on
restart. The H2 console is at <http://localhost:8090/h2-console/>
(JDBC URL `jdbc:h2:mem:ships`, user `sa`, empty password).

The port summary endpoint (`/port/{id}/{startTime}/{endTime}`) uses PostgreSQL-only SQL
and works only against PostgreSQL.

## Run with PostgreSQL

```bash
docker compose up -d                 # PostgreSQL 17 on 127.0.0.1:5432
export DB_PASSWORD=docker            # local-dev default from docker-compose.yml
./mvnw spring-boot:run
```

`docker-compose.yml` uses the well-known local-dev password `docker` unless
`DB_PASSWORD` is set when it starts. Use a real password for anything beyond your
own machine. Stop the database with `docker compose down` (add `-v` to delete its data).

## Use it

1. Upload a CSV file at <http://localhost:8090/upload>. The first line is the header;
   columns may come in any order:

   ```csv
   name,imo,length,port_id,time_started,time_finished
   Alpha,1111111,120,2,2016-01-04 10:00,2016-01-05 08:00
   ```

   Only plain file names are accepted; names with a folder, `..` or an absolute path
   are rejected with HTTP 400.

2. Query the data (dates as `dd.MM.yyyy HH:mm`, `dd/MM/yyyy HH:mm` or `yyyy-MM-dd HH:mm`):

   ```bash
   curl "http://localhost:8090/ships"
   curl "http://localhost:8090/ships/1"
   curl "http://localhost:8090/port/2/04.01.2016%2012:00"
   curl "http://localhost:8090/port/2/01.01.2016%2012:00/04.01.2017%2020:55"
   ```

   `POST /ships`, `PUT /ships/{id}` and `DELETE /ships/{id}` create, update and delete
   ships with a JSON body.

## Test

```bash
./mvnw verify
```

Tests run against in-memory H2 (profile `test`); no database or Docker is needed.
They cover the storage service (including path traversal attempts), the upload and
download controller, the ship REST API, the date and CSV helpers and the
ships-in-port query.
