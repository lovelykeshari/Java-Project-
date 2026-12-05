/*
 * ============================================================================
 *  ONLINE EVENT MANAGEMENT SYSTEM  -  Java 17, Jakarta Servlet 6, JDBC (H2)
 * ============================================================================
 *  Roles      : Admin, Event Organizer, Attendee
 *
 *  Layers (sections below): enums and exceptions, model, utilities,
 *  persistence (DAO), services, web (servlets and filters), console, demo data,
 *  configuration and tests, entry points.
 *
 *  Web    : build a WAR with the supplied pom.xml and deploy to Tomcat 10.1
 *  Console: mvn compile exec:java
 *  Tests  : mvn compile exec:java -Dexec.args=--test
 *
 *  Demo admin : admin@example.com / Admin123!   (override: EVENT_ADMIN_PASSWORD)
 * ============================================================================
 */

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.SessionCookieConfig;
import jakarta.servlet.SessionTrackingMode;
import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Scanner;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/* ========================================================================== */
/*  1. ENUMS & EXCEPTIONS                                                     */
/* ========================================================================== */

enum Role { ADMIN, ORGANIZER, ATTENDEE }

enum EventStatus { PENDING, APPROVED, REJECTED }

/** Base checked exception for every expected failure in the application. */
class EMSException extends Exception {
    EMSException(String message) { super(message); }
    EMSException(String message, Throwable cause) { super(message, cause); }
}
class ValidationException extends EMSException { ValidationException(String m) { super(m); } }
class NotFoundException extends EMSException { NotFoundException(String m) { super(m); } }
class AuthException extends EMSException { AuthException(String m) { super(m); } }
class AccessDeniedException extends EMSException { AccessDeniedException(String m) { super(m); } }
class SoldOutException extends EMSException { SoldOutException(String m) { super(m); } }

/* ========================================================================== */
/*  2. DOMAIN MODEL (OOP: abstraction, inheritance, encapsulation)            */
/* ========================================================================== */

/** Abstract base class of all system users. */
abstract class User {
    private int id;
    private String name;
    private String email;
    private String password;          // salted PBKDF2 hash, never plain text
    private final Role role;
    private String city = "";
    private String preferences = "";

    protected User(int id, String name, String email, String password, Role role) {
        this.id = id; this.name = name; this.email = email; this.password = password; this.role = role;
    }

    /** Factory method - picks the right subclass for a role (polymorphism). */
    static User create(int id, String name, String email, String password, Role role) {
        return switch (role) {
            case ADMIN -> new Admin(id, name, email, password);
            case ORGANIZER -> new Organizer(id, name, email, password);
            case ATTENDEE -> new Attendee(id, name, email, password);
        };
    }

    abstract String dashboardTitle();

    int getId() { return id; }
    void setId(int id) { this.id = id; }
    String getName() { return name; }
    void setName(String name) { this.name = name; }
    String getEmail() { return email; }
    void setEmail(String email) { this.email = email; }
    String getPassword() { return password; }
    void setPassword(String password) { this.password = password; }
    Role getRole() { return role; }
    String getCity() { return city; }
    void setCity(String city) { this.city = city == null ? "" : city; }
    String getPreferences() { return preferences; }
    void setPreferences(String p) { this.preferences = p == null ? "" : p; }

    @Override public String toString() {
        return String.format("#%d %s <%s> [%s]", id, name, email, role);
    }
}

class Admin extends User {
    Admin(int id, String name, String email, String password) { super(id, name, email, password, Role.ADMIN); }
    @Override String dashboardTitle() { return "ADMIN DASHBOARD"; }
}

class Organizer extends User {
    Organizer(int id, String name, String email, String password) { super(id, name, email, password, Role.ORGANIZER); }
    @Override String dashboardTitle() { return "EVENT ORGANIZER DASHBOARD"; }
}

class Attendee extends User {
    Attendee(int id, String name, String email, String password) { super(id, name, email, password, Role.ATTENDEE); }
    @Override String dashboardTitle() { return "ATTENDEE DASHBOARD"; }
}

class Event {
    private int id;
    private final int organizerId;
    private String title;
    private String description;
    private LocalDate date;
    private LocalTime time;
    private String venue;
    private EventStatus status;

    Event(int id, int organizerId, String title, String description,
          LocalDate date, LocalTime time, String venue, EventStatus status) {
        this.id = id; this.organizerId = organizerId; this.title = title; this.description = description;
        this.date = date; this.time = time; this.venue = venue; this.status = status;
    }

    int getId() { return id; }
    void setId(int id) { this.id = id; }
    int getOrganizerId() { return organizerId; }
    String getTitle() { return title; }
    void setTitle(String t) { this.title = t; }
    String getDescription() { return description; }
    void setDescription(String d) { this.description = d; }
    LocalDate getDate() { return date; }
    void setDate(LocalDate d) { this.date = d; }
    LocalTime getTime() { return time; }
    void setTime(LocalTime t) { this.time = t; }
    String getVenue() { return venue; }
    void setVenue(String v) { this.venue = v; }
    EventStatus getStatus() { return status; }
    void setStatus(EventStatus s) { this.status = s; }

    boolean isUpcoming() { return !date.isBefore(LocalDate.now()); }

    @Override public String toString() {
        return String.format("#%-3d %-28s %s %s  %-18s [%s]", id, title, date, time, venue, status);
    }
}

class Ticket {
    private int id;
    private final int eventId;
    private double price;
    private int quantity;
    private int sold;

    Ticket(int id, int eventId, double price, int quantity, int sold) {
        this.id = id; this.eventId = eventId; this.price = price; this.quantity = quantity; this.sold = sold;
    }
    int getId() { return id; }
    void setId(int id) { this.id = id; }
    int getEventId() { return eventId; }
    double getPrice() { return price; }
    void setPrice(double p) { this.price = p; }
    int getQuantity() { return quantity; }
    void setQuantity(int q) { this.quantity = q; }
    int getSold() { return sold; }
    void setSold(int s) { this.sold = s; }
    int available() { return quantity - sold; }

    @Override public String toString() {
        return String.format("Ticket #%d  price=%.2f  total=%d  sold=%d  available=%d", id, price, quantity, sold, available());
    }
}

/** Immutable value objects (Java records). */
record Registration(int id, int eventId, int attendeeId, LocalDateTime registeredAt, String status) { }
record Purchase(int id, int ticketId, int eventId, int attendeeId, int quantity, double amount, LocalDateTime purchasedAt) { }
record Notification(int id, int userId, String message, LocalDateTime createdAt) { }

/* ========================================================================== */
/*  3. UTILITIES: validation, hashing, activity log                           */
/* ========================================================================== */

final class Validator {
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");
    private Validator() { }

    static String required(String value, String field) throws ValidationException {
        if (value == null || value.isBlank()) throw new ValidationException(field + " is required.");
        return value.trim();
    }
    static String email(String value) throws ValidationException {
        String v = required(value, "Email");
        if (!EMAIL.matcher(v).matches()) throw new ValidationException("Invalid email format: " + v);
        return v.toLowerCase();
    }
    static void positive(double value, String field) throws ValidationException {
        if (!Double.isFinite(value) || value < 0) throw new ValidationException(field + " must be zero or more.");
    }
    static void maxLength(String value, int max, String field) throws ValidationException {
        if (value != null && value.length() > max) throw new ValidationException(field + " must be at most " + max + " characters.");
    }
    /** Luhn checksum used by the mock payment gateway. */
    static boolean luhn(String number) {
        int sum = 0; boolean alt = false;
        for (int i = number.length() - 1; i >= 0; i--) {
            int d = number.charAt(i) - '0';
            if (alt) { d *= 2; if (d > 9) d -= 9; }
            sum += d; alt = !alt;
        }
        return sum % 10 == 0;
    }
}

/** Salted PBKDF2 password hashing. Stored form: pbkdf2$iterations$salt$hash */
final class Security {
    private static final int ITERATIONS = 600_000;
    private static final int SALT_BYTES = 16;
    private static final int KEY_BITS = 256;
    private static final SecureRandom RANDOM = new SecureRandom();
    private Security() { }

    static String hash(String plain) {
        byte[] salt = new byte[SALT_BYTES];
        RANDOM.nextBytes(salt);
        Base64.Encoder b64 = Base64.getEncoder();
        return "pbkdf2$" + ITERATIONS + "$" + b64.encodeToString(salt) + "$" + b64.encodeToString(derive(plain, salt, ITERATIONS));
    }

    static boolean verify(String plain, String stored) {
        String[] part = stored.split("\\$");
        if (part.length != 4 || !part[0].equals("pbkdf2")) return false;
        try {
            byte[] salt = Base64.getDecoder().decode(part[2]);
            byte[] expected = Base64.getDecoder().decode(part[3]);
            return MessageDigest.isEqual(expected, derive(plain, salt, Integer.parseInt(part[1])));
        } catch (IllegalArgumentException e) { return false; }
    }

    private static byte[] derive(String plain, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(plain.toCharArray(), salt, iterations, KEY_BITS);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("PBKDF2 not available", e);
        } finally {
            spec.clearPassword();
        }
    }
}

/** Thread-safe, bounded activity log (System Activity Monitoring). */
final class ActivityLog {
    private static final Deque<String> ENTRIES = new ConcurrentLinkedDeque<>();
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private ActivityLog() { }

    static void record(String message) {
        ENTRIES.addLast(LocalDateTime.now().format(FMT) + " | [" + Thread.currentThread().getName() + "] " + message);
        while (ENTRIES.size() > 200) ENTRIES.pollFirst();
    }
    static List<String> recent(int n) {
        List<String> all = new ArrayList<>(ENTRIES);
        return all.subList(Math.max(0, all.size() - n), all.size());
    }
}

/* ========================================================================== */
/*  4. PERSISTENCE LAYER                                                      */
/* ========================================================================== */

/** Storage abstraction. Services only depend on this interface. */
interface DataStore {
    User addUser(User u) throws EMSException;
    void updateUser(User u) throws EMSException;
    void deleteUser(int id) throws EMSException;
    Optional<User> findUser(int id) throws EMSException;
    Optional<User> findUserByEmail(String email) throws EMSException;
    List<User> users() throws EMSException;

    Event addEvent(Event e) throws EMSException;
    void updateEvent(Event e) throws EMSException;
    void deleteEvent(int id) throws EMSException;
    Optional<Event> findEvent(int id) throws EMSException;
    List<Event> events() throws EMSException;

    Ticket addTicket(Ticket t) throws EMSException;
    void updateTicket(Ticket t) throws EMSException;
    Optional<Ticket> findTicket(int id) throws EMSException;
    List<Ticket> ticketsForEvent(int eventId) throws EMSException;

    Registration addRegistration(Registration r) throws EMSException;
    List<Registration> registrations() throws EMSException;

    /** Atomically reserves tickets and records the purchase. */
    Purchase purchase(int ticketId, int attendeeId, int qty) throws EMSException;
    List<Purchase> purchases() throws EMSException;

    void addNotification(Notification n) throws EMSException;
    List<Notification> notificationsFor(int userId) throws EMSException;

    String getSetting(String key, String defaultValue) throws EMSException;
    void setSetting(String key, String value) throws EMSException;
    Map<String, String> settings() throws EMSException;
}

/** Default store: everything lives in Java collections (no database needed). */
class InMemoryStore implements DataStore {
    private final Map<Integer, User> users = new TreeMap<>();
    private final Map<Integer, Event> events = new TreeMap<>();
    private final Map<Integer, Ticket> tickets = new TreeMap<>();
    private final List<Registration> registrations = new ArrayList<>();
    private final List<Purchase> purchases = new ArrayList<>();
    private final List<Notification> notifications = new ArrayList<>();
    private final Map<String, String> settings = new TreeMap<>();
    private final AtomicInteger userSeq = new AtomicInteger(1), eventSeq = new AtomicInteger(1),
            ticketSeq = new AtomicInteger(1), regSeq = new AtomicInteger(1),
            purchaseSeq = new AtomicInteger(1), noteSeq = new AtomicInteger(1);

    @Override public synchronized User addUser(User u) throws EMSException {
        if (findUserByEmail(u.getEmail()).isPresent()) throw new ValidationException("Email already registered: " + u.getEmail());
        u.setId(userSeq.getAndIncrement());
        users.put(u.getId(), u);
        return u;
    }
    @Override public synchronized void updateUser(User u) throws EMSException {
        if (!users.containsKey(u.getId())) throw new NotFoundException("User not found: " + u.getId());
        Optional<User> clash = findUserByEmail(u.getEmail());
        if (clash.isPresent() && clash.get().getId() != u.getId()) throw new ValidationException("Email already in use: " + u.getEmail());
        users.put(u.getId(), u);
    }
    @Override public synchronized void deleteUser(int id) throws EMSException {
        if (users.remove(id) == null) throw new NotFoundException("User not found: " + id);
        List<Integer> owned = events.values().stream().filter(e -> e.getOrganizerId() == id).map(Event::getId).toList();
        for (int eventId : owned) deleteEvent(eventId);
        registrations.removeIf(r -> r.attendeeId() == id);
        purchases.removeIf(p -> p.attendeeId() == id);
        notifications.removeIf(n -> n.userId() == id);
    }
    @Override public synchronized Optional<User> findUser(int id) { return Optional.ofNullable(users.get(id)); }
    @Override public synchronized Optional<User> findUserByEmail(String email) {
        return users.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
    }
    @Override public synchronized List<User> users() { return new ArrayList<>(users.values()); }

