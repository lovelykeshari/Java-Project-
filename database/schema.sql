-- ============================================================================
-- Online Event Management System - MySQL 8.0 Database Schema (GUVI Review 2)
-- Database: online_event_management
-- ============================================================================

CREATE DATABASE IF NOT EXISTS online_event_management
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE online_event_management;

-- ----------------------------------------------------------------------------
-- 1. Users (Admin, Organizer, Attendee)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(150) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role          ENUM('ADMIN', 'ORGANIZER', 'ATTENDEE') NOT NULL DEFAULT 'ATTENDEE',
    city          VARCHAR(100) NOT NULL DEFAULT '',
    preferences   VARCHAR(255) NOT NULL DEFAULT '',
    status        ENUM('ACTIVE', 'SUSPENDED') NOT NULL DEFAULT 'ACTIVE',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_users_email UNIQUE (email)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 2. Events (Created by Organizers, Approved/Rejected by Admins)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS events (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    organizer_id  INT NOT NULL,
    title         VARCHAR(150) NOT NULL,
    category      VARCHAR(60) NOT NULL DEFAULT 'Conference',
    description   TEXT,
    event_date    DATE NOT NULL,
    event_time    TIME NOT NULL,
    venue         VARCHAR(150) NOT NULL,
    city          VARCHAR(100) NOT NULL DEFAULT '',
    status        ENUM('PENDING', 'APPROVED', 'REJECTED') NOT NULL DEFAULT 'PENDING',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_events_organizer
        FOREIGN KEY (organizer_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_events_status_date (status, event_date),
    INDEX idx_events_organizer (organizer_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 3. Tickets (Ticket tiers & inventory per Event)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tickets (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    event_id      INT NOT NULL,
    tier_name     VARCHAR(80) NOT NULL DEFAULT 'General Admission',
    price         DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    quantity      INT NOT NULL,
    sold          INT NOT NULL DEFAULT 0,
    status        ENUM('AVAILABLE', 'SOLD_OUT', 'CLOSED') NOT NULL DEFAULT 'AVAILABLE',
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_tickets_event
        FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
    CONSTRAINT chk_tickets_price CHECK (price >= 0),
    CONSTRAINT chk_tickets_qty CHECK (quantity > 0 AND sold >= 0 AND sold <= quantity),
    INDEX idx_tickets_event (event_id)
) ENGINE=InnoDB;

-- ----------------------------------------------------------------------------
-- 4. Registrations (Attendee registrations linked to Events & Tickets)
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS registrations (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    event_id      INT NOT NULL,
    attendee_id   INT NOT NULL,
    ticket_id     INT NULL,
    quantity      INT NOT NULL DEFAULT 1,
    total_amount  DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    status        ENUM('REGISTERED', 'SUBSCRIBED', 'CANCELLED') NOT NULL DEFAULT 'REGISTERED',
    registered_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reg_event
        FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE,
    CONSTRAINT fk_reg_attendee
        FOREIGN KEY (attendee_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_reg_ticket
        FOREIGN KEY (ticket_id) REFERENCES tickets(id) ON DELETE SET NULL,
    CONSTRAINT uq_reg_event_attendee UNIQUE (event_id, attendee_id),
    CONSTRAINT chk_reg_qty CHECK (quantity > 0),
    INDEX idx_reg_attendee (attendee_id)
) ENGINE=InnoDB;

-- ============================================================================
-- Sample Seed Data (Demo Users, Events, Tickets, Registrations)
-- Note: Password hashes use PBKDF2-HMAC-SHA256 format (pbkdf2$iterations$salt$hash).
-- Demo passwords are replaced/managed by the application initializer or reset script.
-- ============================================================================

INSERT IGNORE INTO users (id, name, email, password_hash, role, city, preferences, status) VALUES
    (1, 'System Admin',     'admin@eventpulse.dev',     'pbkdf2$600000$DEMO_ADMIN_PLACEHOLDER$0000',     'ADMIN',     'Bengaluru', 'governance,analytics', 'ACTIVE'),
    (2, 'Olivia Organizer', 'organizer@eventpulse.dev', 'pbkdf2$600000$DEMO_ORGANIZER_PLACEHOLDER$0000', 'ORGANIZER', 'Delhi',     'tech,workshops',       'ACTIVE'),
    (3, 'Rohan Verma',      'rohan@eventpulse.dev',     'pbkdf2$600000$DEMO_ORGANIZER_PLACEHOLDER$0000', 'ORGANIZER', 'Mumbai',    'music,design',         'ACTIVE'),
    (4, 'Arjun Attendee',   'attendee@eventpulse.dev',  'pbkdf2$600000$DEMO_ATTENDEE_PLACEHOLDER$0000',  'ATTENDEE',  'Noida',     'java,cloud,music',     'ACTIVE'),
    (5, 'Priya Sharma',     'priya@eventpulse.dev',     'pbkdf2$600000$DEMO_ATTENDEE_PLACEHOLDER$0000',  'ATTENDEE',  'Pune',      'ai,startups',          'ACTIVE');

INSERT IGNORE INTO events (id, organizer_id, title, category, description, event_date, event_time, venue, city, status) VALUES
    (1, 2, 'Java & Cloud Engineering Summit 2027', 'Technology',
     'Deep-dive sessions on Java 17+, Jakarta EE, microservices, and cloud-native persistence with hands-on labs.',
     DATE_ADD(CURDATE(), INTERVAL 21 DAY), '09:30:00', 'Convention Centre Hall A', 'Bengaluru', 'APPROVED'),
    (2, 3, 'Indie Resonance Music Festival', 'Music & Arts',
     'An evening showcase of live indie bands, acoustic sets, and interactive stage lighting.',
     DATE_ADD(CURDATE(), INTERVAL 35 DAY), '18:00:00', 'City Amphitheatre', 'Mumbai', 'APPROVED'),
    (3, 2, 'Full-Stack UI/UX Design Workshop', 'Workshop',
     'Practical design systems workshop covering responsive layouts, accessibility, and modern CSS architecture.',
     DATE_ADD(CURDATE(), INTERVAL 14 DAY), '11:00:00', 'Innovation Hub Studio 2', 'Delhi', 'APPROVED'),
    (4, 2, 'FinTech Founders Pitch Night', 'Business',
     'Early-stage startup founders pitch live to angel investors and product mentors.',
     DATE_ADD(CURDATE(), INTERVAL 28 DAY), '17:30:00', 'Tech Park Auditorium', 'Hyderabad', 'PENDING'),
    (5, 3, 'Legacy Systems Expo', 'Technology',
     'Draft submission pending schedule confirmation from venue management.',
     DATE_ADD(CURDATE(), INTERVAL 45 DAY), '10:00:00', 'Expo Grounds West', 'Pune', 'REJECTED');

INSERT IGNORE INTO tickets (id, event_id, tier_name, price, quantity, sold, status) VALUES
    (1, 1, 'Standard Pass',  499.00, 150, 42, 'AVAILABLE'),
    (2, 1, 'VIP Workshop',  1299.00,  40, 18, 'AVAILABLE'),
    (3, 2, 'General Entry',  799.00, 300, 120, 'AVAILABLE'),
    (4, 2, 'Front Stage',   1499.00,  50, 50, 'SOLD_OUT'),
    (5, 3, 'Workshop Seat',  299.00,  60, 24, 'AVAILABLE'),
    (6, 4, 'Investor Pass',  999.00,  80,  0, 'AVAILABLE');

INSERT IGNORE INTO registrations (id, event_id, attendee_id, ticket_id, quantity, total_amount, status) VALUES
    (1, 1, 4, 1, 1,  499.00, 'REGISTERED'),
    (2, 2, 4, 3, 2, 1598.00, 'REGISTERED'),
    (3, 3, 5, 5, 1,  299.00, 'REGISTERED'),
    (4, 1, 5, 2, 1, 1299.00, 'REGISTERED');
