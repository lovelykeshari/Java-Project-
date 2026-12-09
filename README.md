<div align="center">

# EventPulse — Online Event Management System

**A Java 17, Jakarta Servlet 6, JSP, and MySQL JDBC Web Platform for Event Discovery, Governance & Registration**

*Prepared for GUVI Hackathon — Review 2*

[![Java 17](https://img.shields.io/badge/Java-17-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](https://adoptium.net/)
[![Maven](https://img.shields.io/badge/Apache%20Maven-3.9+-C71A36?style=for-the-badge&logo=apachemaven&logoColor=white)](https://maven.apache.org/)
[![Jakarta Servlet](https://img.shields.io/badge/Jakarta%20Servlet-6.0-007396?style=for-the-badge&logo=eclipseide&logoColor=white)](https://jakarta.ee/specifications/servlet/6.0/)
[![JSP & JSTL](https://img.shields.io/badge/JSP%20%2F%20JSTL-3.1%20%2F%203.0-5382A1?style=for-the-badge)](https://jakarta.ee/specifications/pages/3.1/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?style=for-the-badge&logo=mysql&logoColor=white)](https://www.mysql.com/)
[![JDBC](https://img.shields.io/badge/JDBC-HikariCP%20%2B%20Connector%2FJ-00618A?style=for-the-badge)](https://dev.mysql.com/downloads/connector/j/)
[![Apache Tomcat](https://img.shields.io/badge/Apache%20Tomcat-10.1-F8DC75?style=for-the-badge&logo=apachetomcat&logoColor=black)](https://tomcat.apache.org/)
[![HTML5](https://img.shields.io/badge/HTML5-E34F26?style=for-the-badge&logo=html5&logoColor=white)](https://developer.mozilla.org/en-US/docs/Web/HTML)
[![CSS3](https://img.shields.io/badge/CSS3-1572B6?style=for-the-badge&logo=css3&logoColor=white)](https://developer.mozilla.org/en-US/docs/Web/CSS)
[![JavaScript](https://img.shields.io/badge/JavaScript-ES6-F7DF1E?style=for-the-badge&logo=javascript&logoColor=black)](https://developer.mozilla.org/en-US/docs/Web/JavaScript)

[Overview](#project-overview) • [Architecture](#application-architecture) • [Database ER](#database-er-diagram) • [Screenshots](#application-screenshots) • [Setup & Run](#how-to-run-the-application) • [Review 2 Scope](#guvi-review-2-implementation)

</div>

---

## Table of Contents

1. [Project Banner & Introduction](#eventpulse--online-event-management-system)
2. [Project Overview](#project-overview)
3. [Problem Statement](#problem-statement)
4. [Project Objectives](#project-objectives)
5. [Key Features](#key-features)
6. [User Roles — Admin, Organizer & Attendee](#user-roles--admin-organizer--attendee)
7. [Technology Stack](#technology-stack)
8. [Application Architecture](#application-architecture)
9. [Project Folder Structure](#project-folder-structure)
10. [Database Design](#database-design)
11. [Database ER Diagram](#database-er-diagram)
12. [Application Workflow Diagram](#application-workflow-diagram)
13. [Application Screenshots](#application-screenshots)
14. [UI/UX Highlights](#uiux-highlights)
15. [Database Setup Instructions](#database-setup-instructions)
16. [MySQL JDBC Configuration](#mysql-jdbc-configuration)
17. [Maven Build Instructions](#maven-build-instructions)
18. [Apache Tomcat Deployment](#apache-tomcat-deployment)
19. [How to Run the Application](#how-to-run-the-application)
20. [Project Configuration](#project-configuration)
21. [GUVI Review 2 Implementation](#guvi-review-2-implementation)
22. [Future Enhancements](#future-enhancements)
23. [Contributors](#contributors)
24. [License](#license)

---

## Project Overview

**EventPulse** is a modular Java web application built on **Java 17**, **Maven (WAR packaging)**, **Jakarta Servlets 6**, **JSP + JSTL**, **MySQL 8.0**, and **JDBC (HikariCP + MySQL Connector/J)** deployed on **Apache Tomcat 10.1**.

Originally submitted in Review 1 as a single-file prototype without JSP views, Maven structure, or MySQL configuration, EventPulse has been re-architected for **GUVI Hackathon Review 2** into clean layered packages (`model`, `dao`, `service`, `servlet`, `filter`, `util`), a normalized MySQL relational schema (`database/schema.sql`), genuine JDBC connection verification (`DBConnection.java`), and a responsive multi-role web interface.

---

## Problem Statement

Coordinating community conferences, workshops, and live events often suffers from fragmented tools: organizers lack a centralized submission and ticket-capacity view, administrators need an explicit moderation workflow before public listing, and attendees need a clear portal to browse approved events and view registration history.

From an engineering standpoint, the Review 1 prototype lacked standard Jakarta EE layering, externalized MySQL connectivity, JSP separation of concerns, and responsive frontend design. Review 2 resolves those structural, database, and UI/UX gaps.

---

## Project Objectives

- Reorganize the monolithic single-file codebase into a standard **Maven WAR project** with clean `model`, `dao`, `service`, `servlet`, `filter`, and `util` packages.
- Design a normalized **MySQL 8.0** database schema (`online_event_management`) with primary keys, foreign keys, `ENUM` status fields, check constraints, unique constraints, and timestamps.
- Implement genuine **JDBC connectivity** via `DBConnection.java`, `HikariCP`, and parameterized `PreparedStatement` DAOs—with **no silent in-memory fallback** and **honest connection diagnostics** (`/db-status`).
- Deliver a responsive, modern **JSP + CSS3 + JavaScript** user interface covering all 8 required pages and dashboards.
- Maintain transparent separation between **live database-backed functionality** and **Review 2 prototype UI preview elements**.

---

## Key Features

| Area | Capability | Status in Review 2 |
| --- | --- | --- |
| **Layered Java Architecture** | Separated into `model`, `dao`, `service`, `servlet`, `filter`, `util` | Implemented & compiled |
| **MySQL Schema & JDBC** | `online_event_management` DDL + `HikariCP` + `PreparedStatement` DAOs | Implemented |
| **Live JDBC Diagnostics** | `/db-status` runs `SELECT 1` + `DatabaseMetaData` check via `DBConnection` | Implemented |
| **Password Security** | Salted PBKDF2-HMAC-SHA256 (`600,000` iterations) + constant-time verify | Implemented |
| **Web Security Filters** | `SecurityFilter` (CSP, `X-Frame-Options`, CSRF token) + `AuthFilter` (RBAC) | Implemented |
| **Responsive JSP UI** | 8 core pages + `db-status` + `error` pages using JSTL `<c:out>` escaping | Implemented |
| **Prototype Showcase Mode** | When MySQL is offline, pages display clearly badged sample data | Implemented (Preview) |
| **Automated Unit Tests** | JUnit 5 + Mockito suite (`AccessControlAndServiceTest`, `DBConnectionTest`) | Implemented & passing |

---

## User Roles — Admin, Organizer & Attendee

| Role | Primary Responsibilities | Dashboard & Routes |
| --- | --- | --- |
| **Admin** | View registered users, monitor platform KPIs, approve or reject submitted events, inspect live JDBC status | `/admin/dashboard`, `POST /admin/decide` |
| **Organizer** | Submit new events (`PENDING` moderation status), view managed events, track attendee counts and ticket tiers | `/organizer/dashboard`, `POST /organizer/create` |
| **Attendee** | Browse approved upcoming events, inspect event schedules & ticket availability, register for events, review registration history | `/events`, `/events/details`, `/attendee/dashboard`, `POST /attendee/register` |

---

## Technology Stack

| Layer | Technology | Version | Purpose |
| --- | --- | --- | --- |
| **Language** | OpenJDK / Eclipse Temurin | `17` | Core domain, service, DAO, and servlet implementation |
| **Build Tool** | Apache Maven (`war` packaging) | `3.9.9` | Dependency management, compilation, testing, WAR packaging |
| **Web Container** | Apache Tomcat | `10.1.34` | Jakarta EE 10 Servlet/JSP runtime |
| **Web APIs** | Jakarta Servlet & JSP & JSTL | `6.0` / `3.1` / `3.0` | HTTP controllers, filters, session handling, server-side templates |
| **Database** | MySQL Community Server | `8.0` | Relational persistence (`online_event_management`) |
| **JDBC & Pooling** | MySQL Connector/J + HikariCP | `8.4.0` / `5.1.0` | Pooled JDBC connectivity and `PreparedStatement` execution |
| **Frontend** | HTML5, CSS3, Vanilla JavaScript | ES6 | Responsive cards, collapsible sidebar, live client search/filter |
| **Testing** | JUnit 5 & Mockito | `5.10.2` / `5.11.0` | Automated verification of hashing, services, and RBAC filters |

---

## Application Architecture

EventPulse follows a clean Model-View-Controller (MVC) + DAO layered architecture running inside Apache Tomcat 10.1:

```mermaid
flowchart LR
    Browser["Browser (HTML5 / CSS3 / JS)"] --> SecurityFilter["SecurityFilter\n(CSP, Headers, CSRF)"]
    SecurityFilter --> AuthFilter["AuthFilter\n(Session User + DB Status + RBAC)"]
    AuthFilter --> Servlets["Servlet Controllers\n(Home, Login, Register, Events, Dashboard, DbStatus)"]
    Servlets --> Views["JSP Views (WEB-INF/jsp/*.jsp)\nJSTL Core + Responsive CSS/JS"]
    Servlets --> Services["Service Layer\n(User, Admin, Organizer, Attendee, Stats)"]
    Services --> DAOs["JDBC DAO Layer\n(JdbcUserDAO, JdbcEventDAO, JdbcTicketDAO, JdbcRegistrationDAO)"]
    DAOs --> Pool["DBConnection\n(HikariCP + MySQL Connector/J)"]
    Pool --> MySQL[("MySQL 8.0\nonline_event_management")]
```

---

## Project Folder Structure

```text
.
├── .gitignore
├── pom.xml
├── README.md
├── database/
│   └── schema.sql                          # MySQL 8.0 DDL & sample seed data
├── docs/
│   └── screenshots/                        # Genuine screenshots captured from Tomcat 10.1
├── src/
│   ├── main/
│   │   ├── java/com/ems/
│   │   │   ├── dao/
│   │   │   │   ├── EventDAO.java
│   │   │   │   ├── JdbcEventDAO.java
│   │   │   │   ├── JdbcRegistrationDAO.java
│   │   │   │   ├── JdbcTicketDAO.java
│   │   │   │   ├── JdbcUserDAO.java
│   │   │   │   ├── RegistrationDAO.java
│   │   │   │   ├── TicketDAO.java
│   │   │   │   └── UserDAO.java
│   │   │   ├── filter/
│   │   │   │   ├── AuthFilter.java
│   │   │   │   └── SecurityFilter.java
│   │   │   ├── model/
│   │   │   │   ├── AccessDeniedException.java
│   │   │   │   ├── Admin.java
│   │   │   │   ├── Attendee.java
│   │   │   │   ├── AuthException.java
│   │   │   │   ├── EMSException.java
│   │   │   │   ├── Event.java
│   │   │   │   ├── EventStatus.java
│   │   │   │   ├── NotFoundException.java
│   │   │   │   ├── Organizer.java
│   │   │   │   ├── Registration.java
│   │   │   │   ├── Role.java
│   │   │   │   ├── SoldOutException.java
│   │   │   │   ├── Ticket.java
│   │   │   │   ├── User.java
│   │   │   │   └── ValidationException.java
│   │   │   ├── service/
│   │   │   │   ├── AdminService.java
│   │   │   │   ├── AttendeeService.java
│   │   │   │   ├── OrganizerService.java
│   │   │   │   ├── StatsService.java
│   │   │   │   └── UserService.java
│   │   │   ├── servlet/
│   │   │   │   ├── AdminActionServlet.java
│   │   │   │   ├── AttendeeActionServlet.java
│   │   │   │   ├── DashboardServlet.java
│   │   │   │   ├── DbStatusServlet.java
│   │   │   │   ├── EventDetailsServlet.java
│   │   │   │   ├── EventsServlet.java
│   │   │   │   ├── HomeServlet.java
│   │   │   │   ├── LoginServlet.java
│   │   │   │   ├── LogoutServlet.java
│   │   │   │   ├── OrganizerActionServlet.java
│   │   │   │   └── RegisterServlet.java
│   │   │   └── util/
│   │   │       ├── ActivityLog.java
│   │   │       ├── AppContext.java
│   │   │       ├── AppInitializer.java
│   │   │       ├── ConfigUtil.java
│   │   │       ├── CsrfUtil.java
│   │   │       ├── DBConnection.java
│   │   │       ├── LoginThrottle.java
│   │   │       ├── PasswordUtil.java
│   │   │       ├── PrototypeData.java
│   │   │       └── ValidationUtil.java
│   │   ├── resources/
│   │   │   └── db.properties.example       # External DB config template (no real credentials)
│   │   └── webapp/
│   │       ├── WEB-INF/
│   │       │   ├── web.xml
│   │       │   └── jsp/
│   │       │       ├── includes/
│   │       │       │   ├── footer.jspf
│   │       │       │   └── header.jspf
│   │       │       ├── admin-dashboard.jsp
│   │       │       ├── attendee-dashboard.jsp
│   │       │       ├── db-status.jsp
│   │       │       ├── error.jsp
│   │       │       ├── event-details.jsp
│   │       │       ├── events.jsp
│   │       │       ├── index.jsp
│   │       │       ├── login.jsp
│   │       │       ├── organizer-dashboard.jsp
│   │       │       └── register.jsp
│   │       └── assets/
│   │           ├── css/style.css
│   │           └── js/app.js
│   └── test/
│       └── java/com/ems/
│           ├── AccessControlAndServiceTest.java
│           └── DBConnectionTest.java
```

---

## Database Design

The schema in [database/schema.sql](database/schema.sql) defines four normalized `InnoDB` tables inside `online_event_management`:

| Table | Purpose | Key Constraints & Indexes |
| --- | --- | --- |
| `users` | Stores Admin, Organizer, and Attendee accounts with salted PBKDF2 password hashes | `PK(id)`, `UNIQUE(email)`, `ENUM` role/status, timestamps |
| `events` | Stores organizer-created events with moderation workflow status | `PK(id)`, `FK(organizer_id -> users.id) ON DELETE CASCADE`, index on `(status, event_date)` |
| `tickets` | Defines ticket tiers, pricing (`DECIMAL(10,2)`), capacity, and sold count per event | `PK(id)`, `FK(event_id -> events.id) ON DELETE CASCADE`, `CHECK(price >= 0)`, `CHECK(sold <= quantity)` |
| `registrations` | Records attendee registrations linked to events and optional ticket tiers | `PK(id)`, `FK(event_id)`, `FK(attendee_id)`, `FK(ticket_id)`, `UNIQUE(event_id, attendee_id)` |

---

## Database ER Diagram

```mermaid
erDiagram
    USERS ||--o{ EVENTS : "organizes (organizer_id)"
    USERS ||--o{ REGISTRATIONS : "registers (attendee_id)"
    EVENTS ||--o{ TICKETS : "offers (event_id)"
    EVENTS ||--o{ REGISTRATIONS : "receives (event_id)"
    TICKETS ||--o{ REGISTRATIONS : "selected_in (ticket_id)"

    USERS {
        int id PK
        varchar name
        varchar email UK
        varchar password_hash
        enum role "ADMIN | ORGANIZER | ATTENDEE"
        varchar city
        varchar preferences
        enum status "ACTIVE | SUSPENDED"
        timestamp created_at
        timestamp updated_at
    }

    EVENTS {
        int id PK
        int organizer_id FK
        varchar title
        varchar category
        text description
        date event_date
        time event_time
        varchar venue
        varchar city
        enum status "PENDING | APPROVED | REJECTED"
        timestamp created_at
        timestamp updated_at
    }

    TICKETS {
        int id PK
        int event_id FK
        varchar tier_name
        decimal price
        int quantity
        int sold
        enum status "AVAILABLE | SOLD_OUT | CLOSED"
        timestamp created_at
        timestamp updated_at
    }

    REGISTRATIONS {
        int id PK
        int event_id FK
        int attendee_id FK
        int ticket_id FK
        int quantity
        decimal total_amount
        enum status "REGISTERED | SUBSCRIBED | CANCELLED"
        timestamp registered_at
    }
```

---

## Application Workflow Diagram

```mermaid
flowchart TD
    Visitor["Visitor / User"] --> Home["Home Page (/)"]
    Home --> Browse["Browse Events (/events)"]
    Browse --> Details["Event Details (/events/details?id=...)"]
    Home --> Auth{"Sign In / Register"}
    Auth --> Login["Login (/login)"]
    Auth --> Register["Register (/register)"]

    Login --> RoleCheck{"Role Routing"}
    RoleCheck -->|ADMIN| AdminDash["Admin Dashboard (/admin/dashboard)"]
    RoleCheck -->|ORGANIZER| OrgDash["Organizer Dashboard (/organizer/dashboard)"]
    RoleCheck -->|ATTENDEE| AttDash["Attendee Dashboard (/attendee/dashboard)"]

    OrgDash -->|POST /organizer/create| PendingEvent["Event Saved as PENDING"]
    PendingEvent --> AdminDash
    AdminDash -->|POST /admin/decide| Decision{"Approve / Reject"}
    Decision -->|APPROVED| Browse
    Details -->|POST /attendee/register| RegSaved["Registration Recorded in MySQL"]
    RegSaved --> AttDash
```

---

## Application Screenshots

All screenshots below were captured directly from the live WAR running on **Apache Tomcat 10.1.34** (`http://localhost:8080/online-event-management/`):

### 1. Home Page (`/`)
![EventPulse Home Page](docs/screenshots/home.png)

### 2. Event Listing Page (`/events`)
![EventPulse Event Listing](docs/screenshots/events.png)

### 3. Event Details & Ticket Tiers (`/events/details?id=1`)
![EventPulse Event Details](docs/screenshots/event-details.png)

### 4. Admin Dashboard (`/admin/dashboard`)
![EventPulse Admin Dashboard](docs/screenshots/admin-dashboard.png)

### 5. Organizer Dashboard (`/organizer/dashboard`)
![EventPulse Organizer Dashboard](docs/screenshots/organizer-dashboard.png)

### 6. Attendee Dashboard (`/attendee/dashboard`)
![EventPulse Attendee Dashboard](docs/screenshots/attendee-dashboard.png)

### 7. Login & Registration (`/login`, `/register`)
| Login Page | Registration Page |
| :---: | :---: |
| ![Login Page](docs/screenshots/login.png) | ![Register Page](docs/screenshots/register.png) |

### 8. Live MySQL JDBC Verification (`/db-status`)
![JDBC Status Verification](docs/screenshots/db-status.png)

---

## UI/UX Highlights

- **Cohesive Design System**: Consistent slate-indigo palette, crisp typography, elevated cards, tabular KPI statistics, and semantic status badges (`APPROVED`, `PENDING`, `REJECTED`, `AVAILABLE`, `SOLD OUT`).
- **Responsive Navigation & Sidebar**: Sticky top bar with mobile hamburger menu and collapsible dark dashboard sidebar (`#dashboardSidebar`) for screens under `980px`.
- **Client-Side Interactivity**: Live search by event title/city and category dropdown filtering in `assets/js/app.js`, plus explicit prototype feedback notifications.
- **Honest Data-Source Transparency**: Every page displays the live MySQL JDBC status pill in the navbar and clearly labels when prototype sample data is shown.

---

## Database Setup Instructions

1. Ensure **MySQL Server 8.0** is installed and running on port `3306`.
2. Execute the schema and seed script [database/schema.sql](database/schema.sql):

```bash
mysql -u root -p < database/schema.sql
```

3. Confirm the `online_event_management` database and tables were created:

```sql
USE online_event_management;
SHOW TABLES;
```

Expected tables: `events`, `registrations`, `tickets`, `users`.

---

## MySQL JDBC Configuration

Database credentials are externalized in [ConfigUtil.java](src/main/java/com/ems/util/ConfigUtil.java) and [DBConnection.java](src/main/java/com/ems/util/DBConnection.java) and are **never hardcoded**.

Configure via **Option A (Environment Variables — Recommended)** or **Option B (`db.properties`)**:

### Option A: Environment Variables
```powershell
$env:EMS_DB_URL = "jdbc:mysql://localhost:3306/online_event_management?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:EMS_DB_USER = "your_mysql_user"
$env:EMS_DB_PASSWORD = "your_mysql_password"
```

### Option B: Local `db.properties`
Copy [src/main/resources/db.properties.example](src/main/resources/db.properties.example) to `src/main/resources/db.properties` (git-ignored in `.gitignore`) and fill in your local credentials:

```properties
db.url=jdbc:mysql://localhost:3306/online_event_management?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
db.user=your_mysql_user
db.password=your_mysql_password
```

---

## Maven Build Instructions

```bash
# Compile and run the JUnit 5 test suite
mvn clean test

# Package the deployable WAR archive (target/online-event-management.war)
mvn clean package
```

Verified JUnit test output:
- `AccessControlAndServiceTest`: 4 tests passed
- `DBConnectionTest`: 2 tests passed
- Total: `Tests run: 6, Failures: 0, Errors: 0, Skipped: 0`

---

## Apache Tomcat Deployment

1. Build the WAR file using `mvn clean package`.
2. Copy `target/online-event-management.war` into your Apache Tomcat 10.1 `webapps/` directory.
3. Export `EMS_DB_URL`, `EMS_DB_USER`, and `EMS_DB_PASSWORD` in the terminal (or Tomcat `setenv.bat` / `setenv.sh`) if using environment variables.
4. Start Tomcat (`bin/startup.bat` or `bin/catalina.bat run`).

---

## How to Run the Application

1. Start MySQL 8.0 and import `database/schema.sql`.
2. Configure `EMS_DB_USER` / `EMS_DB_PASSWORD` (or `src/main/resources/db.properties`).
3. Build and deploy `target/online-event-management.war` to Tomcat 10.1.
4. Open your browser:
   - Home Page: `http://localhost:8080/online-event-management/`
   - Events Catalog: `http://localhost:8080/online-event-management/events`
   - JDBC Verification: `http://localhost:8080/online-event-management/db-status`
   - Dashboards: `/admin/dashboard`, `/organizer/dashboard`, `/attendee/dashboard`

---

## Project Configuration

| Variable / Property | Default | Purpose |
| --- | --- | --- |
| `EMS_DB_URL` / `db.url` | `jdbc:mysql://localhost:3306/online_event_management?...` | MySQL 8.0 JDBC connection URL |
| `EMS_DB_USER` / `db.user` | *(required, no default)* | MySQL username |
| `EMS_DB_PASSWORD` / `db.password` | *(empty if unset)* | MySQL password |
| `EMS_COOKIE_SECURE` / `cookie.secure` | `false` | Forces `Secure` flag on session cookie behind HTTPS |

---

## GUVI Review 2 Implementation

### Improvements Over Review 1
- Replaced single-file monolith (`EventManagementSystem.java`) with a Maven WAR project across 6 structured packages (`model`, `dao`, `service`, `servlet`, `filter`, `util`).
- Replaced plain-text / Java-concatenated HTML responses with JSP + JSTL templates (`WEB-INF/jsp/`) and external CSS3/JS assets.
- Upgraded persistence architecture from in-memory defaults / H2 references to a dedicated MySQL 8.0 schema (`online_event_management`), HikariCP pooling, and `PreparedStatement` DAOs.
- Upgraded password hashing to salted PBKDF2-HMAC-SHA256 (`600,000` iterations) with CSRF tokens and role-based filters.

### Implemented vs. Prototype Scope Transparency
- **Genuinely Implemented**: Maven WAR build, Jakarta Servlet 6 controllers, `SecurityFilter` (CSP + CSRF), `AuthFilter` (RBAC on `POST` routes), `DBConnection.testConnection()` (`SELECT 1` live probe), parameterized JDBC DAOs, JSP/JSTL rendering, and JUnit 5 tests.
- **Prototype Preview Mode**: To support smooth Review 2 UI evaluation even before a local MySQL instance is configured, GET views fall back to clearly labeled sample records (`UI Prototype Sample Data`) when MySQL is disconnected, while `DBConnection` accurately reports `MySQL Disconnected` and mutating actions remain protected. Full payment gateway integration, email delivery, and multi-tier checkout remain out of Review 2 scope.

---

## Future Enhancements

- Full CRUD editing/deletion forms directly in Organizer and Admin JSP dashboards.
- Real payment gateway integration (Razorpay / Stripe sandbox) for paid ticket checkout.
- Email notifications and QR-code e-ticket PDF generation upon registration.
- Pagination and server-side SQL search/filtering for large event catalogs.

---

## Contributors

- **Lovely Keshari** — Project Author & Developer ([GitHub](https://github.com/lovelykeshari))

---

## License

This project is developed for academic and **GUVI Hackathon Review 2** demonstration purposes.