    @Override public synchronized Event addEvent(Event e) { e.setId(eventSeq.getAndIncrement()); events.put(e.getId(), e); return e; }
    @Override public synchronized void updateEvent(Event e) throws EMSException {
        if (!events.containsKey(e.getId())) throw new NotFoundException("Event not found: " + e.getId());
        events.put(e.getId(), e);
    }
    @Override public synchronized void deleteEvent(int id) throws EMSException {
        if (events.remove(id) == null) throw new NotFoundException("Event not found: " + id);
        tickets.values().removeIf(t -> t.getEventId() == id);
        registrations.removeIf(r -> r.eventId() == id);
        purchases.removeIf(p -> p.eventId() == id);
    }
    @Override public synchronized Optional<Event> findEvent(int id) { return Optional.ofNullable(events.get(id)); }
    @Override public synchronized List<Event> events() { return new ArrayList<>(events.values()); }

    @Override public synchronized Ticket addTicket(Ticket t) { t.setId(ticketSeq.getAndIncrement()); tickets.put(t.getId(), t); return t; }
    @Override public synchronized void updateTicket(Ticket t) throws EMSException {
        Ticket current = tickets.get(t.getId());
        if (current == null) throw new NotFoundException("Ticket not found: " + t.getId());
        if (t.getQuantity() < current.getSold()) throw new ValidationException("Quantity is below tickets already sold.");
        current.setPrice(t.getPrice());
        current.setQuantity(t.getQuantity());
    }
    @Override public synchronized Optional<Ticket> findTicket(int id) { return Optional.ofNullable(tickets.get(id)); }
    @Override public synchronized List<Ticket> ticketsForEvent(int eventId) {
        return tickets.values().stream().filter(t -> t.getEventId() == eventId).collect(Collectors.toList());
    }

    @Override public synchronized Registration addRegistration(Registration r) throws EMSException {
        boolean dup = registrations.stream().anyMatch(x -> x.eventId() == r.eventId() && x.attendeeId() == r.attendeeId());
        if (dup) throw new ValidationException("Already registered/subscribed for this event.");
        Registration saved = new Registration(regSeq.getAndIncrement(), r.eventId(), r.attendeeId(), r.registeredAt(), r.status());
        registrations.add(saved);
        return saved;
    }
    @Override public synchronized List<Registration> registrations() { return new ArrayList<>(registrations); }

    @Override public synchronized Purchase purchase(int ticketId, int attendeeId, int qty) throws EMSException {
        Ticket t = tickets.get(ticketId);
        if (t == null) throw new NotFoundException("Ticket not found: " + ticketId);
        if (qty > t.available()) throw new SoldOutException("Only " + t.available() + " ticket(s) left.");
        t.setSold(t.getSold() + qty);
        Purchase p = new Purchase(purchaseSeq.getAndIncrement(), ticketId, t.getEventId(), attendeeId, qty,
                t.getPrice() * qty, LocalDateTime.now());
        purchases.add(p);
        return p;
    }
    @Override public synchronized List<Purchase> purchases() { return new ArrayList<>(purchases); }

    @Override public synchronized void addNotification(Notification n) {
        notifications.add(new Notification(noteSeq.getAndIncrement(), n.userId(), n.message(), n.createdAt()));
    }
    @Override public synchronized List<Notification> notificationsFor(int userId) {
        return notifications.stream().filter(n -> n.userId() == userId).collect(Collectors.toList());
    }

    @Override public synchronized String getSetting(String key, String def) { return settings.getOrDefault(key, def); }
    @Override public synchronized void setSetting(String key, String value) { settings.put(key, value); }
    @Override public synchronized Map<String, String> settings() { return new TreeMap<>(settings); }
}

/**
 * JDBC store (H2 by default; MySQL and SQLite dialects also provided).
 * Demonstrates: schema design, CRUD with PreparedStatement, transactions.
 * The matching JDBC driver jar must be on the classpath.
 */
class JdbcStore implements DataStore, AutoCloseable {
    private interface RowMapper<T> { T map(ResultSet rs) throws SQLException; }

    private final Connection con;
    private final boolean mysql;
    private final boolean h2;

    /** Needed inside Tomcat, where drivers in WEB-INF/lib are not registered automatically. */
    private static void loadDriver(String url) throws EMSException {
        String driver = url.startsWith("jdbc:h2") ? "org.h2.Driver"
                : url.startsWith("jdbc:sqlite") ? "org.sqlite.JDBC"
                : url.startsWith("jdbc:mysql") ? "com.mysql.cj.jdbc.Driver" : null;
        if (driver == null) return;
        try { Class.forName(driver); }
        catch (ClassNotFoundException e) { throw new EMSException("JDBC driver not on the classpath: " + driver, e); }
    }

    @Override public synchronized void close() throws SQLException { con.close(); }

    JdbcStore(String url, String user, String password) throws EMSException {
        loadDriver(url);
        try {
            this.con = (url.startsWith("jdbc:sqlite") || user == null || user.isEmpty())
                    ? DriverManager.getConnection(url) : DriverManager.getConnection(url, user, password);
            this.h2 = url.startsWith("jdbc:h2");
            this.mysql = url.startsWith("jdbc:mysql") || url.startsWith("jdbc:mariadb");
            if (url.startsWith("jdbc:sqlite")) { try (Statement st = con.createStatement()) { st.execute("PRAGMA foreign_keys = ON"); } }
            createSchema();
        } catch (SQLException e) {
            throw new EMSException("Cannot connect to database (is the JDBC driver on the classpath?): " + e.getMessage(), e);
        }
    }

    /* ---------------- schema design ---------------- */
    private void createSchema() throws SQLException {
        String pk = mysql ? "INT PRIMARY KEY AUTO_INCREMENT"
                : h2 ? "INT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY" : "INTEGER PRIMARY KEY AUTOINCREMENT";
        String[] ddl = {
            "CREATE TABLE IF NOT EXISTS users (id " + pk + ", name VARCHAR(100) NOT NULL, email VARCHAR(150) NOT NULL UNIQUE, "
                + "password VARCHAR(255) NOT NULL, role VARCHAR(20) NOT NULL, city VARCHAR(100), preferences VARCHAR(255))",
            "CREATE TABLE IF NOT EXISTS events (id " + pk + ", organizer_id INT NOT NULL, title VARCHAR(150) NOT NULL, "
                + "description VARCHAR(1000), event_date VARCHAR(10) NOT NULL, event_time VARCHAR(8) NOT NULL, "
                + "venue VARCHAR(150) NOT NULL, status VARCHAR(20) NOT NULL, "
                + "FOREIGN KEY (organizer_id) REFERENCES users(id) ON DELETE CASCADE)",
            "CREATE TABLE IF NOT EXISTS tickets (id " + pk + ", event_id INT NOT NULL, price DOUBLE PRECISION NOT NULL, "
                + "quantity INT NOT NULL, sold INT NOT NULL DEFAULT 0, "
                + "FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE)",
            "CREATE TABLE IF NOT EXISTS registrations (id " + pk + ", event_id INT NOT NULL, attendee_id INT NOT NULL, "
                + "registered_at VARCHAR(40) NOT NULL, status VARCHAR(20) NOT NULL, UNIQUE (event_id, attendee_id), "
                + "FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE, "
                + "FOREIGN KEY (attendee_id) REFERENCES users(id) ON DELETE CASCADE)",
            "CREATE TABLE IF NOT EXISTS purchases (id " + pk + ", ticket_id INT NOT NULL, event_id INT NOT NULL, "
                + "attendee_id INT NOT NULL, quantity INT NOT NULL, amount DOUBLE PRECISION NOT NULL, purchased_at VARCHAR(40) NOT NULL, "
                + "FOREIGN KEY (ticket_id) REFERENCES tickets(id) ON DELETE CASCADE, "
                + "FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE, "
                + "FOREIGN KEY (attendee_id) REFERENCES users(id) ON DELETE CASCADE)",
            "CREATE TABLE IF NOT EXISTS notifications (id " + pk + ", user_id INT NOT NULL, message VARCHAR(1000) NOT NULL, "
                + "created_at VARCHAR(40) NOT NULL, FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE)",
            "CREATE TABLE IF NOT EXISTS settings (k VARCHAR(100) PRIMARY KEY, v VARCHAR(255) NOT NULL)"
        };
        try (Statement st = con.createStatement()) { for (String sql : ddl) st.execute(sql); }
    }

    /* ---------------- tiny JDBC helpers ---------------- */
    private static void bind(PreparedStatement ps, Object[] params) throws SQLException {
        for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
    }
    private <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) throws EMSException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> out = new ArrayList<>();
                while (rs.next()) out.add(mapper.map(rs));
                return out;
            }
        } catch (SQLException e) { throw new EMSException("Database error: " + e.getMessage(), e); }
    }
    private int update(String sql, Object... params) throws EMSException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) { throw new EMSException("Database error: " + e.getMessage(), e); }
    }
    private int insert(String sql, Object... params) throws EMSException {
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) { return keys.next() ? keys.getInt(1) : 0; }
        } catch (SQLException e) { throw new EMSException("Database error: " + e.getMessage(), e); }
    }

    /* ---------------- row mappers ---------------- */
    private static User mapUser(ResultSet rs) throws SQLException {
        User u = User.create(rs.getInt("id"), rs.getString("name"), rs.getString("email"),
                rs.getString("password"), Role.valueOf(rs.getString("role")));
        u.setCity(rs.getString("city")); u.setPreferences(rs.getString("preferences"));
        return u;
    }
    private static Event mapEvent(ResultSet rs) throws SQLException {
        return new Event(rs.getInt("id"), rs.getInt("organizer_id"), rs.getString("title"), rs.getString("description"),
                LocalDate.parse(rs.getString("event_date")), LocalTime.parse(rs.getString("event_time")),
                rs.getString("venue"), EventStatus.valueOf(rs.getString("status")));
    }
    private static Ticket mapTicket(ResultSet rs) throws SQLException {
        return new Ticket(rs.getInt("id"), rs.getInt("event_id"), rs.getDouble("price"), rs.getInt("quantity"), rs.getInt("sold"));
    }
    private static Registration mapReg(ResultSet rs) throws SQLException {
        return new Registration(rs.getInt("id"), rs.getInt("event_id"), rs.getInt("attendee_id"),
                LocalDateTime.parse(rs.getString("registered_at")), rs.getString("status"));
    }
    private static Purchase mapPurchase(ResultSet rs) throws SQLException {
        return new Purchase(rs.getInt("id"), rs.getInt("ticket_id"), rs.getInt("event_id"), rs.getInt("attendee_id"),
                rs.getInt("quantity"), rs.getDouble("amount"), LocalDateTime.parse(rs.getString("purchased_at")));
    }

    /* ---------------- users ---------------- */
    @Override public synchronized User addUser(User u) throws EMSException {
        if (findUserByEmail(u.getEmail()).isPresent()) throw new ValidationException("Email already registered: " + u.getEmail());
        u.setId(insert("INSERT INTO users(name,email,password,role,city,preferences) VALUES(?,?,?,?,?,?)",
                u.getName(), u.getEmail(), u.getPassword(), u.getRole().name(), u.getCity(), u.getPreferences()));
        return u;
    }
    @Override public synchronized void updateUser(User u) throws EMSException {
        Optional<User> clash = findUserByEmail(u.getEmail());
        if (clash.isPresent() && clash.get().getId() != u.getId()) throw new ValidationException("Email already in use: " + u.getEmail());
        int rows = update("UPDATE users SET name=?, email=?, password=?, role=?, city=?, preferences=? WHERE id=?",
                u.getName(), u.getEmail(), u.getPassword(), u.getRole().name(), u.getCity(), u.getPreferences(), u.getId());
        if (rows == 0) throw new NotFoundException("User not found: " + u.getId());
    }
    @Override public synchronized void deleteUser(int id) throws EMSException {
        if (update("DELETE FROM users WHERE id=?", id) == 0) throw new NotFoundException("User not found: " + id);
    }
    @Override public synchronized Optional<User> findUser(int id) throws EMSException {
        return query("SELECT * FROM users WHERE id=?", JdbcStore::mapUser, id).stream().findFirst();
    }
    @Override public synchronized Optional<User> findUserByEmail(String email) throws EMSException {
        return query("SELECT * FROM users WHERE LOWER(email)=LOWER(?)", JdbcStore::mapUser, email).stream().findFirst();
    }
    @Override public synchronized List<User> users() throws EMSException { return query("SELECT * FROM users ORDER BY id", JdbcStore::mapUser); }

    /* ---------------- events ---------------- */
    @Override public synchronized Event addEvent(Event e) throws EMSException {
        e.setId(insert("INSERT INTO events(organizer_id,title,description,event_date,event_time,venue,status) VALUES(?,?,?,?,?,?,?)",
                e.getOrganizerId(), e.getTitle(), e.getDescription(), e.getDate().toString(), e.getTime().toString(),
                e.getVenue(), e.getStatus().name()));
        return e;
    }
    @Override public synchronized void updateEvent(Event e) throws EMSException {
        int rows = update("UPDATE events SET title=?, description=?, event_date=?, event_time=?, venue=?, status=? WHERE id=?",
                e.getTitle(), e.getDescription(), e.getDate().toString(), e.getTime().toString(), e.getVenue(),
                e.getStatus().name(), e.getId());
        if (rows == 0) throw new NotFoundException("Event not found: " + e.getId());
    }
    @Override public synchronized void deleteEvent(int id) throws EMSException {
        if (update("DELETE FROM events WHERE id=?", id) == 0) throw new NotFoundException("Event not found: " + id);
    }
    @Override public synchronized Optional<Event> findEvent(int id) throws EMSException {
        return query("SELECT * FROM events WHERE id=?", JdbcStore::mapEvent, id).stream().findFirst();
    }
    @Override public synchronized List<Event> events() throws EMSException { return query("SELECT * FROM events ORDER BY id", JdbcStore::mapEvent); }

    /* ---------------- tickets ---------------- */
    @Override public synchronized Ticket addTicket(Ticket t) throws EMSException {
        t.setId(insert("INSERT INTO tickets(event_id,price,quantity,sold) VALUES(?,?,?,?)",
                t.getEventId(), t.getPrice(), t.getQuantity(), t.getSold()));
        return t;
    }
    @Override public synchronized void updateTicket(Ticket t) throws EMSException {
        if (update("UPDATE tickets SET price=?, quantity=? WHERE id=? AND sold<=?",
                t.getPrice(), t.getQuantity(), t.getId(), t.getQuantity()) == 0)
            throw new ValidationException("Ticket not found, or quantity is below tickets already sold.");
    }
    @Override public synchronized Optional<Ticket> findTicket(int id) throws EMSException {
        return query("SELECT * FROM tickets WHERE id=?", JdbcStore::mapTicket, id).stream().findFirst();
    }
    @Override public synchronized List<Ticket> ticketsForEvent(int eventId) throws EMSException {
        return query("SELECT * FROM tickets WHERE event_id=? ORDER BY id", JdbcStore::mapTicket, eventId);
    }

    /* ---------------- registrations ---------------- */
    @Override public synchronized Registration addRegistration(Registration r) throws EMSException {
        boolean dup = !query("SELECT id FROM registrations WHERE event_id=? AND attendee_id=?", rs -> rs.getInt(1),
                r.eventId(), r.attendeeId()).isEmpty();
        if (dup) throw new ValidationException("Already registered/subscribed for this event.");
        int id = insert("INSERT INTO registrations(event_id,attendee_id,registered_at,status) VALUES(?,?,?,?)",
                r.eventId(), r.attendeeId(), r.registeredAt().toString(), r.status());
        return new Registration(id, r.eventId(), r.attendeeId(), r.registeredAt(), r.status());
    }
    @Override public synchronized List<Registration> registrations() throws EMSException {
        return query("SELECT * FROM registrations ORDER BY id", JdbcStore::mapReg);
    }

    /** TRANSACTION: reserve stock + insert purchase, commit together or roll back together. */
    @Override public synchronized Purchase purchase(int ticketId, int attendeeId, int qty) throws EMSException {
        try {
            con.setAutoCommit(false);
            try {
                Ticket t = findTicket(ticketId).orElseThrow(() -> new NotFoundException("Ticket not found: " + ticketId));
                int rows = update("UPDATE tickets SET sold = sold + ? WHERE id = ? AND quantity - sold >= ?", qty, ticketId, qty);
                if (rows == 0) throw new SoldOutException("Not enough tickets left (requested " + qty + ").");
                double amount = t.getPrice() * qty;
                LocalDateTime now = LocalDateTime.now();
                int id = insert("INSERT INTO purchases(ticket_id,event_id,attendee_id,quantity,amount,purchased_at) VALUES(?,?,?,?,?,?)",
                        ticketId, t.getEventId(), attendeeId, qty, amount, now.toString());
                con.commit();
                return new Purchase(id, ticketId, t.getEventId(), attendeeId, qty, amount, now);
            } catch (EMSException | RuntimeException ex) {
                con.rollback();
                throw ex;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new EMSException("Transaction failed: " + e.getMessage(), e);
        }
    }
    @Override public synchronized List<Purchase> purchases() throws EMSException {
        return query("SELECT * FROM purchases ORDER BY id", JdbcStore::mapPurchase);
    }

    /* ---------------- notifications & settings ---------------- */
    @Override public synchronized void addNotification(Notification n) throws EMSException {
        insert("INSERT INTO notifications(user_id,message,created_at) VALUES(?,?,?)", n.userId(), n.message(), n.createdAt().toString());
    }
    @Override public synchronized List<Notification> notificationsFor(int userId) throws EMSException {
        return query("SELECT * FROM notifications WHERE user_id=? ORDER BY id",
                rs -> new Notification(rs.getInt("id"), rs.getInt("user_id"), rs.getString("message"),
                        LocalDateTime.parse(rs.getString("created_at"))), userId);
    }
    @Override public synchronized String getSetting(String key, String def) throws EMSException {
        return query("SELECT v FROM settings WHERE k=?", rs -> rs.getString(1), key).stream().findFirst().orElse(def);
    }
    @Override public synchronized void setSetting(String key, String value) throws EMSException {
        if (update("UPDATE settings SET v=? WHERE k=?", value, key) == 0) update("INSERT INTO settings(k,v) VALUES(?,?)", key, value);
    }
    @Override public synchronized Map<String, String> settings() throws EMSException {
        Map<String, String> m = new TreeMap<>();
        for (String[] kv : query("SELECT k, v FROM settings", rs -> new String[]{rs.getString(1), rs.getString(2)})) m.put(kv[0], kv[1]);
        return m;
    }
}

