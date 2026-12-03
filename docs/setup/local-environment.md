# Local environment

This guide explains how SST Hub runs locally, how each piece is configured and why. It covers
the one-command runtime, the development loop and troubleshooting.

## 1. What runs where

```mermaid
flowchart LR
    browser[Browser] -->|":3000"| nginx["frontend<br/>nginx + React build"]
    nginx -->|"/sst-hub-backend/*"| backend
    subgraph wildfly["wildfly — WildFly 26.1.3.Final on Java 8"]
        backend["sst-hub-backend.war<br/>REST · domain · SOAP client"]
        provider["legacy-soap-provider.war<br/>mock clinic (SOAP)"]
        backend -->|"SOAP ping / getExamResult"| provider
    end
    backend -->|"JNDI java:jboss/datasources/SstHubDS"| mysql[("mysql<br/>MySQL 8.4")]
```

| Service | Image | Host port | Purpose |
|---|---|---|---|
| `frontend` | built from `frontend/Dockerfile` | 3000 | Web console; proxies API calls to WildFly |
| `wildfly` | built from `docker/wildfly/Dockerfile` | 8080 | Both WARs on WildFly 26.1.3.Final, Java 8 |
| `mysql` | `mysql:8.4` | 3307 | Application database |

Host port 3307 is used for MySQL so it does not clash with a locally installed MySQL on 3306.

## 2. Run the stack

Prerequisite: Docker (Docker Desktop on Windows/macOS). Nothing else is needed to run.

```sh
docker compose up --build          # add -d to run in the background
```

Then open <http://localhost:3000>. The first build downloads Maven dependencies, WildFly and
Node packages and takes a few minutes; later builds reuse the caches.

| URL | What it is |
|---|---|
| <http://localhost:3000> | Web console |
| <http://localhost:8080/sst-hub-backend/api/health> | Backend health (200 = all dependencies UP, 503 = something is down) |
| <http://localhost:8080/legacy-soap-provider/ClinicResultService?wsdl> | Mock clinic WSDL (import it in SoapUI) |

Useful commands:

```sh
docker compose ps                        # service status and health
docker compose logs -f wildfly           # server log
docker compose down                      # stop (keeps database data)
docker compose down -v                   # stop and delete database data
scripts/smoke.sh                         # smoke test (scripts\smoke.ps1 on Windows PowerShell)
```

Every setting has a synthetic local default. To change ports or credentials, copy
`.env.example` to `.env` (git-ignored) and edit it.

## 3. How the WildFly image is built

`docker/wildfly/Dockerfile` has two stages.

**Stage 1 — build (`maven:3.9.9-eclipse-temurin-8`).** It compiles both WARs on JDK 8, the same
JDK the server runs on, and downloads MySQL Connector/J. A BuildKit cache mount keeps `~/.m2`
between builds. Tests are skipped here; they run with `./mvnw verify`.

**Stage 2 — runtime (`eclipse-temurin:8-jdk`).**

1. Downloads WildFly 26.1.3.Final from the official release and verifies its SHA-256. A tampered
   or truncated download fails the build.
2. Runs `docker/wildfly/configure.cli` with `jboss-cli` in *embedded* mode: the CLI starts an
   in-process server against `standalone.xml`, applies the changes and stops. No running server
   or network is needed.
3. Copies both WARs into `standalone/deployments`, where the deployment scanner deploys them at
   boot.
4. Runs as the non-root user `jboss`, binding the public interface to `0.0.0.0`. The management
   interface stays on the container's localhost.

### 3.1 `configure.cli`, step by step

| Step | What it does | Why |
|---|---|---|
| `module add --name=com.mysql ...` | Creates `modules/com/mysql/main` with the driver jar and a `module.xml` that depends on `javax.api` and `javax.transaction.api` | WildFly uses modular classloading (JBoss Modules). A static module is the standard way to make a JDBC driver available to the server. |
| `jdbc-driver=mysql:add(...)` | Declares the `mysql` JDBC driver backed by that module | Datasources reference drivers by name |
| `data-source=SstHubDS:add(...)` | Creates the datasource and binds it in JNDI as `java:jboss/datasources/SstHubDS` | The application never sees URLs or passwords, only a JNDI name |
| `wsdl-host=jbossws.undefined.host` | Published WSDLs use the host from the client's request | Otherwise the WSDL advertises the container's internal IP |
| `auto-deploy-zipped=${env.SST_AUTO_DEPLOY_ZIPPED:true}` | Timestamp-driven redeploys by default; development mode turns them off | See §5.3 |

Datasource details worth knowing:

- **Expressions, not values.** The connection URL, user and password are stored as
  `${env.SST_DB_HOST:localhost}` and similar. WildFly resolves them at runtime from the
  container's environment, which `docker-compose.yml` provides. No credential is baked into the
  image.
- **JTA.** Datasources are JTA-enabled by default, so container-managed transactions (and, later,
  ASO + Outbox atomicity) use this pool.
- **Fail fast.** `connectTimeout=2000` in the JDBC URL and `blocking-timeout-wait-millis=2000` on
  the pool mean an unreachable database is reported in about two seconds instead of hanging.
