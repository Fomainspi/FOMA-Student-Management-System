# Maven JAR lifecycle and Nexus Repository (Docker)

This lab extends the FOMA Student Management Web project: build an executable Spring Boot JAR, run it without Maven, publish it to Nexus, retrieve it, and run the retrieved artifact.

## 1. Prerequisites

- JDK 17+
- Maven 3.8+
- Docker Engine with the Compose plugin
- At least 4 GB RAM available to Docker is recommended for a comfortable local lab
- Ports 8080 (Jenkins, if installed) and 8081 (Nexus) must be available on the host

Check the tools:

```bash
java -version
mvn -version
docker --version
docker compose version
```

## 2. Start Nexus Repository Manager in Docker

From the project root:

```bash
docker compose up -d
docker compose ps
docker compose logs -f nexus
```

The first startup can take several minutes. Wait for the log to report that Nexus is started, then open:

- http://localhost:8081

Get the initial administrator password:

```bash
docker exec nexus cat /nexus-data/admin.password
```

Sign in as `admin` with that password. Complete the setup wizard and change the password. Do not use the administrator account for routine Maven deployments.

The Compose file creates a persistent named volume called `nexus-data`. Container recreation does not remove that volume. Do not run `docker compose down -v` unless you intentionally want to delete Nexus data.

Useful container commands:

```bash
docker compose ps
docker compose logs -f nexus
docker compose stop
docker compose start
docker compose restart
docker compose down
docker volume ls
docker volume inspect nexus-data
```

Nexus uses host port 8081. Jenkins can continue using host port 8080. If another application already uses 8081, change the left side of the Compose port mapping, for example `8082:8081`, and use that host port in the browser and Maven URL.

**Network safety:** this lab mapping publishes Nexus on the host network. For a personal workstation, restrict access with your firewall and do not expose Nexus directly to the public internet. For remote access, use a protected private network or HTTPS reverse proxy.

## 3. Create Maven hosted repositories in Nexus

In the Nexus web interface:

1. Open **Server administration and configuration** → **Repositories**.
2. Select **Create repository**.
3. Choose **maven2 (hosted)**.
4. Create a release repository:
   - Name: `maven-releases`
   - Version policy: `Release`
   - Deployment policy: `Disable redeploy` (recommended)
5. Create a second Maven2 hosted repository:
   - Name: `maven-snapshots`
   - Version policy: `Snapshot`
   - Deployment policy: `Allow redeploy` (useful for the training snapshot workflow)

The repository URLs should be:

- `http://localhost:8081/repository/maven-releases/`
- `http://localhost:8081/repository/maven-snapshots/`

## 4. Create a dedicated deployment user

Create a Nexus user for Maven publishing rather than putting the admin password in Maven settings.

Assign a role with the minimum required repository permissions for both hosted repositories. For Maven2 repositories, deployment requires the repository-specific `add` and `edit` privileges; grant `browse` and `read` if the same account also needs to browse or retrieve artifacts. Keep administrative privileges separate.

## 5. Configure Maven credentials

Create or edit the local Maven settings file. This file belongs on the machine running Maven and must not be committed to Git:

```bash
mkdir -p ~/.m2
nano ~/.m2/settings.xml
```

Use the dedicated Nexus deployment account:

```xml
<settings>
  <servers>
    <server>
      <id>nexus-releases</id>
      <username>YOUR_NEXUS_DEPLOYMENT_USERNAME</username>
      <password>YOUR_NEXUS_DEPLOYMENT_PASSWORD</password>
    </server>
    <server>
      <id>nexus-snapshots</id>
      <username>YOUR_NEXUS_DEPLOYMENT_USERNAME</username>
      <password>YOUR_NEXUS_DEPLOYMENT_PASSWORD</password>
    </server>
  </servers>
</settings>
```

Protect the file:

```bash
chmod 600 ~/.m2/settings.xml
```

The server IDs must match the IDs in the project's `pom.xml`. Never commit credentials or paste real passwords into source control.

## 6. Build and run the executable JAR locally