/* ========================================================================== */
/*  5. SERVICES (business logic)                                              */
/* ========================================================================== */

/** Background delivery of notifications using a single worker thread. */
class NotificationService {
    private final DataStore store;
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "notification-worker");
        t.setDaemon(true);
        return t;
    });

    NotificationService(DataStore store) { this.store = store; }

    void notifyUser(int userId, String message) {
        worker.submit(() -> {
            try {
                store.addNotification(new Notification(0, userId, message, LocalDateTime.now()));
                ActivityLog.record("Notification delivered to user #" + userId);
            } catch (EMSException e) {
                ActivityLog.record("Notification FAILED for user #" + userId + ": " + e.getMessage());
            }
        });
    }
    /** Block until every queued notification has been delivered. */
    void flush() {
        try { worker.submit(() -> { }).get(5, TimeUnit.SECONDS); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        catch (ExecutionException | TimeoutException e) { ActivityLog.record("Notification flush incomplete: " + e); }
    }
    /** Delivers queued notifications, then stops the worker thread. */
    void close() {
        flush();
        worker.shutdown();
    }
}

class UserService {
    private final DataStore store;
    UserService(DataStore store) { this.store = store; }

    static void requireRole(User actor, Role role) throws AccessDeniedException {
        if (actor == null || actor.getRole() != role) throw new AccessDeniedException("Only " + role + " can perform this action.");
    }

    /** Public sign-up: Admin accounts can only be created by an existing Admin. */
    User selfRegister(String name, String email, String password, Role role, String city) throws EMSException {
        if (role == Role.ADMIN) throw new AccessDeniedException("Admin accounts cannot be self-registered.");
        return createAccount(name, email, password, role, city);
    }
    User createAccount(String name, String email, String password, Role role, String city) throws EMSException {
        Validator.required(name, "Name");
        if (password == null || password.length() < 8 || password.length() > 128)
            throw new ValidationException("Password must be 8 to 128 characters.");
        Validator.maxLength(name, 100, "Name");
        Validator.maxLength(email, 150, "Email");
        Validator.maxLength(city, 100, "City");
        User u = User.create(0, name.trim(), Validator.email(email), Security.hash(password), role);
        u.setCity(city);
        store.addUser(u);
        ActivityLog.record("User created: " + u);
        return u;
    }
    User login(String email, String password) throws EMSException {
        User u = store.findUserByEmail(email == null ? "" : email.trim())
                .orElseThrow(() -> new AuthException("Invalid email or password."));
        if (!Security.verify(password == null ? "" : password, u.getPassword())) throw new AuthException("Invalid email or password.");
        ActivityLog.record("Login: " + u.getEmail());
        return u;
    }
    void updateProfile(User actor, String name, String city, String preferences) throws EMSException {
        Validator.maxLength(name, 100, "Name");
        Validator.maxLength(city, 100, "City");
        Validator.maxLength(preferences, 255, "Preferences");
        if (name != null && !name.isBlank()) actor.setName(name.trim());
        if (city != null && !city.isBlank()) actor.setCity(city.trim());
        if (preferences != null && !preferences.isBlank()) actor.setPreferences(preferences.trim());
        store.updateUser(actor);
        ActivityLog.record("Profile updated: " + actor.getEmail());
    }
}

class AdminService {
    private static final Set<String> NUMERIC_SETTINGS = Set.of("max_tickets_per_purchase", "session_timeout_minutes");
    private static final Set<String> ALL_SETTINGS = Set.of("system_name", "auto_approve_events",
            "max_tickets_per_purchase", "session_timeout_minutes");

    private final DataStore store;
    private final UserService users;
    private final NotificationService notifier;

    AdminService(DataStore store, UserService users, NotificationService notifier) {
        this.store = store; this.users = users; this.notifier = notifier;
    }

    /* ---- user management ---- */
    List<User> listUsers(User actor) throws EMSException { UserService.requireRole(actor, Role.ADMIN); return store.users(); }

    String createUser(User actor, String name, String email, String password, Role role, String city) throws EMSException {
        UserService.requireRole(actor, Role.ADMIN);
        User u = users.createAccount(name, email, password, role, city);
        return "User created successfully: " + u;
    }
    String updateUser(User actor, int id, String name, String email, Role role) throws EMSException {
        UserService.requireRole(actor, Role.ADMIN);
        User old = store.findUser(id).orElseThrow(() -> new NotFoundException("User not found: " + id));
        if (actor.getId() == id && role != null && role != Role.ADMIN) throw new ValidationException("You cannot change your own role.");
        Validator.maxLength(name, 100, "Name");
        Validator.maxLength(email, 150, "Email");
        User updated = User.create(id, name == null || name.isBlank() ? old.getName() : name.trim(),
                email == null || email.isBlank() ? old.getEmail() : Validator.email(email),
                old.getPassword(), role == null ? old.getRole() : role);
        updated.setCity(old.getCity()); updated.setPreferences(old.getPreferences());
        store.updateUser(updated);
        ActivityLog.record("Admin " + actor.getEmail() + " updated user #" + id);
        return "User updated successfully: " + updated;
    }
    String deleteUser(User actor, int id) throws EMSException {
        UserService.requireRole(actor, Role.ADMIN);
        if (actor.getId() == id) throw new ValidationException("You cannot delete your own account.");
        store.deleteUser(id);
        ActivityLog.record("Admin " + actor.getEmail() + " deleted user #" + id);
        return "User #" + id + " deleted successfully.";
    }

    /* ---- event approvals ---- */
    List<Event> pendingEvents(User actor) throws EMSException {
        UserService.requireRole(actor, Role.ADMIN);
        return store.events().stream().filter(e -> e.getStatus() == EventStatus.PENDING).collect(Collectors.toList());
    }
    String decide(User actor, int eventId, boolean approve) throws EMSException {
        UserService.requireRole(actor, Role.ADMIN);
        Event e = store.findEvent(eventId).orElseThrow(() -> new NotFoundException("Event not found: " + eventId));
        e.setStatus(approve ? EventStatus.APPROVED : EventStatus.REJECTED);
        store.updateEvent(e);
        notifier.notifyUser(e.getOrganizerId(), "Your event '" + e.getTitle() + "' was " + e.getStatus() + " by the admin.");
        ActivityLog.record("Event #" + eventId + " " + e.getStatus() + " by " + actor.getEmail());
        return "Event #" + eventId + " status: " + e.getStatus();
    }

    /* ---- system settings ---- */
    Map<String, String> settings(User actor) throws EMSException { UserService.requireRole(actor, Role.ADMIN); return store.settings(); }
    String updateSetting(User actor, String key, String value) throws EMSException {
        UserService.requireRole(actor, Role.ADMIN);
        key = Validator.required(key, "Setting key");
        value = Validator.required(value, "Setting value");
        if (!ALL_SETTINGS.contains(key)) throw new ValidationException("Unknown setting. Valid keys: " + ALL_SETTINGS);
        if (NUMERIC_SETTINGS.contains(key)) {
            try { if (Integer.parseInt(value) <= 0) throw new NumberFormatException(); }
            catch (NumberFormatException e) { throw new ValidationException(key + " must be a positive number."); }
        }
        if (key.equals("auto_approve_events") && !value.equals("true") && !value.equals("false"))
            throw new ValidationException("auto_approve_events must be true or false.");
        store.setSetting(key, value);
        ActivityLog.record("Setting changed: " + key + "=" + value);
        return "Settings updated successfully: " + key + " = " + value;
    }
}

class OrganizerService {
    private final DataStore store;
    private final NotificationService notifier;

    OrganizerService(DataStore store, NotificationService notifier) { this.store = store; this.notifier = notifier; }