- **Validation.** `validate-on-match` with the MySQL connection checker ensures a broken pooled
  connection is never handed to the application, which is why the pool recovers by itself when
  MySQL comes back.

### 3.2 Driver as a module vs. as a deployment

WildFly also accepts a driver jar dropped into `deployments/`. A module was chosen because it is
the production practice. The driver is part of the server's configuration, versioned in the same
script, and not an application artifact that can be undeployed by accident.

### 3.3 How the backend gets the datasource

```java
@Resource(lookup = "java:jboss/datasources/SstHubDS")
private DataSource dataSource;
```

This is the Java EE equivalent of Spring Boot's `spring.datasource.*` properties. The difference
is that the server owns the pool and the application only looks it up by name.

## 4. Building on your machine (JDK 8)

The build **must** run on JDK 8. If it runs on another JDK, the Maven enforcer fails it with an
explicit message. Your default `JAVA_HOME` can stay on a newer JDK; point it to JDK 8 only for
this project.

- **Git Bash / macOS / Linux**
  ```sh
  export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-8.0.514.1-hotspot"   # adjust to your JDK 8
  ./mvnw -v                 # must report Java version 1.8
  ./mvnw clean verify       # builds both WARs and runs all tests
  ```
- **PowerShell**
  ```powershell
  $env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-8.0.514.1-hotspot'
  .\mvnw.cmd clean verify
  ```
- **IntelliJ IDEA**
  - Project Structure → Project → SDK = JDK 8, language level 8.
  - Settings → Build Tools → Maven → Runner → JRE = *Use Project JDK*.

The Maven Wrapper (`mvnw`) downloads and uses Maven 3.9.9, so the Maven installed on the machine
does not matter.

Why JDK 8 and not `--release 8` from a newer JDK? The application server runs Java 8, so building
on the same JDK removes a whole class of differences. JAX-WS tooling (`wsimport`) was also removed
from the JDK in Java 11.

## 5. Development mode

### 5.1 Start

```sh
./mvnw package -Pdev-deploy -DskipTests                               # build WARs into ./.deploy
docker compose -f docker-compose.yml -f compose.dev.yaml up --build   # start in development mode
```

`compose.dev.yaml` changes only the `wildfly` service:

- mounts `./.deploy` (git-ignored) as the deployments directory, replacing the WARs baked into the
  image;
- starts the server with `--debug 8787` (JDWP remote debugging);
- sets `SST_AUTO_DEPLOY_ZIPPED=false` (marker-driven deploys, see §5.3).

### 5.2 Redeploy after a change

```sh
./mvnw -pl backend package -Pdev-deploy -DskipTests     # or without -pl to redeploy both WARs
```

The `dev-deploy` profile copies the WAR into `.deploy` and writes `<war>.dodeploy`. Within a few
seconds the log shows `WFLYSRV0016: Replaced deployment "sst-hub-backend.war"`; the server is not
restarted.

### 5.3 Why marker-driven deploys

By default the deployment scanner redeploys a WAR when its timestamp is newer than the
`.deployed` marker it wrote. On Windows/macOS bind mounts, the marker's timestamp loses its
sub-second precision, so the WAR always looks newer and the scanner redeploys in a loop. With
`auto-deploy-zipped=false`, only an explicit `.dodeploy` marker triggers a deploy, which does not
depend on timestamps.

### 5.4 Remote debugging in IntelliJ

1. Run → Edit Configurations → **+** → *Remote JVM Debug*.
2. Host `localhost`, port `8787`, *Attach to remote JVM*, JDK 5–8 command-line arguments.
3. Start the configuration in Debug mode, set a breakpoint (for example in
   `HealthResource.health()`) and open <http://localhost:8080/sst-hub-backend/api/health>.

### 5.5 Frontend

```sh
cd frontend
npm install
npm run dev        # http://localhost:5173, proxies /sst-hub-backend to localhost:8080
npm test           # Vitest
npm run build      # type-check and production build
```

Set `SST_BACKEND_URL` to point the dev proxy at another backend address.

## 6. Troubleshooting

| Symptom | Cause and fix |
|---|---|
| `SST Hub must be built with JDK 8` | Maven is running on another JDK. Set `JAVA_HOME` to JDK 8 (§4). |
| `docker compose` cannot connect to the Docker API | Docker Desktop is not running. Start it and retry. |
| `Bind for 0.0.0.0:3307 failed: port is already allocated` (or 8080/3000) | Another process uses the port. Override it in `.env` (`SST_DB_HOST_PORT`, `SST_HTTP_PORT`, `SST_WEB_PORT`). |
| `wildfly` stays `unhealthy` | `docker compose logs wildfly` and `curl localhost:8080/sst-hub-backend/api/health`: the JSON names the failing dependency. |
| Health shows `database` DOWN | MySQL is not reachable. `docker compose ps mysql`; the pool reconnects automatically once MySQL is back. |
| Health shows `clinicProvider` DOWN | The provider WAR is not deployed. Check the server log for its deployment. |
| Development mode keeps redeploying | `SST_AUTO_DEPLOY_ZIPPED` is not `false`; start with both compose files (§5.1). |
| Start from a clean database | `docker compose down -v` deletes the MySQL volume. |
