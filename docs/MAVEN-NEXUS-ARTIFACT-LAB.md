# Maven JAR lifecycle and Nexus Repository (Docker)

This lab extends the FOMA Student Management Web project: build an executable Spring Boot JAR, run it without Maven, publish it to Nexus, retrieve it, and run the retrieved artifact.

## 1. Prerequisites and installation (Ubuntu 22.04/24.04)

Use an Ubuntu machine or Ubuntu on WSL2. These commands install Java 17, Maven and Docker Engine. Run the commands in order.

### Update Ubuntu

```bash
sudo apt update
sudo apt upgrade -y
sudo apt install -y ca-certificates curl gnupg
```

### Install Java 17 (JDK)

```bash
sudo apt install -y openjdk-17-jdk
java -version
javac -version
```

Expected: Java 17 is reported. The JDK includes the Java compiler as well as the runtime needed to build and run the Spring Boot application.

### Install Maven

```bash
sudo apt install -y maven
mvn -version
```

Maven should report its version and show that it is using Java 17. If it reports a different Java version, check `java -version` and `echo $JAVA_HOME`.

### Install Docker Engine (official Docker APT repository)

Remove conflicting distribution packages if they are installed. This does not delete Docker volumes, but do not remove packages on a machine with a managed Docker installation unless you understand its setup:

```bash
sudo apt remove -y docker.io docker-doc docker-compose podman-docker containerd runc
```

Add Docker's official signing key and APT repository:

```bash
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc

echo \
  "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.asc] https://download.docker.com/linux/ubuntu \
  $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | \
  sudo tee /etc/apt/sources.list.d/docker.list > /dev/null

sudo apt update
```

Install Docker Engine, CLI, container runtime and Buildx:

```bash
sudo apt install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin
```

Enable and start Docker:

```bash
sudo systemctl enable --now docker
sudo systemctl status docker
```

Verify Docker:

```bash
sudo docker --version
sudo docker run hello-world
```

Optional: run Docker without typing `sudo`:

```bash
sudo usermod -aG docker "$USER"
```

Log out and log back in (or restart the WSL distribution) for the group change to take effect. Then verify with `docker ps`. **Security note:** membership in the `docker` group grants root-level privileges on the host. Only add trusted users.

### Verify all prerequisites

```bash
java -version
javac -version
mvn -version
docker --version
```

You should have Java 17+, Maven and Docker Engine before continuing. Keep your Ubuntu installation and Docker packages updated.

### Resource and port checks

- Allow at least 4 GB RAM for Docker/Nexus if possible; Nexus may need several minutes on first startup.
- Host port 8081 must be free for Nexus. Jenkins can continue using 8080.
- Check port usage with `sudo ss -ltnp | grep -E ':8080|:8081'`.
- If using WSL2, run Docker commands in the Ubuntu environment where Docker Engine is installed and make sure systemd is enabled if you plan to use `systemctl`.

## 2. Start Nexus Repository Manager directly with Docker

No Docker Compose file is used in this lab. Run Nexus as a standalone Docker container.

Pull the official Nexus image:

```bash
sudo docker pull sonatype/nexus3:latest
```

Create a named volume so Nexus data survives container removal or recreation:

```bash
sudo docker volume create nexus-data
```

Start Nexus:

```bash
sudo docker run -d \
  --name nexus \
  --restart unless-stopped \
  -p 8081:8081 \
  --ulimit nofile=65536:65536 \
  -v nexus-data:/nexus-data \
  sonatype/nexus3:latest
```

Check the container and follow its startup logs:

```bash
sudo docker ps
sudo docker logs -f nexus
```

The first startup can take several minutes. Once initialized, open http://localhost:8081.

Get the initial administrator password:

```bash
sudo docker exec nexus cat /nexus-data/admin.password
```

Sign in as `admin` with that password. Complete the setup wizard and change the password. Do not use the administrator account for routine Maven deployments.

Useful Docker container commands:

```bash
sudo docker ps
sudo docker logs -f nexus
sudo docker stop nexus
sudo docker start nexus
sudo docker restart nexus
sudo docker inspect nexus
sudo docker volume ls
sudo docker volume inspect nexus-data
```

To remove and recreate only the container (for example, after changing the image), preserve the data volume:

```bash
sudo docker stop nexus
sudo docker rm nexus
sudo docker run -d \
  --name nexus \
  --restart unless-stopped \
  -p 8081:8081 \
  --ulimit nofile=65536:65536 \
  -v nexus-data:/nexus-data \
  sonatype/nexus3:latest
```

**Do not run `sudo docker volume rm nexus-data`** unless you intentionally want to delete all Nexus data. Removing the container does not remove the named volume.

Nexus uses host port 8081. Jenkins can continue using host port 8080. If another application already uses 8081, change the host-side port mapping, for example `-p 8082:8081`, and use that host port in the browser and Maven URL.

**Network safety:** this lab publishes Nexus on the host network. Restrict access with your firewall and do not expose Nexus directly to the public internet. For remote access, use a protected private network or HTTPS reverse proxy.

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
| Nexus page does not load | `sudo docker ps`, `sudo docker logs -f nexus`, and whether host port 8081 is free |
| Nexus is still starting | Wait and inspect container logs; first startup takes time |
| Permission denied on Nexus data | Check Docker volume ownership and container logs; do not randomly chmod the mounted data directory |
| Maven returns 401 | Check deployment username/password and matching server IDs in `~/.m2/settings.xml` |
| Maven returns 403 | Check Nexus role privileges for the target hosted repository |
| Maven cannot connect | Check `NEXUS_URL`, port mapping, firewall and network reachability |
| Release redeploy is rejected | Publish a new version; release repositories should not allow overwriting an existing release |
| Port 8081 is occupied | Change the host-side port in the `docker run -p` option and update `NEXUS_URL` accordingly |