    Event createEvent(User actor, String title, String description, LocalDate date, LocalTime time, String venue) throws EMSException {
        UserService.requireRole(actor, Role.ORGANIZER);
        Validator.required(title, "Title"); Validator.required(venue, "Venue");
        checkLengths(title, description, venue);
        if (date.isBefore(LocalDate.now())) throw new ValidationException("Event date cannot be in the past.");
        boolean auto = Boolean.parseBoolean(store.getSetting("auto_approve_events", "false"));
        Event e = store.addEvent(new Event(0, actor.getId(), title.trim(), description == null ? "" : description.trim(),
                date, time, venue.trim(), auto ? EventStatus.APPROVED : EventStatus.PENDING));
        ActivityLog.record("Event created: #" + e.getId() + " by " + actor.getEmail());
        return e;
    }
    private static void checkLengths(String title, String description, String venue) throws ValidationException {
        Validator.maxLength(title, 150, "Title");
        Validator.maxLength(description, 1000, "Description");
        Validator.maxLength(venue, 150, "Venue");
    }
    List<Registration> registrationsFor(User actor, int eventId) throws EMSException {
        owned(actor, eventId);
        return store.registrations().stream().filter(r -> r.eventId() == eventId).collect(Collectors.toList());
    }
    private Event owned(User actor, int eventId) throws EMSException {
        UserService.requireRole(actor, Role.ORGANIZER);
        Event e = store.findEvent(eventId).orElseThrow(() -> new NotFoundException("Event not found: " + eventId));
        if (e.getOrganizerId() != actor.getId()) throw new AccessDeniedException("You do not own event #" + eventId);
        return e;
    }
    /** Blank / null arguments mean "keep current value". */
    String updateEvent(User actor, int eventId, String title, String description, LocalDate date, LocalTime time, String venue) throws EMSException {
        Event e = owned(actor, eventId);
        checkLengths(title, description, venue);
        if (date != null && date.isBefore(LocalDate.now())) throw new ValidationException("Date cannot be in the past.");
        if (title != null && !title.isBlank()) e.setTitle(title.trim());
        if (description != null && !description.isBlank()) e.setDescription(description.trim());
        if (date != null) e.setDate(date);
        if (time != null) e.setTime(time);
        if (venue != null && !venue.isBlank()) e.setVenue(venue.trim());
        if (e.getStatus() == EventStatus.REJECTED) e.setStatus(EventStatus.PENDING);   // re-submit for approval
        store.updateEvent(e);
        sendMessage(actor, eventId, "Event updated: '" + e.getTitle() + "' now on " + e.getDate() + " " + e.getTime() + " at " + e.getVenue());
        return "Event #" + eventId + " updated successfully.";
    }
    String deleteEvent(User actor, int eventId) throws EMSException {
        Event e = owned(actor, eventId);
        sendMessage(actor, eventId, "Event cancelled: '" + e.getTitle() + "'");
        store.deleteEvent(eventId);
        ActivityLog.record("Event deleted: #" + eventId);
        return "Event #" + eventId + " deleted successfully.";
    }
    List<Event> myEvents(User actor) throws EMSException {
        UserService.requireRole(actor, Role.ORGANIZER);
        return store.events().stream().filter(e -> e.getOrganizerId() == actor.getId()).collect(Collectors.toList());
    }
    List<Event> upcoming(User actor) throws EMSException {
        return myEvents(actor).stream().filter(Event::isUpcoming)
                .sorted((a, b) -> a.getDate().compareTo(b.getDate())).collect(Collectors.toList());
    }

    /* ---- tickets ---- */
    Ticket createTicket(User actor, int eventId, double price, int quantity) throws EMSException {
        owned(actor, eventId);
        Validator.positive(price, "Price");
        if (quantity <= 0) throw new ValidationException("Quantity must be greater than zero.");
        Ticket t = store.addTicket(new Ticket(0, eventId, price, quantity, 0));
        ActivityLog.record("Ticket #" + t.getId() + " created for event #" + eventId);
        return t;
    }
    String updateTicket(User actor, int ticketId, double price, int quantity) throws EMSException {
        Ticket t = store.findTicket(ticketId).orElseThrow(() -> new NotFoundException("Ticket not found: " + ticketId));
        owned(actor, t.getEventId());
        Validator.positive(price, "Price");
        if (quantity < t.getSold()) throw new ValidationException("Quantity cannot be lower than tickets already sold (" + t.getSold() + ").");
        store.updateTicket(new Ticket(t.getId(), t.getEventId(), price, quantity, t.getSold()));
        return "Ticket #" + ticketId + " updated successfully.";
    }
    List<Ticket> ticketsFor(User actor, int eventId) throws EMSException { owned(actor, eventId); return store.ticketsForEvent(eventId); }

    /* ---- communication ---- */
    int sendMessage(User actor, int eventId, String message) throws EMSException {
        Event e = owned(actor, eventId);
        Validator.required(message, "Message");
        Validator.maxLength(message, 800, "Message");
        List<Registration> targets = store.registrations().stream().filter(r -> r.eventId() == eventId).toList();
        for (Registration r : targets) notifier.notifyUser(r.attendeeId(), "[" + e.getTitle() + "] " + message.trim());
        ActivityLog.record("Organizer " + actor.getEmail() + " messaged " + targets.size() + " attendee(s) of event #" + eventId);
        return targets.size();
    }
}

/** Payment abstraction (interface) with a mock implementation. */
interface PaymentProcessor {
    String charge(String cardNumber, String expiry, double amount) throws ValidationException;
    void refund(String reference);
}

class MockPaymentProcessor implements PaymentProcessor {
    private static final Pattern EXPIRY = Pattern.compile("^(0[1-9]|1[0-2])/\\d{2}$");
    @Override public String charge(String cardNumber, String expiry, double amount) throws ValidationException {
        String digits = cardNumber == null ? "" : cardNumber.replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{12,19}") || !Validator.luhn(digits)) throw new ValidationException("Invalid card number.");
        if (expiry == null || !EXPIRY.matcher(expiry.trim()).matches()) throw new ValidationException("Expiry must be in MM/YY format.");
        String ref = "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        ActivityLog.record(String.format("Payment %s charged %.2f", ref, amount));
        return ref;
    }
    @Override public void refund(String reference) { ActivityLog.record("Payment " + reference + " refunded"); }
}

class AttendeeService {
    private final DataStore store;
    private final NotificationService notifier;
    private final PaymentProcessor payment;
    private final UserService users;

    AttendeeService(DataStore store, NotificationService notifier, PaymentProcessor payment, UserService users) {
        this.store = store; this.notifier = notifier; this.payment = payment; this.users = users;
    }

    List<Event> browse() throws EMSException {
        return store.events().stream().filter(e -> e.getStatus() == EventStatus.APPROVED && e.isUpcoming())
                .sorted((a, b) -> a.getDate().compareTo(b.getDate())).collect(Collectors.toList());
    }
    List<Ticket> ticketsFor(int eventId) throws EMSException { return store.ticketsForEvent(eventId); }

    private Event approvedEvent(int eventId) throws EMSException {
        Event e = store.findEvent(eventId).orElseThrow(() -> new NotFoundException("Event not found: " + eventId));
        if (e.getStatus() != EventStatus.APPROVED || !e.isUpcoming()) throw new ValidationException("Event is not open for registration.");
        return e;
    }
    String register(User actor, int eventId) throws EMSException {
        UserService.requireRole(actor, Role.ATTENDEE);
        Event e = approvedEvent(eventId);
        store.addRegistration(new Registration(0, eventId, actor.getId(), LocalDateTime.now(), "REGISTERED"));
        notifier.notifyUser(actor.getId(), "You are registered for '" + e.getTitle() + "' on " + e.getDate() + ".");
        ActivityLog.record(actor.getEmail() + " registered for event #" + eventId);
        return "Registration confirmed for '" + e.getTitle() + "'.";
    }
    String subscribe(User actor, int eventId) throws EMSException {
        UserService.requireRole(actor, Role.ATTENDEE);
        Event e = approvedEvent(eventId);
        store.addRegistration(new Registration(0, eventId, actor.getId(), LocalDateTime.now(), "SUBSCRIBED"));
        return "Subscribed to updates for '" + e.getTitle() + "'.";
    }

    /** Charge -> reserve (atomic) -> auto-register. If reservation fails the payment is refunded. */
    Purchase purchaseTicket(User actor, int ticketId, int qty, String card, String expiry) throws EMSException {
        UserService.requireRole(actor, Role.ATTENDEE);
        int max = Integer.parseInt(store.getSetting("max_tickets_per_purchase", "10"));
        if (qty < 1 || qty > max) throw new ValidationException("You can buy between 1 and " + max + " tickets at a time.");
        Ticket t = store.findTicket(ticketId).orElseThrow(() -> new NotFoundException("Ticket not found: " + ticketId));
        Event e = approvedEvent(t.getEventId());
        String ref = payment.charge(card, expiry, t.getPrice() * qty);
        Purchase p;
        try {
            p = store.purchase(ticketId, actor.getId(), qty);
        } catch (EMSException ex) {
            payment.refund(ref);
            throw ex;
        }
        try { store.addRegistration(new Registration(0, e.getId(), actor.getId(), LocalDateTime.now(), "REGISTERED")); }
        catch (ValidationException alreadyRegistered) { /* fine - keep existing registration */ }
        notifier.notifyUser(actor.getId(), String.format("Purchase confirmed: %d x ticket for '%s' (%.2f). Ref %s", qty, e.getTitle(), p.amount(), ref));
        ActivityLog.record(actor.getEmail() + " bought " + qty + " ticket(s) for event #" + e.getId());
        return p;
    }
    List<Purchase> myPurchases(User actor) throws EMSException {
        return store.purchases().stream().filter(p -> p.attendeeId() == actor.getId()).collect(Collectors.toList());
    }
    List<Registration> history(User actor) throws EMSException {
        return store.registrations().stream().filter(r -> r.attendeeId() == actor.getId()).collect(Collectors.toList());
    }
    List<Event> myUpcoming(User actor) throws EMSException {
        List<Event> out = new ArrayList<>();
        for (Registration r : history(actor)) {
            Optional<Event> e = store.findEvent(r.eventId());
            if (e.isPresent() && e.get().isUpcoming()) out.add(e.get());
        }
        return out;
    }
    List<Notification> updates(User actor) throws EMSException { return store.notificationsFor(actor.getId()); }
    String updateProfile(User actor, String name, String city, String prefs) throws EMSException {
        users.updateProfile(actor, name, city, prefs);
        return "Profile updated successfully.";
    }
}

/** Statistics: text tables + ASCII bar charts. */
class StatsService {
    private final DataStore store;
    StatsService(DataStore store) { this.store = store; }

    private static String bar(int value, int max) {
        int len = max == 0 ? 0 : (int) Math.round(30.0 * value / max);
        return "#".repeat(len) + " " + value;
    }

    String systemReport() throws EMSException {
        List<Event> events = store.events();
        List<Purchase> purchases = store.purchases();
        StringBuilder sb = new StringBuilder("=== SYSTEM STATISTICS ===\n");
        sb.append("Users          : ").append(store.users().size()).append('\n');
        sb.append("Events         : ").append(events.size()).append("  (");
        for (EventStatus s : EventStatus.values())
            sb.append(s).append('=').append(events.stream().filter(e -> e.getStatus() == s).count()).append(' ');
        sb.append(")\nRegistrations  : ").append(store.registrations().size()).append('\n');
        sb.append("Tickets sold   : ").append(purchases.stream().mapToInt(Purchase::quantity).sum()).append('\n');
        sb.append(String.format("Revenue        : %.2f%n", purchases.stream().mapToDouble(Purchase::amount).sum()));
        sb.append("\nRegistrations per event\n").append(perEventChart(events));
        return sb.toString();
    }
    private String perEventChart(List<Event> events) throws EMSException {
        List<Registration> regs = store.registrations();
        Map<Event, Integer> counts = new LinkedHashMap<>();
        for (Event e : events) counts.put(e, (int) regs.stream().filter(r -> r.eventId() == e.getId()).count());
        int max = counts.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        StringBuilder sb = new StringBuilder();
        counts.forEach((e, c) -> sb.append(String.format("  %-24.24s %s%n", e.getTitle(), bar(c, max))));
        return sb.toString();
    }

    String organizerReport(User organizer) throws EMSException {
        List<Event> mine = store.events().stream().filter(e -> e.getOrganizerId() == organizer.getId()).toList();
        List<Registration> regs = store.registrations();
        List<Purchase> purchases = store.purchases();
        StringBuilder sb = new StringBuilder("=== MY EVENT STATISTICS ===\n");
        sb.append(String.format("%-26s %6s %8s %10s%n", "Event", "Regs", "Tickets", "Revenue"));
        int maxSold = 0;
        Map<String, Integer> demographics = new TreeMap<>();
        for (Event e : mine) {
            long r = regs.stream().filter(x -> x.eventId() == e.getId()).count();
            int sold = purchases.stream().filter(p -> p.eventId() == e.getId()).mapToInt(Purchase::quantity).sum();
            double rev = purchases.stream().filter(p -> p.eventId() == e.getId()).mapToDouble(Purchase::amount).sum();
            maxSold = Math.max(maxSold, sold);
            sb.append(String.format("%-26.26s %6d %8d %10.2f%n", e.getTitle(), r, sold, rev));
            for (Registration reg : regs) {
                if (reg.eventId() != e.getId()) continue;
                Optional<User> u = store.findUser(reg.attendeeId());
                String city = u.map(User::getCity).filter(c -> !c.isBlank()).orElse("Unknown");
                demographics.merge(city, 1, Integer::sum);
            }
        }
        sb.append("\nTicket sales\n");
        for (Event e : mine) {
            int sold = purchases.stream().filter(p -> p.eventId() == e.getId()).mapToInt(Purchase::quantity).sum();
            sb.append(String.format("  %-24.24s %s%n", e.getTitle(), bar(sold, maxSold)));
        }
        sb.append("\nAttendee demographics (by city)\n");
        int maxCity = demographics.values().stream().mapToInt(Integer::intValue).max().orElse(0);
        demographics.forEach((c, n) -> sb.append(String.format("  %-24.24s %s%n", c, bar(n, maxCity))));
        return sb.toString();
    }
}

/* ========================================================================== */
/*  6. WEB LAYER  (Jakarta Servlets, filters, HttpSession, HTML pages)        */
/* ========================================================================== */

/** Everything the servlets and the console need, wired once by constructor injection. */
final class AppContext implements AutoCloseable {
    final DataStore store;
    final NotificationService notifier;
    final UserService users;
    final AdminService admin;
    final OrganizerService organizer;
    final AttendeeService attendee;
    final StatsService stats;
    final LoginThrottle throttle = new LoginThrottle(5, Duration.ofMinutes(5));

