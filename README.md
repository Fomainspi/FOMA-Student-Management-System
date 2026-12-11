# FOMA Student Management — Spring Boot + Maven

A browser-based Java teaching project featuring student create/list/search/edit/delete, a responsive Thymeleaf + Bootstrap UI, Spring Data JPA, validation, H2 local persistence, optional MySQL, and a Maven build.

## Requirements
- JDK 17+
- Apache Maven 3.8+
- Internet access on the first build to download dependencies

Check: `java -version` and `mvn -version`.

## Start the web application
From the folder containing `pom.xml`:

```bash
mvn clean
mvn test
mvn spring-boot:run
```

Then open **http://localhost:8080** in your browser.

To build and run an executable JAR:

```bash
mvn clean package
java -jar target/student-management-web-1.0.0.jar
```

Stop with Ctrl+C. Data is stored in the local H2 database under `./data`.

## Optional MySQL profile
Create a database named `foma_students`, set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` environment variables, then run:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

Do not commit real credentials. H2 console is available locally at `/h2-console` with JDBC URL `jdbc:h2:file:./data/studentdb`, username `sa`, and a blank password. Do not expose the H2 console publicly.

## Structure
- `pom.xml` — Maven project configuration and dependencies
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
4. Trace a request: browser → `StudentController` → `StudentService` → `StudentRepository` → H2.
5. Explain the JPA entity and validation annotations.
6. Add a field such as phone number end-to-end (entity, form, table).
7. Introduce MySQL, Git, GitHub Actions/Jenkins, Docker and deployment.

## Production hardening
This is a teaching starter, not production-ready. Before public deployment, add authentication and role-based authorization, security/CSRF configuration, database migrations, backups, HTTPS, secrets management, audit logging and monitoring. Disable the H2 console outside local development.

**Foundation of Mastering Automation (FOMA)** · https://foma.life