From the directory containing `pom.xml`:

```bash
mvn clean test
mvn package
ls -lh target/*.jar
```

The expected executable artifact is:

```text
target/student-management-web-1.0.0.jar
```

Run the JAR directly, without `mvn spring-boot:run`:

```bash
java -jar target/student-management-web-1.0.0.jar --server.port=8082
```

Open http://localhost:8082. Stop the application with Ctrl+C.

This demonstrates the difference between building with Maven and running the packaged application with the Java runtime.

## 7. Publish the release artifact to Nexus

The project's `pom.xml` contains Maven `distributionManagement` entries for the release and snapshot repositories. It reads the Nexus base URL from the `NEXUS_URL` environment variable.

For Nexus on the same machine:

```bash
export NEXUS_URL=http://localhost:8081
mvn clean deploy
```

Maven runs the lifecycle through test, package, install and deploy, then uploads the artifact and Maven metadata to the matching hosted repository. Version `1.0.0` is a release, so it is published to `maven-releases`.

Verify it in Nexus by browsing the `maven-releases` repository and opening the path:

```text
life/foma/student-management-web/1.0.0/
```

If Maven runs in another container or on another machine, do not use `localhost` unless Nexus is in that same network namespace. Set `NEXUS_URL` to a hostname or IP reachable from the Maven environment.

## 8. Publish a snapshot version (optional lab)

For ongoing development, change the project version in `pom.xml` from `1.0.0` to `1.0.1-SNAPSHOT`, then run:

```bash
export NEXUS_URL=http://localhost:8081
mvn clean deploy
```

Maven routes versions ending in `-SNAPSHOT` to `maven-snapshots`. Restore `1.0.0` after the exercise if you want to repeat the release lab.

## 9. Download and run the artifact from Nexus

You can download the release JAR using Maven's dependency plugin:

```bash
mvn org.apache.maven.plugins:maven-dependency-plugin:3.8.1:get \
  -Dartifact=life.foma:student-management-web:1.0.0:jar \
  -DremoteRepositories=nexus-releases::default::http://localhost:8081/repository/maven-releases/
```

The artifact is stored in the local Maven repository under:

```text
~/.m2/repository/life/foma/student-management-web/1.0.0/
```

Run the downloaded artifact:

```bash
java -jar ~/.m2/repository/life/foma/student-management-web/1.0.0/student-management-web-1.0.0.jar --server.port=8082
```

For a protected Nexus repository, configure a matching read-only server credential in Maven settings before downloading.

## 10. Troubleshooting

| Symptom | What to check |
|---|---|
| Nexus page does not load | `docker compose ps`, `docker compose logs -f nexus`, and whether host port 8081 is free |
| Nexus is still starting | Wait and inspect container logs; first startup takes time |
| Permission denied on Nexus data | Check Docker volume ownership and container logs; do not randomly chmod the mounted data directory |
| Maven returns 401 | Check deployment username/password and matching server IDs in `~/.m2/settings.xml` |
| Maven returns 403 | Check Nexus role privileges for the target hosted repository |
| Maven cannot connect | Check `NEXUS_URL`, port mapping, firewall and network reachability |
| Release redeploy is rejected | Publish a new version; release repositories should not allow overwriting an existing release |
| Port 8081 is occupied | Change the host port in `compose.yaml` and update `NEXUS_URL` accordingly |

## 11. Classroom learning outcomes

Learners should be able to explain and demonstrate:

1. What a Maven artifact is and how Maven coordinates identify it (groupId, artifactId, version).
2. The difference between `mvn package` and `mvn deploy`.
3. How to run a Spring Boot executable JAR without Maven.
4. Why artifact repositories are used instead of rebuilding binaries on every server.
5. The difference between release and snapshot repositories.
6. How Docker volumes preserve Nexus data.
7. How credentials and least-privilege permissions protect artifact publishing.
8. How a CI/CD system such as Jenkins can build, test, publish and later deploy the same artifact.

**FOMA — Foundation of Mastering Automation** · https://foma.life
