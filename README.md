# Event Management System (EMS) — JavaFX + PostgreSQL (JDBC)

This is a university assignment project built with **Java 17**, **JavaFX**, **Maven**, and **PostgreSQL (Supabase) via JDBC**.

## Project overview

### What it does

- **Visitor**: browse/search/filter events, view event details, view presenter profiles
- **Attendee**: register/login, browse events, register for sessions, view tickets, export tickets/schedule
- **Presenter**: view assigned sessions, upload session materials, export own data
- **Event Admin**: manage events/sessions, upload event images, view reports with charts, export reports
- **System Admin**: manage persons/events/sessions/tickets/schedules, view audit logs + global reports, export datasets

### Architecture (layered)

- `repositories` → JDBC SQL access (PreparedStatements)
- `services` → business rules + audit logging
- `controllers` → “backend” API used by UI
- `view_controllers` → JavaFX controllers/helpers (UI only; no DB logic)
- `view_models` → DTOs for UI (and report DTOs)
- `src/main/resources` → FXML, CSS, images, SQL (`setup.sql`)

## Build & Run (MARKING SAFE)

### Requirements
- **Java 17** (only requirement to run the JAR)
- Maven is only needed to build the JAR

### Build one runnable JAR

```
mvn clean package
```

Output:
- `target/ems.jar`

### Run (what markers should do)

```
java -jar target/ems.jar
```

Notes:
- **No JavaFX SDK install needed**
- **No** `--module-path` / `--add-modules` flags needed
- The JAR includes JavaFX runtimes for **Windows + Linux + macOS (Intel + Apple Silicon)**

## Development run (optional)

If you want to run during development:

```
mvn clean javafx:run
```

## Database configuration

Edit:
- `src/main/java/com/group3/ems/config/DatabaseConnection.java`

Set your JDBC values (URL, username, password) for your PostgreSQL/Supabase instance.

### Schema

- SQL schema file: `src/main/resources/sql/setup.sql`
- The app opens the DB connection on startup (see `com.group3.ems.MainApp`).

## Useful commands

- Run tests:

```
mvn test
```

- Rebuild JAR:

```
mvn clean package
```

## Troubleshooting

- **App can’t connect to DB**: check JDBC URL/credentials in `DatabaseConnection.java` and network access to Supabase.
- **JAR runs but UI doesn’t show**: ensure you run with Java 17 (not older), and that your OS allows GUI apps to launch.

---

## Demo & Source Code

🎥 **Video Demonstration:**  
[https://www.youtube.com/watch?v=q5y4iNLjCMU](https://www.youtube.com/watch?v=q5y4iNLjCMU)

💻 **GitHub Repository:**  
[https://github.com/RMIT-Vietnam-Teaching/assignment-2-build-a-backend-sgs-tut02-group3](https://github.com/RMIT-Vietnam-Teaching/assignment-2-build-a-backend-sgs-tut02-group3)

---

## Admin Account Details

The following admin accounts are available for testing and evaluation:

| Role | Username | Password |
|------|----------|----------|
| **System Admin** | `sysadmin` | `Sysadmin123.` |
| **Event Admin** | `eventadmin` | `Eventadmin123.` |

> **Note:** These accounts have full administrative privileges. System Admin can manage all entities (persons, events, sessions, tickets, schedules) and view audit logs. Event Admin can manage events and sessions within their assigned events.

---

## Contribution Breakdown (4 Members)

### Ha — Contribution Score: 3
**Role:** Project Manager  
**Responsibilities:**
- Coordinate overall project progress and ensure timely delivery  
- Plan system scope and feature prioritisation  
- Manage user authentication and role-based access control  
- Supervise team progress and resolve technical or organisational conflicts  
- Review final integration before submission  

### Nhan — Contribution Score: 3
**Role:** Frontend Developer (JavaFX)  
**Responsibilities:**
- Design and implement JavaFX user interfaces using FXML and CSS  
- Develop UI interaction and event handling  
- Integrate frontend components with backend controllers  
- Ensure consistent UI layout, navigation flow, and usability  
- Debug and refine frontend behaviour across different user roles

### Tien — Contribution Score: 3
**Role:** Report & Documentation Lead  
**Responsibilities:**
- Write and format the project report and README  
- Prepare demo structure  
- Ensure report consistency with implementation  
- Debug UI and functional issues during testing  
- Improve user experience and usability flow  

### Thang Contribution Score: 3
**Role:** Backend & Database Developer  
**Responsibilities:**
- Design and implement PostgreSQL database schema  
- Write SQL scripts (`setup.sql`) and manage JDBC connections  
- Implement repository layer using PreparedStatements  
- Develop ticket, schedule, and audit log functionalities  
- Assist with testing and data validation  

---

## Contribution Summary

| Member | Role | Contribution Score |
|--------|------|-------------------:|
| Ha    | Project Manager | 3 |
| Nhan   | Frontend Developer (JavaFX) | 3 |
| Tien   | Report & Documentation Lead | 3 |
| Thang   | Backend & Database Developer | 3 |

> All members contributed equally to planning, development, testing, and final delivery.