    AppContext(DataStore store) throws EMSException {
        this.store = store;
        Map<String, String> defaults = new LinkedHashMap<>();
        defaults.put("system_name", "Online Event Management System");
        defaults.put("auto_approve_events", "false");
        defaults.put("max_tickets_per_purchase", "10");
        defaults.put("session_timeout_minutes", "30");
        for (var d : defaults.entrySet())
            if (store.getSetting(d.getKey(), null) == null) store.setSetting(d.getKey(), d.getValue());
        notifier = new NotificationService(store);
        users = new UserService(store);
        admin = new AdminService(store, users, notifier);
        organizer = new OrganizerService(store, notifier);
        attendee = new AttendeeService(store, notifier, new MockPaymentProcessor(), users);
        stats = new StatsService(store);
    }

    /** Creates the first administrator if it does not exist yet. */
    User ensureAdmin() throws EMSException {
        Optional<User> existing = store.findUserByEmail("admin@example.com");
        if (existing.isPresent()) return existing.get();
        String password = Config.env("EVENT_ADMIN_PASSWORD", "Admin123!");
        return users.createAccount("System Admin", "admin@example.com", password, Role.ADMIN, "HQ");
    }

    @Override public void close() {
        notifier.close();
        if (store instanceof AutoCloseable c) {
            try { c.close(); } catch (Exception e) { ActivityLog.record("Store close failed: " + e.getMessage()); }
        }
    }
}

/** Locks one email + client address pair for a while after repeated failed logins. */
final class LoginThrottle {
    private record Attempts(int count, Instant last) { }
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();
    private final int limit;
    private final Duration lockFor;

    LoginThrottle(int limit, Duration lockFor) { this.limit = limit; this.lockFor = lockFor; }

    boolean isLocked(String key) {
        Attempts a = attempts.get(key);
        if (a == null) return false;
        if (Instant.now().isAfter(a.last().plus(lockFor))) { attempts.remove(key); return false; }
        return a.count() >= limit;
    }
    void failed(String key) {
        attempts.merge(key, new Attempts(1, Instant.now()), (old, one) -> new Attempts(old.count() + 1, Instant.now()));
    }
    void succeeded(String key) { attempts.remove(key); }
}

/** Small HTML builder. Every piece of user data goes through esc(). */
final class Html {
    private Html() { }

    static String esc(Object value) {
        if (value == null) return "";
        return value.toString().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    static String input(String label, String name, String type, Object value, boolean required) {
        String step = type.equals("number") ? " step=\"any\" min=\"0\"" : "";
        return "<label>" + esc(label) + "<input name=\"" + name + "\" type=\"" + type + "\" value=\"" + esc(value) + "\""
                + step + (required ? " required" : "") + "></label>";
    }

    static String select(String label, String name, Object selected, Object... options) {
        StringBuilder sb = new StringBuilder("<label>" + esc(label) + "<select name=\"" + name + "\">");
        for (Object o : options)
            sb.append("<option").append(o.toString().equals(String.valueOf(selected)) ? " selected" : "")
              .append('>').append(esc(o)).append("</option>");
        return sb.append("</select></label>").toString();
    }

    /** POST form with the CSRF token. hidden = alternating name, value. */
    static String form(HttpServletRequest req, String path, String fields, String button, Object... hidden) {
        StringBuilder sb = new StringBuilder("<form method=\"post\" action=\"" + esc(req.getContextPath() + path) + "\">");
        sb.append("<input type=\"hidden\" name=\"csrf\" value=\"").append(esc(Csrf.token(req.getSession()))).append("\">");
        for (int i = 0; i + 1 < hidden.length; i += 2)
            sb.append("<input type=\"hidden\" name=\"").append(esc(hidden[i])).append("\" value=\"").append(esc(hidden[i + 1])).append("\">");
        return sb.append(fields).append("<button type=\"submit\">").append(esc(button)).append("</button></form>").toString();
    }

    /** Cells are inserted as given: callers must esc() data. */
    static String table(List<String> headers, List<List<String>> rows) {
        if (rows.isEmpty()) return "<p>(none)</p>";
        StringBuilder sb = new StringBuilder("<div class=\"scroll\"><table><tr>");
        for (String h : headers) sb.append("<th>").append(esc(h)).append("</th>");
        sb.append("</tr>");
        for (List<String> row : rows) {
            sb.append("<tr>");
            for (String cell : row) sb.append("<td>").append(cell).append("</td>");
            sb.append("</tr>");
        }
        return sb.append("</table></div>").toString();
    }

    static String page(HttpServletRequest req, User user, String title, String body) {
        String base = esc(req.getContextPath());
        StringBuilder nav = new StringBuilder("<nav>");
        if (user == null) {
            nav.append("<a href=\"" + base + "/login\">Login</a><a href=\"" + base + "/register\">Register</a>");
        } else {
            nav.append("<a href=\"" + base + "/dashboard\">Dashboard</a><a href=\"" + base + "/events\">Events</a>");
            if (user.getRole() == Role.ADMIN)
                nav.append("<a href=\"" + base + "/admin/users\">Users</a><a href=\"" + base + "/admin/events\">Approvals</a>"
                        + "<a href=\"" + base + "/admin/settings\">Settings</a>");
            if (user.getRole() == Role.ORGANIZER) nav.append("<a href=\"" + base + "/organizer/events\">My events</a>");
            if (user.getRole() == Role.ATTENDEE) nav.append("<a href=\"" + base + "/profile\">Profile</a>");
            nav.append("<span>").append(esc(user.getName())).append(" (").append(user.getRole()).append(")</span>");
            nav.append(form(req, "/logout", "", "Logout"));
        }
        nav.append("</nav>");
        return "<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"><title>" + esc(title) + "</title><style>"
                + "body{font-family:system-ui,sans-serif;max-width:960px;margin:0 auto;padding:16px;line-height:1.5;color:#1c2430}"
                + "nav{display:flex;flex-wrap:wrap;gap:12px;align-items:center;border-bottom:1px solid #ccd;padding-bottom:8px}"
                + "nav form{margin:0}form{margin:8px 0;display:flex;flex-wrap:wrap;gap:8px;align-items:end}"
                + "label{display:flex;flex-direction:column;font-size:.85rem}input,select,button{padding:6px;font:inherit}"
                + ".scroll{overflow-x:auto}table{border-collapse:collapse;width:100%}th,td{border:1px solid #ccd;padding:6px;text-align:left;vertical-align:top}"
                + "pre{background:#f3f4f8;padding:12px;overflow-x:auto}.msg{background:#e7f6e7;padding:8px}.err{background:#fde8e8;padding:8px}"
                + "</style></head><body>" + nav + "<h1>" + esc(title) + "</h1>" + body + "</body></html>";
    }
}

/** Synchronizer-token CSRF protection. */
final class Csrf {
    static final String ATTRIBUTE = "csrfToken";
    private static final SecureRandom RANDOM = new SecureRandom();
    private Csrf() { }

    static String token(HttpSession session) {
        synchronized (session) {
            String token = (String) session.getAttribute(ATTRIBUTE);
            if (token == null) {
                byte[] bytes = new byte[32];
                RANDOM.nextBytes(bytes);
                token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
                session.setAttribute(ATTRIBUTE, token);
            }
            return token;
        }
    }

    static boolean matches(HttpSession session, String submitted) {
        if (session == null || submitted == null) return false;
        String expected = (String) session.getAttribute(ATTRIBUTE);
        return expected != null && MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                submitted.getBytes(StandardCharsets.UTF_8));
    }
}

/** Sets UTF-8 and security headers, then rejects any POST without a valid CSRF token. */
class SecurityFilter implements Filter {
    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        req.setCharacterEncoding("UTF-8");
        res.setHeader("Content-Security-Policy",
                "default-src 'none'; style-src 'unsafe-inline'; form-action 'self'; frame-ancestors 'none'; base-uri 'none'");
        res.setHeader("X-Content-Type-Options", "nosniff");
        res.setHeader("X-Frame-Options", "DENY");
        res.setHeader("Referrer-Policy", "same-origin");
        res.setHeader("Cache-Control", "no-store");
        if (req.getMethod().equals("POST") && !Csrf.matches(req.getSession(false), req.getParameter("csrf"))) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token. Reload the page and try again.");
            return;
        }
        chain.doFilter(request, response);
    }
}

/** Requires a signed-in user and enforces the role for each restricted path. */
class AuthFilter implements Filter {
    private final AppContext app;
    AuthFilter(AppContext app) { this.app = app; }

    @Override public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        String path = req.getServletPath() + (req.getPathInfo() == null ? "" : req.getPathInfo());
        if (path.isEmpty() || path.equals("/") || path.equals("/login") || path.equals("/register")) {
            chain.doFilter(request, response);
            return;
        }
        HttpSession session = req.getSession(false);
        Object id = session == null ? null : session.getAttribute("userId");
        User user = null;
        if (id instanceof Integer userId) {
            try { user = app.store.findUser(userId).orElse(null); }       // role is re-read on every request
            catch (EMSException e) { throw new ServletException("Cannot load the signed-in user", e); }
        }
        if (user == null) {
            if (session != null && id != null) session.invalidate();      // account was deleted
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        Role needed = path.startsWith("/admin/") ? Role.ADMIN
                : path.startsWith("/organizer/") ? Role.ORGANIZER
                : (path.equals("/profile") || path.startsWith("/attendee/")) ? Role.ATTENDEE : null;
        if (needed != null && user.getRole() != needed) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN, "You are not allowed to open this page.");
            return;
        }
        req.setAttribute("user", user);
        chain.doFilter(request, response);
    }
}

/** Base servlet: shared rendering, error mapping and Post/Redirect/Get. */
abstract class PageServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    protected final transient AppContext app;
    protected PageServlet(AppContext app) { this.app = app; }

    protected abstract String title();

    /** HTML body of the page (GET, and re-display after a failed POST). */
    protected String view(HttpServletRequest req, User user) throws EMSException {
        throw new NotFoundException("Nothing to show here.");
    }
    /** Performs a POST action and returns the path to redirect to. */
    protected String submit(HttpServletRequest req, HttpServletResponse res, User user) throws EMSException {
        throw new NotFoundException("This page does not accept submissions.");
    }

    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        render(req, res, 200, null);
    }

    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        try {
            String next = submit(req, res, (User) req.getAttribute("user"));
            res.sendRedirect(req.getContextPath() + next);
        } catch (EMSException e) {
            render(req, res, statusOf(e), safeMessage(e));
        } catch (DateTimeParseException e) {
            render(req, res, 400, "Invalid date or time.");
        } catch (IllegalArgumentException e) {
            render(req, res, 400, "Invalid value submitted.");
        }
    }

    private static int statusOf(EMSException e) {
        if (e instanceof AuthException) return 401;
        if (e instanceof AccessDeniedException) return 403;
        if (e instanceof NotFoundException) return 404;
        if (e instanceof SoldOutException) return 409;
        return e.getCause() == null ? 400 : 500;
    }
    private String safeMessage(EMSException e) {
        if (e.getCause() == null) return e.getMessage();
        log("Request failed", e);                       // database details stay in the server log
        return "The request could not be completed. Please try again.";
    }

    private void render(HttpServletRequest req, HttpServletResponse res, int status, String error) throws IOException {
        User user = (User) req.getAttribute("user");
        HttpSession session = req.getSession();
        StringBuilder body = new StringBuilder();
        Object flash = session.getAttribute("flash");
        if (flash != null) { body.append("<p class=\"msg\">").append(Html.esc(flash)).append("</p>"); session.removeAttribute("flash"); }
        if (error != null) body.append("<p class=\"err\">").append(Html.esc(error)).append("</p>");
        try {
            body.append(view(req, user));
        } catch (EMSException e) {
            if (error == null) { status = statusOf(e); body.append("<p class=\"err\">").append(Html.esc(safeMessage(e))).append("</p>"); }
        }
        res.setStatus(status);
        res.setContentType("text/html; charset=UTF-8");
        res.getWriter().write(Html.page(req, user, title(), body.toString()));
    }

    protected static void flash(HttpServletRequest req, String message) { req.getSession().setAttribute("flash", message); }

    protected static String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v == null ? "" : v.trim();
    }
    protected static int intParam(HttpServletRequest req, String name) throws ValidationException {
        try { return Integer.parseInt(param(req, name)); }
        catch (NumberFormatException e) { throw new ValidationException("'" + name + "' must be a whole number."); }
    }
    protected static double doubleParam(HttpServletRequest req, String name) throws ValidationException {
        try { return Double.parseDouble(param(req, name)); }
        catch (NumberFormatException e) { throw new ValidationException("'" + name + "' must be a number."); }
    }
}

class HomeServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    @Override protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession session = req.getSession(false);
        boolean signedIn = session != null && session.getAttribute("userId") != null;
        res.sendRedirect(req.getContextPath() + (signedIn ? "/dashboard" : "/login"));
    }
}

class LoginServlet extends PageServlet {
    private static final long serialVersionUID = 1L;
    LoginServlet(AppContext app) { super(app); }
    @Override protected String title() { return "Login"; }

    @Override protected String view(HttpServletRequest req, User user) {
        return Html.form(req, "/login", Html.input("Email", "email", "email", "", true)
                + Html.input("Password", "password", "password", "", true), "Sign in");
    }

    @Override protected String submit(HttpServletRequest req, HttpServletResponse res, User ignored) throws EMSException {
        String email = param(req, "email").toLowerCase(Locale.ROOT);
        String key = email + "|" + req.getRemoteAddr();
        if (app.throttle.isLocked(key)) throw new AuthException("Too many failed attempts. Try again in a few minutes.");
        User user;
        try {
            user = app.users.login(email, req.getParameter("password"));
        } catch (AuthException e) {
            app.throttle.failed(key);
            throw e;
        }
        app.throttle.succeeded(key);
        HttpSession old = req.getSession(false);
        if (old != null) old.invalidate();                      // prevents session fixation
        HttpSession session = req.getSession(true);
        session.setAttribute("userId", user.getId());
        long minutes = Long.parseLong(app.store.getSetting("session_timeout_minutes", "30"));
        session.setMaxInactiveInterval((int) Math.min(minutes, 1440) * 60);
        return "/dashboard";
    }
}

