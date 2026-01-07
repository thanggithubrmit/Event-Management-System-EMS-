-- =========================================================
--  ENUM TYPES
-- =========================================================

CREATE TYPE user_role AS ENUM (
    'ATTENDEE',
    'PRESENTER',
    'EVENT_ADMIN',
    'SYSTEM_ADMIN',
    'VISITOR'
);

CREATE TYPE presenter_role AS ENUM (
    'KEYNOTE_SPEAKER',
    'PANELIST',
    'MODERATOR',
    'SPEAKER',
    'OTHER'
);

CREATE TYPE event_status AS ENUM (
    'SCHEDULED',
    'ONGOING',
    'COMPLETED',
    'CANCELLED'
);

CREATE TYPE event_type AS ENUM (
    'CONFERENCE',
    'WORKSHOP',
    'SEMINAR',
    'MEETUP',
    'WEBINAR',
    'OTHER'
);

CREATE TYPE ticket_status AS ENUM (
    'ACTIVE',
    'USED',
    'CANCELLED'
);

CREATE TYPE ticket_type AS ENUM (
    'STANDARD',
    'VIP',
    'STUDENT',
    'FREE',
    'OTHER'
);

CREATE TYPE session_status AS ENUM (
    'SCHEDULED',
    'ONGOING',
    'COMPLETED',
    'CANCELLED'
);

CREATE TYPE notification_type AS ENUM (
    'INFO',
    'WARNING',
    'ALERT',
    'REMINDER' 
);


--  CORE PERSON / ROLE TABLES

CREATE TABLE persons (
    id              BIGSERIAL PRIMARY KEY,
    full_name       VARCHAR(200)        NOT NULL,
    date_of_birth   DATE,
    email           VARCHAR(255)        NOT NULL UNIQUE,
    phone           VARCHAR(50),
    username        VARCHAR(100)        NOT NULL UNIQUE,
    password_hash   TEXT                NOT NULL,
    role            user_role           NOT NULL,
    created_at      TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_person_dob_range CHECK (date_of_birth IS NULL OR (date_of_birth >= DATE '1900-01-01' AND date_of_birth <= CURRENT_DATE)),
    CONSTRAINT chk_person_username_len CHECK (char_length(username) BETWEEN 3 AND 50),
    CONSTRAINT chk_person_username_format CHECK (username ~ '^[A-Za-z0-9_]+$')
);

CREATE TABLE attendees (
    person_id       BIGINT PRIMARY KEY
                    REFERENCES persons(id) ON DELETE CASCADE
);

CREATE TABLE presenters (
    person_id       BIGINT PRIMARY KEY
                    REFERENCES persons(id) ON DELETE CASCADE,
    bio             TEXT,
    role            presenter_role
);

CREATE TABLE event_admins (
    person_id       BIGINT PRIMARY KEY
                    REFERENCES persons(id) ON DELETE CASCADE
);

CREATE TABLE system_admins (
    person_id       BIGINT PRIMARY KEY
                    REFERENCES persons(id) ON DELETE CASCADE
);

--  EVENTS & SESSIONS

CREATE TABLE events (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(255)        NOT NULL,
    type            event_type          NOT NULL,
    description     TEXT,
    start_date      DATE                NOT NULL,
    end_date        DATE                NOT NULL,
    location        VARCHAR(255)        NOT NULL,
    status          event_status        NOT NULL DEFAULT 'SCHEDULED',
    capacity        INTEGER,
    -- image_data REMOVED (Moved to event_images table)
    created_at      TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_event_date_range CHECK (end_date >= start_date),
    CONSTRAINT chk_event_capacity_nonnegative CHECK (capacity IS NULL OR capacity >= 0)
);