### Detailed troubleshooting: Maven tests and Nexus deployment

#### A. Spring Boot test fails while creating `entityManagerFactory`

A common error is:

```text
Failed to load ApplicationContext
Unable to determine Dialect without JDBC metadata
please set 'jakarta.persistence.jdbc.url'
```

This usually means Hibernate could not obtain JDBC connection metadata. For this project, check the H2 dependency and the active datasource configuration before changing Hibernate dialect settings.

1. Confirm H2 is declared in `pom.xml`:

   ```xml
   <dependency>
     <groupId>com.h2database</groupId>
     <artifactId>h2</artifactId>
     <scope>runtime</scope>
   </dependency>
   ```

2. Confirm the default `src/main/resources/application.properties` includes a valid H2 configuration:

   ```properties
   spring.datasource.url=jdbc:h2:file:./data/studentdb
   spring.datasource.driver-class-name=org.h2.Driver
   spring.datasource.username=sa
   spring.datasource.password=
   spring.jpa.hibernate.ddl-auto=update
   ```

3. Inspect any alternate profile configuration, such as `application-mysql.properties`, and check whether an environment variable or active profile is overriding the default datasource:

   ```bash
   cat src/main/resources/application-mysql.properties
   env | grep -E 'SPRING_DATASOURCE|SPRING_PROFILES_ACTIVE|SPRING_CONFIG'
   ```

4. Confirm Maven resolves H2:

   ```bash
   mvn dependency:tree -Dincludes=com.h2database:h2
   ```

   The output should include `com.h2database:h2`.

5. Inspect the test report for the first meaningful `Caused by:` entry:

   ```bash
   sed -n '1,100p' target/surefire-reports/life.foma.students.StudentManagementApplicationTests.txt
   grep -n -i -E 'jdbc|datasource|h2|mysql|connection|url|caused by' target/surefire-reports/*.txt
   ```

For a test that should always use an isolated in-memory H2 database, explicitly configure the test datasource:

```java
package life.foma.students;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:testdb",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password="
})
class StudentManagementApplicationTests {

    @Test
    void contextLoads() {
    }
}
```

Then run:

```bash
mvn clean test
```

The in-memory database is for the test context; it does not replace the application's normal file-based H2 configuration. Do not add a hard-coded Hibernate dialect as a substitute for fixing a missing or invalid JDBC URL. Do not skip tests as the normal solution. If a temporary demonstration requires packaging despite a known test failure, `mvn clean deploy -DskipTests` skips test execution and must be clearly treated as a temporary workaround, not a successful test run.

#### B. Maven treats `${env.NEXUS_URL}` as literal text

Error example:

```text
Cannot access ${env.NEXUS_URL}/repository/maven-releases/
Unsupported transport protocol
```

The environment variable is not set in the terminal session running Maven. Set and verify it in that same terminal:

```bash
export NEXUS_URL=http://localhost:8081
echo "$NEXUS_URL"
```

The output should be `http://localhost:8081`. Confirm Nexus is running and reachable:

```bash
sudo docker ps
curl -I http://localhost:8081
```

Then retry:

```bash
mvn clean deploy
```

If Maven runs in a different container or on another machine, use a Nexus hostname or IP reachable from that environment instead of `localhost`. The export applies only to the current shell session; add it to a suitable shell profile only if a persistent setting is wanted.

#### C. Nexus returns HTTP 401 or 403

- **401 Unauthorized:** check the username and password in `~/.m2/settings.xml`.
- **403 Forbidden:** check the Nexus deployment user's role and repository privileges.
- The `<server><id>` values in `settings.xml` must exactly match `nexus-releases` and `nexus-snapshots` in `pom.xml`.
- Use a dedicated deployment account, not the Nexus administrator account.
- Protect the credentials file with `chmod 600 ~/.m2/settings.xml`; never commit real credentials.

#### D. Nexus returns HTTP 409: release asset already exists

Error example:

```text
status: 409
cannot be updated as asset already exists and redeploy is not allowed
```

This is expected when the same release version has already been published and the Nexus release repository uses the recommended `Disable redeploy` policy. It means Maven reached Nexus, but Nexus correctly refused to overwrite an immutable release.

Check the current version in `pom.xml`. For a new release, increment it (for example, `1.0.0` → `1.0.1`) and deploy again:

```bash
# Edit pom.xml and change the project version to 1.0.1
mvn clean deploy
```

For ongoing development, use a snapshot version such as `1.0.1-SNAPSHOT`; Maven will route it to the configured `maven-snapshots` repository:

```bash
# Edit pom.xml and set the project version to 1.0.1-SNAPSHOT
mvn clean deploy
```

Keep release redeployment disabled for release repositories. Do not delete or overwrite an existing release merely to make the upload succeed. Use a new version for each release.

#### E. Recommended diagnostic sequence

When publishing fails, diagnose in this order:

```bash
# 1. Run tests first
mvn clean test

# 2. Confirm Nexus is running
sudo docker ps

# 3. Set and verify the Nexus URL in this shell
export NEXUS_URL=http://localhost:8081
echo "$NEXUS_URL"

# 4. Publish only after tests pass and Nexus is reachable
mvn clean deploy
```

Read the first meaningful error in the Maven output. A test failure, a connection/configuration error, an authentication/authorization error, and an HTTP 409 version conflict are different problems and require different fixes.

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