class RegisterServlet extends PageServlet {
    private static final long serialVersionUID = 1L;
    RegisterServlet(AppContext app) { super(app); }
    @Override protected String title() { return "Create account"; }

    @Override protected String view(HttpServletRequest req, User user) {
        return Html.form(req, "/register", Html.input("Name", "name", "text", "", true)
                + Html.input("Email", "email", "email", "", true)
                + Html.input("Password (8+ characters)", "password", "password", "", true)
                + Html.input("City", "city", "text", "", false)
                + Html.select("Role", "role", "ATTENDEE", Role.ATTENDEE, Role.ORGANIZER), "Register");
    }

    @Override protected String submit(HttpServletRequest req, HttpServletResponse res, User ignored) throws EMSException {
        app.users.selfRegister(param(req, "name"), param(req, "email"), req.getParameter("password"),
                Role.valueOf(param(req, "role")), param(req, "city"));
        flash(req, "Account created. You can now sign in.");
        return "/login";
    }
}

class LogoutServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    @Override protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) session.invalidate();
        res.sendRedirect(req.getContextPath() + "/login");
    }
}

class DashboardServlet extends PageServlet {
    private static final long serialVersionUID = 1L;
    DashboardServlet(AppContext app) { super(app); }
    @Override protected String title() { return "Dashboard"; }

    @Override protected String view(HttpServletRequest req, User user) throws EMSException {
        StringBuilder sb = new StringBuilder("<h2>" + Html.esc(user.dashboardTitle()) + "</h2>");
        switch (user.getRole()) {
            case ADMIN -> {
                sb.append("<p>Pending approvals: ").append(app.admin.pendingEvents(user).size()).append("</p>");
                sb.append("<pre>").append(Html.esc(app.stats.systemReport())).append("</pre>");
                sb.append("<h2>Recent activity</h2><pre>").append(Html.esc(String.join("\n", ActivityLog.recent(15)))).append("</pre>");
            }
            case ORGANIZER -> {
                sb.append("<pre>").append(Html.esc(app.stats.organizerReport(user))).append("</pre>");
                sb.append(notifications(app.store.notificationsFor(user.getId())));
            }
            case ATTENDEE -> {
                List<List<String>> history = new ArrayList<>();
                for (Registration r : app.attendee.history(user))
                    history.add(List.of(Html.esc(eventTitle(r.eventId())), Html.esc(r.status()), Html.esc(r.registeredAt().toLocalDate())));
                sb.append("<h2>Registration history</h2>").append(Html.table(List.of("Event", "Status", "Date"), history));
                List<List<String>> bought = new ArrayList<>();
                for (Purchase p : app.attendee.myPurchases(user))
                    bought.add(List.of(Html.esc(eventTitle(p.eventId())), String.valueOf(p.quantity()),
                            String.format("%.2f", p.amount()), Html.esc(p.purchasedAt().toLocalDate())));
                sb.append("<h2>Ticket purchases</h2>").append(Html.table(List.of("Event", "Qty", "Amount", "Date"), bought));
                List<List<String>> upcoming = new ArrayList<>();
                for (Event e : app.attendee.myUpcoming(user))
                    upcoming.add(List.of(Html.esc(e.getTitle()), Html.esc(e.getDate() + " " + e.getTime()), Html.esc(e.getVenue())));
                sb.append("<h2>My upcoming events</h2>").append(Html.table(List.of("Event", "When", "Venue"), upcoming));
                sb.append(notifications(app.attendee.updates(user)));
            }
        }
        return sb.toString();
    }

    private String eventTitle(int id) throws EMSException {
        return app.store.findEvent(id).map(Event::getTitle).orElse("(deleted event)");
    }
    private static String notifications(List<Notification> list) {
        List<List<String>> rows = new ArrayList<>();
        for (Notification n : list) rows.add(List.of(Html.esc(n.createdAt().toLocalDate()), Html.esc(n.message())));
        return "<h2>Notifications</h2>" + Html.table(List.of("Date", "Message"), rows);
    }
}

/** Browse approved events. Attendees also register, subscribe and buy tickets here. */
class EventServlet extends PageServlet {
    private static final long serialVersionUID = 1L;
    EventServlet(AppContext app) { super(app); }
    @Override protected String title() { return "Upcoming events"; }

    @Override protected String view(HttpServletRequest req, User user) throws EMSException {
        List<Event> list = app.attendee.browse();
        if (list.isEmpty()) return "<p>No upcoming events.</p>";
        boolean attendee = user.getRole() == Role.ATTENDEE;
        StringBuilder sb = new StringBuilder();
        if (attendee) sb.append("<p>Payments are simulated. Never enter a real card. Test card: 4111 1111 1111 1111, expiry 12/30.</p>");
        for (Event e : list) {
            sb.append("<h2>").append(Html.esc(e.getTitle())).append("</h2><p>")
              .append(Html.esc(e.getDate() + " " + e.getTime() + " at " + e.getVenue())).append("<br>")
              .append(Html.esc(e.getDescription())).append("</p>");
            if (attendee) {
                sb.append(Html.form(req, "/attendee/action", "", "Register", "action", "register", "eventId", e.getId()));
                sb.append(Html.form(req, "/attendee/action", "", "Subscribe to updates", "action", "subscribe", "eventId", e.getId()));
            }
            for (Ticket t : app.attendee.ticketsFor(e.getId())) {
                sb.append("<p>").append(String.format("Ticket #%d: price %.2f, %d available", t.getId(), t.getPrice(), t.available())).append("</p>");
                if (attendee && t.available() > 0)
                    sb.append(Html.form(req, "/attendee/action", Html.input("Quantity", "qty", "number", 1, true)
                            + Html.input("Test card number", "card", "text", "", true)
                            + Html.input("Expiry MM/YY", "expiry", "text", "", true), "Buy", "action", "buy", "ticketId", t.getId()));
            }
        }
        return sb.toString();
    }
}

class AttendeeActionServlet extends EventServlet {
    private static final long serialVersionUID = 1L;
    AttendeeActionServlet(AppContext app) { super(app); }

    @Override protected String submit(HttpServletRequest req, HttpServletResponse res, User user) throws EMSException {
        switch (param(req, "action")) {
            case "register" -> flash(req, app.attendee.register(user, intParam(req, "eventId")));
            case "subscribe" -> flash(req, app.attendee.subscribe(user, intParam(req, "eventId")));
            case "buy" -> {
                Purchase p = app.attendee.purchaseTicket(user, intParam(req, "ticketId"), intParam(req, "qty"),
                        param(req, "card"), param(req, "expiry"));
                flash(req, String.format("Purchase confirmed. Purchase #%d, amount %.2f", p.id(), p.amount()));
            }
            default -> throw new ValidationException("Unknown action.");
        }
        return "/events";
    }
}

class ProfileServlet extends PageServlet {
    private static final long serialVersionUID = 1L;
    ProfileServlet(AppContext app) { super(app); }
    @Override protected String title() { return "My profile"; }

    @Override protected String view(HttpServletRequest req, User user) {
        return Html.form(req, "/profile", Html.input("Name", "name", "text", user.getName(), true)
                + Html.input("City", "city", "text", user.getCity(), false)
                + Html.input("Preferences", "preferences", "text", user.getPreferences(), false), "Save");
    }
    @Override protected String submit(HttpServletRequest req, HttpServletResponse res, User user) throws EMSException {
        flash(req, app.attendee.updateProfile(user, param(req, "name"), param(req, "city"), param(req, "preferences")));
        return "/profile";
    }
}

class OrganizerServlet extends PageServlet {
    private static final long serialVersionUID = 1L;
    OrganizerServlet(AppContext app) { super(app); }
    @Override protected String title() { return "My events"; }

    private static String eventFields(Event e) {
        return Html.input("Title", "title", "text", e == null ? "" : e.getTitle(), true)
                + Html.input("Description", "description", "text", e == null ? "" : e.getDescription(), false)
                + Html.input("Date", "date", "date", e == null ? "" : e.getDate(), true)
                + Html.input("Time", "time", "time", e == null ? "" : e.getTime(), true)
                + Html.input("Venue", "venue", "text", e == null ? "" : e.getVenue(), true);
    }

    @Override protected String view(HttpServletRequest req, User user) throws EMSException {
        String path = "/organizer/events";
        StringBuilder sb = new StringBuilder("<h2>Create event</h2>")
                .append(Html.form(req, path, eventFields(null), "Create", "action", "create"));
        for (Event e : app.organizer.myEvents(user)) {
            sb.append("<h2>#").append(e.getId()).append(' ').append(Html.esc(e.getTitle())).append(" [").append(e.getStatus()).append("]</h2>");
            sb.append(Html.form(req, path, eventFields(e), "Update", "action", "update", "eventId", e.getId()));
            sb.append(Html.form(req, path, "", "Delete event", "action", "delete", "eventId", e.getId()));
            for (Ticket t : app.organizer.ticketsFor(user, e.getId())) {
                sb.append("<p>Ticket #").append(t.getId()).append(": ").append(t.getSold()).append(" sold of ").append(t.getQuantity()).append("</p>");
                sb.append(Html.form(req, path, Html.input("Price", "price", "number", t.getPrice(), true)
                        + Html.input("Quantity", "quantity", "number", t.getQuantity(), true),
                        "Update ticket", "action", "updateTicket", "ticketId", t.getId()));
            }
            sb.append(Html.form(req, path, Html.input("Price", "price", "number", "", true)
                    + Html.input("Quantity", "quantity", "number", "", true), "Add ticket", "action", "addTicket", "eventId", e.getId()));
            sb.append(Html.form(req, path, Html.input("Message to attendees", "message", "text", "", true),
                    "Send", "action", "message", "eventId", e.getId()));
            List<List<String>> rows = new ArrayList<>();
            for (Registration r : app.organizer.registrationsFor(user, e.getId())) {
                Optional<User> who = app.store.findUser(r.attendeeId());
                rows.add(List.of(Html.esc(who.map(User::getName).orElse("?")), Html.esc(who.map(User::getEmail).orElse("?")), Html.esc(r.status())));
            }
            sb.append("<h3>Registrations</h3>").append(Html.table(List.of("Name", "Email", "Status"), rows));
        }
        return sb.toString();
    }

    @Override protected String submit(HttpServletRequest req, HttpServletResponse res, User user) throws EMSException {
        switch (param(req, "action")) {
            case "create" -> {
                Event e = app.organizer.createEvent(user, param(req, "title"), param(req, "description"),
                        LocalDate.parse(param(req, "date")), LocalTime.parse(param(req, "time")), param(req, "venue"));
                flash(req, "Event created (" + e.getStatus() + ").");
            }
            case "update" -> flash(req, app.organizer.updateEvent(user, intParam(req, "eventId"), param(req, "title"),
                    param(req, "description"), LocalDate.parse(param(req, "date")), LocalTime.parse(param(req, "time")), param(req, "venue")));
            case "delete" -> flash(req, app.organizer.deleteEvent(user, intParam(req, "eventId")));
            case "addTicket" -> {
                app.organizer.createTicket(user, intParam(req, "eventId"), doubleParam(req, "price"), intParam(req, "quantity"));
                flash(req, "Ticket created.");
            }
            case "updateTicket" -> flash(req, app.organizer.updateTicket(user, intParam(req, "ticketId"),
                    doubleParam(req, "price"), intParam(req, "quantity")));
            case "message" -> flash(req, "Message sent to "
                    + app.organizer.sendMessage(user, intParam(req, "eventId"), param(req, "message")) + " attendee(s).");
            default -> throw new ValidationException("Unknown action.");
        }
        return "/organizer/events";
    }
}

class AdminUserServlet extends PageServlet {
    private static final long serialVersionUID = 1L;
    AdminUserServlet(AppContext app) { super(app); }
    @Override protected String title() { return "User management"; }

    @Override protected String view(HttpServletRequest req, User user) throws EMSException {
        String path = "/admin/users";
        Object[] roles = Role.values();
        StringBuilder sb = new StringBuilder("<h2>Create user</h2>").append(Html.form(req, path,
                Html.input("Name", "name", "text", "", true) + Html.input("Email", "email", "email", "", true)
                        + Html.input("Password", "password", "password", "", true) + Html.input("City", "city", "text", "", false)
                        + Html.select("Role", "role", "ATTENDEE", roles), "Create", "action", "create"));
        sb.append("<h2>Existing users</h2>");
        for (User u : app.admin.listUsers(user)) {
            sb.append(Html.form(req, path, "<strong>#" + u.getId() + "</strong>" + Html.input("Name", "name", "text", u.getName(), true)
                    + Html.input("Email", "email", "email", u.getEmail(), true) + Html.select("Role", "role", u.getRole(), roles),
                    "Save", "action", "update", "id", u.getId()));
            if (u.getId() != user.getId())
                sb.append(Html.form(req, path, "", "Delete #" + u.getId(), "action", "delete", "id", u.getId()));
        }
        return sb.toString();
    }

    @Override protected String submit(HttpServletRequest req, HttpServletResponse res, User user) throws EMSException {
        switch (param(req, "action")) {
            case "create" -> flash(req, app.admin.createUser(user, param(req, "name"), param(req, "email"),
                    req.getParameter("password"), Role.valueOf(param(req, "role")), param(req, "city")));
            case "update" -> flash(req, app.admin.updateUser(user, intParam(req, "id"), param(req, "name"),
                    param(req, "email"), Role.valueOf(param(req, "role"))));
            case "delete" -> flash(req, app.admin.deleteUser(user, intParam(req, "id")));
            default -> throw new ValidationException("Unknown action.");
        }
        return "/admin/users";
    }
}