-- NEW TABLE FOR MULTIPLE IMAGES
CREATE TABLE event_images (
    id              BIGSERIAL PRIMARY KEY,
    event_id        BIGINT NOT NULL
                    REFERENCES events(id) ON DELETE CASCADE,
    image_data      BYTEA NOT NULL,
    description     VARCHAR(255),          -- Caption or alt text
    is_primary      BOOLEAN DEFAULT FALSE, -- To mark the main cover image
    uploaded_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE sessions (
    id              BIGSERIAL PRIMARY KEY,
    event_id        BIGINT              NOT NULL
                    REFERENCES events(id) ON DELETE CASCADE,
    title           VARCHAR(255)        NOT NULL,
    description     TEXT,
    start_time      TIMESTAMPTZ         NOT NULL,
    end_time        TIMESTAMPTZ         NOT NULL,
    venue           VARCHAR(255)        NOT NULL,
    capacity        INTEGER             NOT NULL,
    status          session_status      NOT NULL DEFAULT 'SCHEDULED',
    
    -- NEW COLUMN
    base_price      NUMERIC(10, 2)      NOT NULL DEFAULT 0,
    
    materials_note  TEXT,               
    created_at      TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    
    CONSTRAINT chk_session_time_range CHECK (end_time > start_time),
    CONSTRAINT chk_session_capacity_positive CHECK (capacity > 0),
    CONSTRAINT chk_session_base_price_nonnegative CHECK (base_price >= 0)
);

CREATE TABLE session_presenters (
    session_id      BIGINT NOT NULL
                    REFERENCES sessions(id) ON DELETE CASCADE,
    presenter_id    BIGINT NOT NULL
                    REFERENCES presenters(person_id) ON DELETE CASCADE,
    PRIMARY KEY (session_id, presenter_id)
);

--  SESSION MATERIALS (binary files)

CREATE TABLE session_materials (
    id              BIGSERIAL PRIMARY KEY,
    session_id      BIGINT NOT NULL
                    REFERENCES sessions(id) ON DELETE CASCADE,
    uploaded_by     BIGINT NOT NULL     
                    REFERENCES presenters(person_id) ON DELETE SET NULL,
    file_name       VARCHAR(255)        NOT NULL,
    mime_type       VARCHAR(100)        NOT NULL,
    file_data       BYTEA               NOT NULL,
    uploaded_at     TIMESTAMPTZ         NOT NULL DEFAULT NOW()
);

-- =========================================================
--  TICKETS & QR CODES
-- =========================================================

CREATE TABLE tickets (
    id              BIGSERIAL PRIMARY KEY,
    ticket_type     ticket_type         NOT NULL DEFAULT 'STANDARD',
    price           NUMERIC(10, 2)      NOT NULL DEFAULT 0,
    status          ticket_status       NOT NULL DEFAULT 'ACTIVE',
    attendee_id     BIGINT              NOT NULL
                    REFERENCES attendees(person_id) ON DELETE CASCADE,
    session_id      BIGINT              NOT NULL
                    REFERENCES sessions(id) ON DELETE CASCADE,
    cancelled_at    TIMESTAMPTZ,
    CONSTRAINT uq_ticket_attendee_session UNIQUE (attendee_id, session_id)
);

CREATE TABLE ticket_qr_codes (
    id              BIGSERIAL PRIMARY KEY,
    ticket_id       BIGINT NOT NULL
                    REFERENCES tickets(id) ON DELETE CASCADE,
    
    qr_code_data    BYTEA NOT NULL,          -- Binary image for UI display
    code_string     VARCHAR(255) NOT NULL,   -- UUID/Text for scanner lookup
    
    status          ticket_status NOT NULL DEFAULT 'ACTIVE',
    expires_at      TIMESTAMPTZ NOT NULL,    -- Expiration logic
    used_at         TIMESTAMPTZ,             -- Scan timestamp
    
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    
    CONSTRAINT uq_code_string UNIQUE (code_string),
    CONSTRAINT chk_qr_expiry_valid CHECK (expires_at > created_at)
);

CREATE TABLE schedules (
    id              BIGSERIAL PRIMARY KEY,
    attendee_id     BIGINT NOT NULL
                    REFERENCES attendees(person_id) ON DELETE CASCADE,
    session_id      BIGINT NOT NULL
                    REFERENCES sessions(id) ON DELETE CASCADE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_schedule_attendee_session UNIQUE (attendee_id, session_id)
);

--  AUDIT LOGS

CREATE TABLE audit_logs (
    id              BIGSERIAL PRIMARY KEY,
    actor_person_id BIGINT
                    REFERENCES persons(id) ON DELETE SET NULL,
    action_type     VARCHAR(100)        NOT NULL,
    entity_type     VARCHAR(100)        NOT NULL,
    entity_id       BIGINT,
    details         JSONB,
    created_at      TIMESTAMPTZ         NOT NULL DEFAULT NOW()
);

--  NOTIFICATIONS

CREATE TABLE notifications (
    id              BIGSERIAL PRIMARY KEY,
    recipient_id    BIGINT NOT NULL
                    REFERENCES persons(id) ON DELETE CASCADE,
    title           VARCHAR(255)        NOT NULL,
    message         TEXT                NOT NULL,
    type            notification_type   NOT NULL DEFAULT 'INFO',
    is_read         BOOLEAN             NOT NULL DEFAULT FALSE,
    created_at      TIMESTAMPTZ         NOT NULL DEFAULT NOW(),
    related_entity_type VARCHAR(50),    
    related_entity_id   BIGINT
);

-- =========================================================
--  REPORTING VIEWS
-- =========================================================

CREATE OR REPLACE VIEW v_session_audience AS
SELECT
    s.id            AS session_id,
    s.title,
    s.event_id,
    -- Counts how many QR codes are usable or have been used
    COUNT(tq.id) FILTER (WHERE tq.status = 'ACTIVE' OR tq.status = 'USED') AS audience_size
FROM sessions s
LEFT JOIN tickets t ON t.session_id = s.id
LEFT JOIN ticket_qr_codes tq ON tq.ticket_id = t.id
GROUP BY s.id, s.title, s.event_id;

CREATE OR REPLACE VIEW v_presenter_activity AS
SELECT
    p.person_id                     AS presenter_id,
    per.full_name,
    COUNT(DISTINCT sp.session_id)   AS session_count,
    COUNT(DISTINCT e.id)            AS event_count
FROM presenters p
JOIN persons per ON per.id = p.person_id
LEFT JOIN session_presenters sp ON sp.presenter_id = p.person_id
LEFT JOIN sessions s ON s.id = sp.session_id
LEFT JOIN events e ON e.id = s.event_id
GROUP BY p.person_id, per.full_name;

-- =========================================================
--  INDEXES
-- =========================================================

CREATE INDEX idx_events_type ON events(type);
CREATE INDEX idx_events_status ON events(status);
CREATE INDEX idx_events_date_range ON events(start_date, end_date);
CREATE INDEX idx_events_location ON events(location);

-- NEW INDEX FOR EVENT IMAGES
CREATE INDEX idx_event_images_event_id ON event_images(event_id);

CREATE INDEX idx_sessions_event_id ON sessions(event_id);
CREATE INDEX idx_sessions_time ON sessions(start_time, end_time);
CREATE INDEX idx_sessions_status ON sessions(status);

CREATE INDEX idx_tickets_attendee ON tickets(attendee_id);
CREATE INDEX idx_tickets_session ON tickets(session_id);
CREATE INDEX idx_tickets_status ON tickets(status);

CREATE INDEX idx_ticket_qr_codes_ticket_id ON ticket_qr_codes(ticket_id);
CREATE INDEX idx_ticket_qr_codes_string ON ticket_qr_codes(code_string);
CREATE INDEX idx_ticket_qr_codes_expiry ON ticket_qr_codes(expires_at);

CREATE INDEX idx_schedules_attendee ON schedules(attendee_id);

CREATE INDEX idx_audit_logs_actor ON audit_logs(actor_person_id);
CREATE INDEX idx_audit_logs_action_type ON audit_logs(action_type);
CREATE INDEX idx_audit_logs_created_at ON audit_logs(created_at);

CREATE INDEX idx_persons_role ON persons(role);

CREATE INDEX idx_notifications_recipient ON notifications(recipient_id);
CREATE INDEX idx_notifications_unread ON notifications(recipient_id) WHERE is_read = FALSE;


