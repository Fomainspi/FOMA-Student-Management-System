# FOMA Student Management — Spring Boot + Maven

A browser-based Java teaching project featuring student create/list/search/edit/delete, a responsive Thymeleaf + Bootstrap UI, Spring Data JPA, validation, H2 local persistence, optional MySQL, and a Maven build.

## Requirements

- JDK 17+
- Apache Maven 3.8+
- Docker Engine (for the Nexus lab)
- Internet access on the first build to download dependencies

Check: `java -version`, `mvn -version`, `docker --version` and `docker compose version`.

## Requirements and Ubuntu installation

Recommended environment: Ubuntu 22.04/24.04 (including Ubuntu on WSL2), JDK 17+, Maven and Docker Engine. Nexus works best when Docker has at least 4 GB RAM available. Ensure host port 8081 is free; Jenkins may continue using 8080.

### Install Java 17

```bash
sudo apt update
sudo apt install -y openjdk-17-jdk
java -version
javac -version
```

### Install Maven

```bash
sudo apt install -y maven
mvn -version
```

Confirm Maven is using Java 17.

### Install Docker Engine

Install prerequisites:

```bash
sudo apt update
sudo apt install -y ca-certificates curl gnupg
```

Add Docker's official Ubuntu repository:

```bash
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc

echo \
  "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu \
  $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | \
  sudo tee /etc/apt/sources.list.d/docker.list > /dev/null

sudo apt update
sudo apt install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin
sudo systemctl enable --now docker
```

Verify installation:

```bash
sudo docker --version
sudo docker run hello-world
```

Optional convenience (trusted users only): `sudo usermod -aG docker "$USER"`, then log out and back in. The Docker group grants root-equivalent privileges.

For the complete installation, Nexus setup, Maven credentials, artifact publishing and retrieval instructions, see [Maven JAR lifecycle and Nexus Repository lab](docs/MAVEN-NEXUS-ARTIFACT-LAB.md).

## Start the web application with Maven

From the folder containing `pom.xml`:

```bash
mvn clean
mvn test
mvn spring-boot:run
```

Then open **http://localhost:8080** in your browser. If port 8080 is already occupied, use:

```bash
mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=8082
```

## Build and run the executable JAR

Build the application:

```bash
mvn clean package
ls -lh target/*.jar
```

Run the packaged application directly with Java (without Maven):

```bash
java -jar target/student-management-web-1.0.0.jar --server.port=8082
```

Open **http://localhost:8082**. Stop with Ctrl+C. Data is stored in the local H2 database under `./data`.

## Nexus Repository with Docker

Run Sonatype Nexus Repository Manager directly as a Docker container. No Docker Compose file is required.

Pull the image and create a persistent volume:

```bash
sudo docker pull sonatype/nexus3:latest
sudo docker volume create nexus-data
```

Start the Nexus container:

```bash
sudo docker run -d \\
  --name nexus \\
  --restart unless-stopped \\
  -p 8081:8081 \\
  --ulimit nofile=65536:65536 \\
  -v nexus-data:/nexus-data \\
  sonatype/nexus3:latest
```

Check startup:

```bash
sudo docker ps
sudo docker logs -f nexus
```

Access **http://localhost:8081**. Retrieve the initial admin password:

```bash
sudo docker exec nexus cat /nexus-data/admin.password
```

Complete the first-login setup in the browser. Create hosted Maven repositories named `maven-releases` (Release) and `maven-snapshots` (Snapshot). Create a dedicated deployment user and configure its credentials in your local `~/.m2/settings.xml`; never commit credentials.

The Maven `pom.xml` is configured with `distributionManagement`. Set the Nexus base URL and publish:

```bash
export NEXUS_URL=http://localhost:8081
mvn clean deploy
```

Version `1.0.0` is uploaded to `maven-releases`. A version ending in `-SNAPSHOT` is routed to `maven-snapshots`.

**Complete hands-on guide:** [Maven JAR lifecycle and Nexus Repository lab](docs/MAVEN-NEXUS-ARTIFACT-LAB.md). It covers Docker setup, hosted repositories, Maven credentials, publishing, downloading and running the JAR retrieved from Nexus, troubleshooting and classroom outcomes.

Keep the `nexus-data` Docker volume. Removing the container does not delete this volume; do not run `docker volume rm nexus-data` unless you intentionally want to delete Nexus data. Manage the container with `sudo docker stop nexus`, `sudo docker start nexus`, and `sudo docker restart nexus`. Do not expose an unsecured Nexus instance directly to the public internet.

## Optional MySQL profile

Create a database named `foma_students`, set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables, then run:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

Do not commit real credentials. H2 console is available locally at `/h2-console` with JDBC URL `jdbc:h2:file:./data/studentdb`, username `sa`, and a blank password. Do not expose the H2 console publicly.

## Structure

- `pom.xml` — Maven project configuration, dependencies and Nexus distribution management
- - `docs/MAVEN-NEXUS-ARTIFACT-LAB.md` — end-to-end artifact publishing and retrieval lab
- `src/main/java` — application, controller, model, repository and service
- `src/main/resources/templates` — Thymeleaf browser pages
- `src/main/resources/static` — CSS and static assets
- `src/main/resources/application.properties` — local configuration
- `src/test/java` — automated tests
- `target/` — generated build output

## Classroom sequence

1. Inspect Maven coordinates, parent, properties, dependencies and plugins in `pom.xml`.
2. Run `mvn clean`, `mvn test`, `mvn package`; inspect the `target/` folder.
3. Start with `mvn spring-boot:run` and open the browser.
4. Run the executable JAR using `java -jar`, without Maven.
5. Start Nexus directly with Docker and create hosted Maven release and snapshot repositories.
6. Configure Maven credentials and publish the JAR with `mvn clean deploy`.
7. Retrieve the versioned artifact from Nexus and run that downloaded JAR.
8. Introduce Jenkins automation: checkout → test → package → publish to Nexus → deploy.
9. Trace a request: browser → `StudentController` → `StudentService` → `StudentRepository` → H2.
10. Add a field such as phone number end-to-end (entity, form, table).

## Production hardening

This is a teaching starter, not production-ready. Before public deployment, add authentication and role-based authorization, security/CSRF configuration, database migrations, backups, HTTPS, secrets management, audit logging and monitoring. Disable the H2 console outside local development. Protect Nexus with authentication, least-privilege roles, TLS, backups and network restrictions.

**Foundation of Mastering Automation (FOMA)** · https://foma.life