class AdminEventServlet extends PageServlet {
    private static final long serialVersionUID = 1L;
    AdminEventServlet(AppContext app) { super(app); }
    @Override protected String title() { return "Event approvals"; }

    @Override protected String view(HttpServletRequest req, User user) throws EMSException {
        List<Event> pending = app.admin.pendingEvents(user);
        if (pending.isEmpty()) return "<p>No events are waiting for approval.</p>";
        StringBuilder sb = new StringBuilder();
        for (Event e : pending) {
            sb.append("<h2>#").append(e.getId()).append(' ').append(Html.esc(e.getTitle())).append("</h2><p>")
              .append(Html.esc(e.getDate() + " " + e.getTime() + " at " + e.getVenue())).append("<br>")
              .append(Html.esc(e.getDescription())).append("</p>");
            sb.append(Html.form(req, "/admin/events", "", "Approve", "action", "approve", "eventId", e.getId()));
            sb.append(Html.form(req, "/admin/events", "", "Reject", "action", "reject", "eventId", e.getId()));
        }
        return sb.toString();
    }

    @Override protected String submit(HttpServletRequest req, HttpServletResponse res, User user) throws EMSException {
        String action = param(req, "action");
        if (!action.equals("approve") && !action.equals("reject")) throw new ValidationException("Unknown action.");
        flash(req, app.admin.decide(user, intParam(req, "eventId"), action.equals("approve")));
        return "/admin/events";
    }
}

class AdminSettingsServlet extends PageServlet {
    private static final long serialVersionUID = 1L;
    AdminSettingsServlet(AppContext app) { super(app); }
    @Override protected String title() { return "System settings"; }

    @Override protected String view(HttpServletRequest req, User user) throws EMSException {
        StringBuilder sb = new StringBuilder();
        for (var s : app.admin.settings(user).entrySet())
            sb.append(Html.form(req, "/admin/settings", Html.input(s.getKey(), "value", "text", s.getValue(), true),
                    "Save", "key", s.getKey()));
        return sb.toString();
    }
    @Override protected String submit(HttpServletRequest req, HttpServletResponse res, User user) throws EMSException {
        flash(req, app.admin.updateSetting(user, param(req, "key"), param(req, "value")));
        return "/admin/settings";
    }
}

/* ========================================================================== */
/*  7. CONSOLE UI                                                             */
/* ========================================================================== */

class ConsoleApp {
    @FunctionalInterface private interface Action { void run() throws Exception; }

    private final Scanner in = new Scanner(System.in);
    private final DataStore store;
    private final UserService users;
    private final AdminService admin;
    private final OrganizerService organizer;
    private final AttendeeService attendee;
    private final StatsService stats;
    private final NotificationService notifier;

    ConsoleApp(DataStore store, UserService users, AdminService admin, OrganizerService organizer,
               AttendeeService attendee, StatsService stats, NotificationService notifier) {
        this.store = store; this.users = users; this.admin = admin; this.organizer = organizer;
        this.attendee = attendee; this.stats = stats; this.notifier = notifier;
    }

    /* ---------- helpers ---------- */
    private String ask(String prompt) { System.out.print(prompt + ": "); return in.nextLine().trim(); }
    private int askInt(String prompt) { return Integer.parseInt(ask(prompt)); }
    private void say(String s) { System.out.println(s); }
    private void title(String s) { say("\n==== " + s + " ===="); }
    private void attempt(Action a) {
        try { a.run(); }
        catch (EMSException e) { say("  [!] " + e.getMessage()); }
        catch (DateTimeParseException e) { say("  [!] Invalid date/time. Use yyyy-MM-dd and HH:mm."); }
        catch (NumberFormatException e) { say("  [!] Please enter a valid number."); }
        catch (IllegalArgumentException e) { say("  [!] Invalid value: " + e.getMessage()); }
        catch (NoSuchElementException e) { throw e; }       // input closed -> propagate
        catch (Exception e) { say("  [!] Unexpected error: " + e); }
    }
    private void printEvents(List<Event> list) {
        if (list.isEmpty()) { say("  (none)"); return; }
        list.forEach(e -> say("  " + e));
    }
    private void pause() { ask("\nPress Enter to continue"); }

    /* ---------- main loop ---------- */
    void run() {
        say("""
                +--------------------------------------------------+
                |        ONLINE EVENT MANAGEMENT SYSTEM            |
                +--------------------------------------------------+""");
        try {
            while (true) {
                title("MAIN MENU");
                say("1. Login\n2. Register (Organizer / Attendee)\n3. Exit");
                String c = ask("Choose");
                if (c.equals("3")) { say("Goodbye!"); return; }
                if (c.equals("1")) attempt(this::login);
                else if (c.equals("2")) attempt(this::register);
                else say("  [!] Invalid choice.");
            }
        } catch (NoSuchElementException endOfInput) {
            say("\nInput closed. Goodbye!");
        }
    }

    private void register() throws Exception {
        title("REGISTER");
        String name = ask("Name"), email = ask("Email"), pass = ask("Password (min 8 chars)"), city = ask("City");
        Role role = ask("Role (1=Organizer, 2=Attendee)").equals("1") ? Role.ORGANIZER : Role.ATTENDEE;
        User u = users.selfRegister(name, email, pass, role, city);
        say("  Registration successful! You can now log in as " + u.getEmail());
    }

    private void login() throws Exception {
        title("LOGIN");
        User u = users.login(ask("Email"), ask("Password"));
        say("  Welcome, " + u.getName() + "!");
        switch (u.getRole()) {
            case ADMIN -> adminDashboard(u);
            case ORGANIZER -> organizerDashboard(u);
            case ATTENDEE -> attendeeDashboard(u);
        }
    }

    /* ---------- ADMIN ---------- */
    private void adminDashboard(User u) {
        while (true) {
            title(u.dashboardTitle());
            say("1. User Management\n2. Event Approvals\n3. System Settings\n4. Event Statistics\n5. System Activity Monitoring\n0. Logout");
            switch (ask("Choose")) {
                case "1" -> attempt(() -> adminUsers(u));
                case "2" -> attempt(() -> adminApprovals(u));
                case "3" -> attempt(() -> adminSettings(u));
                case "4" -> attempt(() -> say(stats.systemReport()));
                case "5" -> attempt(() -> ActivityLog.recent(15).forEach(this::say));
                case "0" -> { return; }
                default -> say("  [!] Invalid choice.");
            }
        }
    }
    private void adminUsers(User u) throws Exception {
        title("USER MANAGEMENT");
        say(String.format("  %-4s %-20s %-28s %-10s %s", "ID", "Name", "Email", "Role", "City"));
        for (User x : admin.listUsers(u)) say(String.format("  %-4d %-20s %-28s %-10s %s", x.getId(), x.getName(), x.getEmail(), x.getRole(), x.getCity()));
        say("\n1. Create user  2. Edit user  3. Delete user  0. Back");
        switch (ask("Choose")) {
            case "1" -> say("  " + admin.createUser(u, ask("Name"), ask("Email"), ask("Password"),
                    Role.valueOf(ask("Role (ADMIN/ORGANIZER/ATTENDEE)").toUpperCase()), ask("City")));
            case "2" -> {
                int id = askInt("User ID");
                String name = ask("New name (blank = keep)"), email = ask("New email (blank = keep)"), r = ask("New role (blank = keep)");
                say("  " + admin.updateUser(u, id, name, email, r.isBlank() ? null : Role.valueOf(r.toUpperCase())));
            }
            case "3" -> say("  " + admin.deleteUser(u, askInt("User ID")));
            default -> { }
        }
    }
    private void adminApprovals(User u) throws Exception {
        title("EVENT APPROVALS");
        List<Event> pending = admin.pendingEvents(u);
        printEvents(pending);
        if (pending.isEmpty()) return;
        say("1. Approve  2. Reject  0. Back");
        String c = ask("Choose");
        if (c.equals("1") || c.equals("2")) say("  " + admin.decide(u, askInt("Event ID"), c.equals("1")));
    }
    private void adminSettings(User u) throws Exception {
        title("SYSTEM SETTINGS");
        admin.settings(u).forEach((k, v) -> say("  " + k + " = " + v));
        if (ask("Change a setting? (y/n)").equalsIgnoreCase("y")) say("  " + admin.updateSetting(u, ask("Key"), ask("New value")));
    }

    /* ---------- ORGANIZER ---------- */
    private void organizerDashboard(User u) {
        attempt(() -> { notifier.flush(); say("  You have " + store.notificationsFor(u.getId()).size() + " notification(s)."); });
        while (true) {
            title(u.dashboardTitle());
            say("1. Event Management\n2. Ticket Management\n3. Attendee Communication\n4. Event Statistics\n5. Upcoming Events\n6. My Notifications\n0. Logout");
            switch (ask("Choose")) {
                case "1" -> attempt(() -> organizerEvents(u));
                case "2" -> attempt(() -> organizerTickets(u));
                case "3" -> attempt(() -> say("  Message delivered to " + organizer.sendMessage(u, askInt("Event ID"), ask("Message")) + " attendee(s)."));
                case "4" -> attempt(() -> say(stats.organizerReport(u)));
                case "5" -> attempt(() -> printEvents(organizer.upcoming(u)));
                case "6" -> attempt(() -> { notifier.flush(); store.notificationsFor(u.getId()).forEach(n -> say("  " + n.createdAt().toLocalDate() + " " + n.message())); });
                case "0" -> { return; }
                default -> say("  [!] Invalid choice.");
            }
        }
    }
    private void organizerEvents(User u) throws Exception {
        title("EVENT MANAGEMENT");
        printEvents(organizer.myEvents(u));
        say("\n1. Create  2. Update  3. Delete  0. Back");
        switch (ask("Choose")) {
            case "1" -> {
                Event e = organizer.createEvent(u, ask("Title"), ask("Description"), LocalDate.parse(ask("Date (yyyy-MM-dd)")),
                        LocalTime.parse(ask("Time (HH:mm)")), ask("Venue"));
                say("  Event created successfully (" + e.getStatus() + "): " + e);
            }
            case "2" -> {
                int id = askInt("Event ID");
                String t = ask("Title (blank = keep)"), d = ask("Description (blank = keep)"), dt = ask("Date yyyy-MM-dd (blank = keep)"),
                        tm = ask("Time HH:mm (blank = keep)"), v = ask("Venue (blank = keep)");
                say("  " + organizer.updateEvent(u, id, t, d, dt.isBlank() ? null : LocalDate.parse(dt), tm.isBlank() ? null : LocalTime.parse(tm), v));
            }
            case "3" -> say("  " + organizer.deleteEvent(u, askInt("Event ID")));
            default -> { }
        }
    }
    private void organizerTickets(User u) throws Exception {
        title("TICKET MANAGEMENT");
        for (Event e : organizer.myEvents(u)) {
            say("  " + e);
            for (Ticket t : organizer.ticketsFor(u, e.getId())) say("      " + t);
        }
        say("\n1. Create ticket  2. Update ticket  0. Back");
        switch (ask("Choose")) {
            case "1" -> say("  Ticket created successfully: " + organizer.createTicket(u, askInt("Event ID"),
                    Double.parseDouble(ask("Price")), askInt("Quantity")));
            case "2" -> say("  " + organizer.updateTicket(u, askInt("Ticket ID"), Double.parseDouble(ask("New price")), askInt("New quantity")));
            default -> { }
        }
    }

    /* ---------- ATTENDEE ---------- */
    private void attendeeDashboard(User u) {
        attempt(() -> { notifier.flush(); say("  You have " + attendee.updates(u).size() + " update(s)."); });
        while (true) {
            title(u.dashboardTitle());
            say("1. Browse / Register for Events\n2. Purchase Tickets\n3. Ticket Purchases\n4. Event Updates\n5. Upcoming Events\n6. Registration History\n7. Profile Management\n0. Logout");
            switch (ask("Choose")) {
                case "1" -> attempt(() -> attendeeBrowse(u));
                case "2" -> attempt(() -> attendeePurchase(u));
                case "3" -> attempt(() -> {
                    title("MY TICKET PURCHASES");
                    List<Purchase> list = attendee.myPurchases(u);
                    if (list.isEmpty()) say("  (none)");
                    for (Purchase p : list) say(String.format("  Purchase #%d | %s | qty %d | %.2f | %s", p.id(),
                            store.findEvent(p.eventId()).map(Event::getTitle).orElse("(deleted event)"), p.quantity(), p.amount(), p.purchasedAt().toLocalDate()));
                });
                case "4" -> attempt(() -> {
                    notifier.flush();
                    title("EVENT UPDATES");
                    List<Notification> list = attendee.updates(u);
                    if (list.isEmpty()) say("  (no updates)");
                    list.forEach(n -> say("  " + n.createdAt().toLocalDate() + " | " + n.message()));
                });
                case "5" -> attempt(() -> { title("MY UPCOMING EVENTS"); printEvents(attendee.myUpcoming(u)); });
                case "6" -> attempt(() -> {
                    title("REGISTRATION HISTORY");
                    List<Registration> list = attendee.history(u);
                    if (list.isEmpty()) say("  (none)");
                    for (Registration r : list) say(String.format("  %s | %-28s | %s", r.registeredAt().toLocalDate(),
                            store.findEvent(r.eventId()).map(Event::getTitle).orElse("(deleted event)"), r.status()));
                });
                case "7" -> attempt(() -> {
                    title("PROFILE");
                    say("  Name: " + u.getName() + " | Email: " + u.getEmail() + " | City: " + u.getCity() + " | Preferences: " + u.getPreferences());
                    say("  " + attendee.updateProfile(u, ask("New name (blank = keep)"), ask("New city (blank = keep)"), ask("Preferences e.g. music,tech (blank = keep)")));
                });
                case "0" -> { return; }
                default -> say("  [!] Invalid choice.");
            }
        }
    }
    private void attendeeBrowse(User u) throws Exception {
        title("UPCOMING APPROVED EVENTS");
        List<Event> list = attendee.browse();
        for (Event e : list) {
            say("  " + e);
            for (Ticket t : attendee.ticketsFor(e.getId())) say("      " + t);
        }
        if (list.isEmpty()) { say("  (none)"); return; }
        say("\n1. Register  2. Subscribe to updates only  0. Back");
        switch (ask("Choose")) {
            case "1" -> say("  " + attendee.register(u, askInt("Event ID")));
            case "2" -> say("  " + attendee.subscribe(u, askInt("Event ID")));
            default -> { }
        }
    }
    private void attendeePurchase(User u) throws Exception {
        title("PURCHASE TICKETS");
        for (Event e : attendee.browse())
            for (Ticket t : attendee.ticketsFor(e.getId())) say("  " + e.getTitle() + " -> " + t);
        int ticketId = askInt("Ticket ID"), qty = askInt("Quantity");
        say("  (test card: 4111 1111 1111 1111, expiry any MM/YY)");
        Purchase p = attendee.purchaseTicket(u, ticketId, qty, ask("Card number"), ask("Expiry (MM/YY)"));
        say(String.format("  Purchase confirmed! Purchase #%d, total %.2f", p.id(), p.amount()));
    }
}

