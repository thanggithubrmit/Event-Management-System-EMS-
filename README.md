# Event Management System (EMS)

**COSC2440 – Further Programming | Assignment 2 (Group Project)**

---

## 📌 Project Overview

This project is a desktop-based Event Management System (EMS) developed as part of COSC2440 – Further Programming.

The system extends the Individual Project (Assignment 1) by introducing:
- Multiple user roles
- PostgreSQL database integration
- JavaFX graphical user interface
- Role-based access control
- Reporting and audit logging

The application is designed for administrative and participant use only and is not a public-facing system.

---

## 🛠️ Technology Stack
- **Language**: Java 17
- **Build Tool**: Maven
- **GUI**: JavaFX 21
- **Database**: PostgreSQL (Supabase) via JDBC
- **Testing**: JUnit 5
- **Packaging**: Single runnable JAR (Maven Shade)

### Libraries Used
- PostgreSQL JDBC Driver
- BCrypt (password hashing)
- ZXing (QR code generation)
- iText 7 (PDF generation)
- SLF4J (logging)

---

## 🏗️ Architecture Overview

The system follows a strict layered architecture:
1. **Models** – Domain entities and enums
2. **Repositories** – JDBC-based data access (PreparedStatements only)
3. **Services** – Business logic and validation
4. **Controllers** – Application/use-case controllers
5. **View Controllers** – JavaFX FXML controllers (UI logic only)
6. **View Models** – UI-friendly data models
7. **Utils & Config** – Utilities, DB connection, and manual dependency wiring

This structure enforces:
- Separation of concerns
- High cohesion and low coupling
- Clear responsibility per layer

---

## 👥 User Roles & Capabilities

### 1. Anonymous Visitor
- View all available events
- Filter events by type, date, location, and availability
- View limited presenter profiles
- ❌ Cannot register or access admin features

### 2. Attendee (Authenticated)
- Update personal profile
- Register for events and sessions
- Automatically receive tickets (no payment handling)
- Cancel registrations
- View and export tickets and personal schedules

### 3. Presenter (Authenticated)
- Update presenter profile
- View assigned sessions
- Upload session materials
- View presenter statistics
- Export presenter activity summaries

### 4. Event Administrator
- Create, update, and delete events and sessions
- Assign presenters to sessions
- Manage event/session tickets
- Generate and export event-level reports
- ❌ Cannot manage user accounts

### 5. System Administrator
- Full CRUD access to all entities
- User and role management
- Access to all reports
- View complete audit logs
- Includes all Event Administrator permissions

---

## 🗄️ Database
- **Database**: PostgreSQL (Supabase)
- **Schema file**: `src/main/resources/sql/setup.sql`
- The application:
  - Connects to the database on startup
  - Creates tables if required
  - Loads initial sample data
  - Supports real-time updates

### Audit Logging

All important operations (create/update/delete/login/status changes) are recorded in an `audit_logs` table using structured JSONB data.

---

## ▶️ Build & Run (MARKING SAFE)

### Requirements to Run
- **Java 17 only**
- **No JavaFX installation required**

### Build the Runnable JAR

```bash
mvn clean package
```

**Output:**
- `target/ems.jar`

### Run the Application (Marker Command)

```bash
java -jar target/ems.jar
```
### Developer
```bash
mvn clean javafx:run
```
✅ **No `--module-path`**  
✅ **No `--add-modules`**  
✅ **JavaFX runtime is bundled inside the JAR**

---

## 🧪 Testing
- Unit tests are implemented using JUnit 5
- Tests focus on:
  - Service-layer business logic
  - Utility validation methods
- Tests can be run with:

```bash
mvn test
```

---

## 📁 Project Structure (Simplified)

```
src/main/java/com/group3/ems
├── config
├── controllers
├── models
├── repositories
├── services
├── utils
├── view_controllers
├── view_models

src/main/resources
├── css
├── images
├── sql
└── views

src/test/java
```

---

## 🔐 Security Considerations
- Passwords are hashed using BCrypt
- All SQL uses PreparedStatements
- Role-based access enforced at service/controller level
- Audit logs track all critical operations

**Note**: Database credentials are stored locally for assignment purposes only.

---

## 📦 Deliverables

This submission includes:
- ✅ Java source code
- ✅ Single runnable JAR file
- ✅ Technical report (PDF)
- ✅ README with contribution details and video link

---

## 🎥 Demo Video

(Insert public video link here)

---

## 👥 Contribution Statement

(Insert agreed contribution scores here)

---

## 📝 Author

All Java files include the required Javadoc header:

```java
/**
 * @author Group 3
 */
```

---

## ✅ Final Notes for Markers
- The application is packaged as one executable JAR
- No external JavaFX installation is required
- The system demonstrates:
  - Object-Oriented Design
  - Layered architecture
  - Database integration
  - GUI-based interaction
  - Role-based access control

---
