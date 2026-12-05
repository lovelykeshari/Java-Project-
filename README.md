# Online Event Management System

A Java 17 / Jakarta Servlet web application for event submission, approval, registration, ticketing and user management. The application code is in one file, `src/main/java/EventManagementSystem.java`. It also has a console interface.

## Review rubric coverage

| Rubric area | Where it appears in the file |
| --- | --- |
| Problem understanding and design | Requirements and architecture below |
| Core Java | Model classes, records, enums, custom exceptions, collections, `ExecutorService` (`NotificationService`) |
| Database (JDBC) | `JdbcStore`: schema, `PreparedStatement` CRUD, purchase transaction |
| Servlets and web | Servlets, `SecurityFilter`, `AuthFilter`, `HttpSession`, HTML forms |

## Roles and features

- **Admin:** manage users, approve or reject events, change settings, view statistics and recent activity.
- **Organizer:** create, update and delete own events, manage tickets, view registrations, message attendees.
- **Attendee:** browse approved events, register or subscribe, buy tickets (simulated payment), manage profile.

## Design

```text
Browser -> SecurityFilter -> AuthFilter -> Servlets
Console ----------------------------------> Services (rules and role checks)
                                              -> DataStore (DAO interface)
                                                   -> JdbcStore (H2) | InMemoryStore
```

The file is divided into numbered sections: exceptions, model, utilities, persistence, services, web, console, demo data, configuration and tests, entry points. It uses no packages and no JSP; servlets generate the HTML.

## Requirements

- JDK 17 or newer
- Maven 3.8+ (downloads the Servlet API and the H2 driver on first build, so it needs internet access)
- Apache Tomcat 10.1 for the web interface

## Project layout

```text
pom.xml
README.md
src/main/java/EventManagementSystem.java
```

## Run the web application

```bash
mvn clean package
```

Copy `target/online-event-management.war` into Tomcat's `webapps` directory, start Tomcat and open `http://localhost:8080/online-event-management/`.

## Run the console and tests

```bash
mvn compile exec:java                          # console, H2 database
mvn compile exec:java -Dexec.args="--demo"     # console with sample data
mvn compile exec:java -Dexec.args="--memory"   # nothing is saved
mvn compile exec:java -Dexec.args="--test"     # tests, in-memory store
mvn compile exec:java -Dexec.args="--test --jdbc-url jdbc:h2:mem:test"   # tests, JDBC store
```

The tests are built into the application file. They cover hashing, roles, approval, registration, concurrent ticket sales and login lockout. They do not cover the servlets, and `mvn test` does not run them.

## Configuration

| Environment variable | Default | Purpose |
| --- | --- | --- |
| `EVENT_DB_URL` | `jdbc:h2:file:./data/event-management` | Database URL |
| `EVENT_DB_USER` / `EVENT_DB_PASSWORD` | `sa` / empty | Database login |
| `EVENT_ADMIN_PASSWORD` | `Admin123!` | Password for the admin account when first created (8+ characters) |
| `EVENT_DEMO` | `false` | `true` adds demo accounts and events in Tomcat |
| `EVENT_COOKIE_SECURE` | `false` | `true` forces Secure cookies, e.g. behind an HTTPS proxy |

The H2 path is relative to the directory the program (or Tomcat) is started from, which must be writable. Do not open the same H2 file from the console while Tomcat is running.

MySQL and SQLite dialects are present, but their drivers are not in `pom.xml`; add the driver and set `EVENT_DB_URL`.

## Accounts

| Role | Email | Password | Created |
| --- | --- | --- | --- |
| Admin | `admin@example.com` | `Admin123!` | Always |
| Organizer | `organizer@example.com` | `Organizer123!` | Demo data only |
| Attendee | `attendee@example.com` | `Attendee123!` | Demo data only |

Change these before any shared deployment.

## Web pages

| Path | Access | Purpose |
| --- | --- | --- |
| `/login`, `/register` | Public | Sign in; create an organizer or attendee account |
| `/logout` (POST) | Signed in | End the session |
| `/dashboard`, `/events` | Signed in | Role dashboard; approved upcoming events |
| `/attendee/action` (POST), `/profile` | Attendee | Register, subscribe, buy; edit profile |
| `/organizer/events` | Organizer | Events, tickets, registrations, messages |
| `/admin/users`, `/admin/events`, `/admin/settings` | Admin | Users, approvals, settings |

## Security

- PBKDF2-HMAC-SHA256 with a random salt per password, 600,000 iterations
- New session on login; `HttpOnly`, `SameSite=Strict`, cookie-only sessions with a configurable timeout
- CSRF token required on every POST
- Role re-checked from the database on every request, and again in the services
- Five failed logins for one email and address lock that pair for five minutes
- HTML escaping, security response headers, parameterized SQL

Limits: the lockout and activity log are held in memory, there is no HTTPS setup, password reset or email delivery, and payment is a mock. **Never enter a real card number.** This is an academic project, not a production ticketing system.

## Upgrading from the earlier version

Databases created by the old file cannot be reused: password hashes and column sizes changed. Start with a new database. The old `--web` and `--port` options and the `/api/...` text endpoints are replaced by the Tomcat web pages.