/* ========================================================================== */
/*  8. DEMO DATA                                                              */
/* ========================================================================== */

final class DemoData {
    private DemoData() { }

    static void seed(AppContext app, User admin) throws EMSException {
        if (app.store.findUserByEmail("organizer@example.com").isPresent()) return;
        User o = app.users.createAccount("Olivia Organizer", "organizer@example.com", "Organizer123!", Role.ORGANIZER, "Delhi");
        User a = app.users.createAccount("Arjun Attendee", "attendee@example.com", "Attendee123!", Role.ATTENDEE, "Noida");

        Event tech = app.organizer.createEvent(o, "Java Tech Summit", "Talks on modern Java", LocalDate.now().plusDays(20), LocalTime.of(10, 0), "Convention Centre");
        Event music = app.organizer.createEvent(o, "Open Air Music Fest", "Live bands", LocalDate.now().plusDays(35), LocalTime.of(18, 30), "City Park");
        app.organizer.createEvent(o, "Startup Pitch Night", "Pitch to investors", LocalDate.now().plusDays(10), LocalTime.of(17, 0), "Innovation Hub");
        app.admin.decide(admin, tech.getId(), true);
        app.admin.decide(admin, music.getId(), true);
        app.organizer.createTicket(o, tech.getId(), 499.0, 100);
        app.organizer.createTicket(o, music.getId(), 999.0, 5);
        app.attendee.register(a, tech.getId());
    }
}

/* ========================================================================== */
/*  9. CONFIGURATION AND BUILT-IN TESTS                                       */
/* ========================================================================== */

final class Config {
    static final String DEFAULT_DB_URL = "jdbc:h2:file:./data/event-management";
    private Config() { }

    static String env(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? fallback : value;
    }
}

/** Dependency-free test runner:  --test  (add --jdbc-url jdbc:h2:mem:test to test the JDBC store). */
final class SelfTest {
    private interface Step { void run() throws Exception; }
    private int passed, failed;

    private void check(String name, boolean condition) {
        if (condition) passed++; else failed++;
        System.out.println((condition ? "  PASS  " : "  FAIL  ") + name);
    }
    private void rejects(String name, Class<? extends Exception> type, Step step) {
        try { step.run(); check(name, false); }
        catch (Exception e) { check(name, type.isInstance(e)); }
    }

    static boolean run(DataStore store) throws Exception {
        SelfTest t = new SelfTest();
        try (AppContext app = new AppContext(store)) {
            t.all(app);
        }
        System.out.println("Tests passed: " + t.passed + ", failed: " + t.failed);
        return t.failed == 0;
    }

    private void all(AppContext app) throws Exception {
        String h1 = Security.hash("Secret123!"), h2 = Security.hash("Secret123!");
        check("password hashes are salted", !h1.equals(h2));
        check("correct password verifies", Security.verify("Secret123!", h1));
        check("wrong password is rejected", !Security.verify("secret123!", h1));
        check("malformed stored hash is rejected", !Security.verify("x", "not-a-hash"));
        check("HTML is escaped", Html.esc("<a b='\"&'>").equals("&lt;a b=&#39;&quot;&amp;&#39;&gt;"));

        User admin = app.ensureAdmin();
        User org = app.users.selfRegister("Org", "org@test.com", "Password1!", Role.ORGANIZER, "Delhi");
        User att = app.users.selfRegister("Att", "att@test.com", "Password1!", Role.ATTENDEE, "Noida");
        check("login succeeds", app.users.login("att@test.com", "Password1!").getId() == att.getId());
        rejects("bad login fails", AuthException.class, () -> app.users.login("att@test.com", "nope"));
        rejects("duplicate email fails", ValidationException.class,
                () -> app.users.selfRegister("A", "att@test.com", "Password1!", Role.ATTENDEE, ""));
        rejects("short password fails", ValidationException.class,
                () -> app.users.selfRegister("A", "b@test.com", "short", Role.ATTENDEE, ""));
        rejects("admin cannot self-register", AccessDeniedException.class,
                () -> app.users.selfRegister("A", "c@test.com", "Password1!", Role.ADMIN, ""));
        rejects("attendee cannot list users", AccessDeniedException.class, () -> app.admin.listUsers(att));
        rejects("admin cannot demote itself", ValidationException.class,
                () -> app.admin.updateUser(admin, admin.getId(), "", "", Role.ATTENDEE));

        Event e = app.organizer.createEvent(org, "Summit", "Talks", LocalDate.now().plusDays(5), LocalTime.of(10, 0), "Hall");
        rejects("pending event is closed", ValidationException.class, () -> app.attendee.register(att, e.getId()));
        app.admin.decide(admin, e.getId(), true);
        app.attendee.register(att, e.getId());
        check("registration recorded", app.organizer.registrationsFor(org, e.getId()).size() == 1);
        rejects("duplicate registration fails", ValidationException.class, () -> app.attendee.register(att, e.getId()));

        Ticket ticket = app.organizer.createTicket(org, e.getId(), 100, 5);
        rejects("NaN price fails", ValidationException.class, () -> app.organizer.createTicket(org, e.getId(), Double.NaN, 1));
        rejects("bad card fails", ValidationException.class,
                () -> app.attendee.purchaseTicket(att, ticket.getId(), 1, "1234", "12/30"));

        ExecutorService pool = Executors.newFixedThreadPool(12);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < 12; i++) results.add(pool.submit(() -> {
            try { app.attendee.purchaseTicket(att, ticket.getId(), 1, "4111111111111111", "12/30"); return true; }
            catch (SoldOutException ex) { return false; }
        }));
        int sold = 0;
        for (Future<Boolean> f : results) if (f.get()) sold++;
        pool.shutdown();
        check("12 buyers, 5 tickets: exactly 5 succeed", sold == 5);
        check("stock is not oversold", app.store.findTicket(ticket.getId()).orElseThrow().getSold() == 5);
        rejects("quantity below sold fails", ValidationException.class,
                () -> app.organizer.updateTicket(org, ticket.getId(), 100, 4));
        app.organizer.updateTicket(org, ticket.getId(), 150, 8);
        check("ticket update keeps sold count", app.store.findTicket(ticket.getId()).orElseThrow().getSold() == 5);

        LoginThrottle throttle = new LoginThrottle(3, Duration.ofMinutes(1));
        for (int i = 0; i < 3; i++) throttle.failed("k");
        check("login locks after repeated failures", throttle.isLocked("k"));

        app.notifier.flush();
        check("notifications delivered", !app.attendee.updates(att).isEmpty());
        app.admin.deleteUser(admin, org.getId());
        check("deleting organizer removes events", app.store.findEvent(e.getId()).isEmpty());
    }
}

/* ========================================================================== */
/*  10. ENTRY POINTS: servlet container listener and console main             */
/* ========================================================================== */

/**
 * Deployed in Tomcat, this class registers all filters and servlets.
 * Run from the command line, main() starts the console UI.
 */
@WebListener
public class EventManagementSystem implements ServletContextListener {

    private AppContext app;

    @Override public void contextInitialized(ServletContextEvent event) {
        ServletContext ctx = event.getServletContext();
        try {
            app = new AppContext(openStore(
                    Config.env("EVENT_DB_URL", Config.DEFAULT_DB_URL),
                    Config.env("EVENT_DB_USER", "sa"),
                    Config.env("EVENT_DB_PASSWORD", "")));
            User admin = app.ensureAdmin();
            if (Boolean.parseBoolean(Config.env("EVENT_DEMO", "false"))) DemoData.seed(app, admin);
        } catch (EMSException e) {
            if (app != null) app.close();
            throw new IllegalStateException("Startup failed: " + e.getMessage(), e);
        }

        SessionCookieConfig cookie = ctx.getSessionCookieConfig();
        cookie.setHttpOnly(true);
        cookie.setAttribute("SameSite", "Strict");
        // The container marks the cookie Secure on HTTPS requests; set this behind a TLS-terminating proxy.
        if (Boolean.parseBoolean(Config.env("EVENT_COOKIE_SECURE", "false"))) cookie.setSecure(true);
        ctx.setSessionTrackingModes(Set.of(SessionTrackingMode.COOKIE));

        ctx.addFilter("security", new SecurityFilter()).addMappingForUrlPatterns(null, false, "/*");
        ctx.addFilter("auth", new AuthFilter(app)).addMappingForUrlPatterns(null, false, "/*");

        ctx.addServlet("home", new HomeServlet()).addMapping("");
        ctx.addServlet("login", new LoginServlet(app)).addMapping("/login");
        ctx.addServlet("register", new RegisterServlet(app)).addMapping("/register");
        ctx.addServlet("logout", new LogoutServlet()).addMapping("/logout");
        ctx.addServlet("dashboard", new DashboardServlet(app)).addMapping("/dashboard");
        ctx.addServlet("events", new EventServlet(app)).addMapping("/events");
        ctx.addServlet("attendee", new AttendeeActionServlet(app)).addMapping("/attendee/action");
        ctx.addServlet("profile", new ProfileServlet(app)).addMapping("/profile");
        ctx.addServlet("organizer", new OrganizerServlet(app)).addMapping("/organizer/events");
        ctx.addServlet("adminUsers", new AdminUserServlet(app)).addMapping("/admin/users");
        ctx.addServlet("adminEvents", new AdminEventServlet(app)).addMapping("/admin/events");
        ctx.addServlet("adminSettings", new AdminSettingsServlet(app)).addMapping("/admin/settings");
    }

    @Override public void contextDestroyed(ServletContextEvent event) {
        if (app != null) app.close();
    }

    private static DataStore openStore(String url, String user, String password) throws EMSException {
        return new JdbcStore(url, user, password);
    }

    public static void main(String[] args) {
        String url = null;
        String user = Config.env("EVENT_DB_USER", "sa");
        String password = Config.env("EVENT_DB_PASSWORD", "");
        boolean memory = false, demo = false, test = false;
        for (int i = 0; i < args.length; i++) {
            boolean hasValue = i + 1 < args.length;
            if (args[i].equals("--jdbc-url") && hasValue) url = args[++i];
            else if (args[i].equals("--jdbc-user") && hasValue) user = args[++i];
            else if (args[i].equals("--jdbc-pass") && hasValue) password = args[++i];
            else if (args[i].equals("--memory")) memory = true;
            else if (args[i].equals("--demo")) demo = true;
            else if (args[i].equals("--test")) test = true;
            else { usage(); return; }
        }

        try {
            if (test) {
                if (url != null && !url.contains(":mem:")) {
                    System.err.println("Tests create and delete data: use an in-memory database URL (containing ':mem:').");
                    System.exit(2);
                }
                boolean ok = SelfTest.run(url == null ? new InMemoryStore() : openStore(url, user, password));
                if (!ok) System.exit(1);
                return;
            }
            if (url == null) url = Config.env("EVENT_DB_URL", Config.DEFAULT_DB_URL);
            DataStore store = memory ? new InMemoryStore() : openStore(url, user, password);
            System.out.println("[init] Storage: " + (memory ? "in-memory collections (not saved)" : "JDBC -> " + url));
            try (AppContext app = new AppContext(store)) {
                User admin = app.ensureAdmin();
                if (demo) DemoData.seed(app, admin);
                new ConsoleApp(app.store, app.users, app.admin, app.organizer, app.attendee, app.stats, app.notifier).run();
            }
        } catch (EMSException e) {
            System.err.println("Startup failed: " + e.getMessage());
            System.exit(1);
        } catch (Exception e) {
            System.err.println("Unexpected failure: " + e);
            System.exit(1);
        }
    }

    private static void usage() {
        System.out.println("""
                Usage: java EventManagementSystem [options]      (console UI; the web UI runs in Tomcat)
                  --demo                 add sample accounts and events
                  --memory               do not save data (in-memory collections)
                  --test                 run the built-in tests
                  --jdbc-url <url>       database URL (default jdbc:h2:file:./data/event-management)
                  --jdbc-user <user>     database user (default sa)
                  --jdbc-pass <pass>     database password""");
    }
}
