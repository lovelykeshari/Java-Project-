<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/jsp/includes/header.jspf" %>

<section class="hero">
    <div class="container hero-grid">
        <div>
            <span class="hero-eyebrow">GUVI Hackathon Review 2 &bull; Jakarta Servlet &amp; MySQL</span>
            <h1>Discover, Organize, and Manage Unforgettable Events</h1>
            <p>
                EventPulse brings organizers, attendees, and administrators together on a clean Java 17,
                Jakarta Servlet 6, JSP, and MySQL JDBC web platform.
            </p>
            <div class="hero-cta">
                <a class="btn btn-primary" href="${pageContext.request.contextPath}/events">Browse Upcoming Events</a>
                <a class="btn btn-secondary" href="${pageContext.request.contextPath}/register">Create an Account</a>
            </div>
        </div>

        <aside class="hero-panel">
            <h3>Live System &amp; JDBC Connectivity</h3>
            <ul class="check-list">
                <li>
                    <span>MySQL Status</span>
                    <strong style="color: ${dbStatus != null && dbStatus.connected() ? '#34d399' : '#fbbf24'};">
                        <c:out value="${dbStatus != null && dbStatus.connected() ? 'Connected' : 'Disconnected'}" />
                    </strong>
                </li>
                <li>
                    <span>Database Schema</span>
                    <strong><c:out value="${dbStatus != null ? dbStatus.catalog() : 'online_event_management'}" /></strong>
                </li>
                <li>
                    <span>Data Source Mode</span>
                    <strong><c:out value="${usingSampleData ? 'UI Prototype Sample Data' : 'Live MySQL JDBC'}" /></strong>
                </li>
                <li>
                    <span>Security Layer</span>
                    <strong>PBKDF2 + CSRF + RBAC</strong>
                </li>
            </ul>
            <div style="margin-top: 1rem;">
                <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/db-status">Inspect JDBC Connection &rarr;</a>
            </div>
        </aside>
    </div>
</section>

<section class="section">
    <div class="container">
        <c:if test="${usingSampleData}">
            <div class="alert alert-info">
                <strong>Prototype Preview Notice:</strong> Displaying realistic Review 2 sample data because MySQL
                <code>online_event_management</code> is currently not connected
                (<c:out value="${dbStatus != null ? dbStatus.message() : 'check db.properties'}" />).
            </div>
        </c:if>

        <div class="section-header">
            <div>
                <h2>Featured Upcoming Events</h2>
                <p class="section-subtitle">Explore approved conferences, workshops, and live festivals.</p>
            </div>
            <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/events">View All Events &rarr;</a>
        </div>

        <div class="grid-3">
            <c:forEach var="ev" items="${featuredEvents}">
                <article class="event-card">
                    <div class="event-banner ${ev.category == 'Music & Arts' ? 'music' : (ev.category == 'Workshop' ? 'workshop' : '')}">
                        <span class="badge badge-category"><c:out value="${ev.category}" /></span>
                        <small><c:out value="${ev.date}" /> &bull; <c:out value="${ev.time}" /></small>
                    </div>
                    <div class="event-body">
                        <h3 class="event-title"><c:out value="${ev.title}" /></h3>
                        <div class="event-meta">
                            <span>&#128205; <c:out value="${ev.venue}" /><c:if test="${not empty ev.city}">, <c:out value="${ev.city}" /></c:if></span>
                        </div>
                        <p class="event-desc"><c:out value="${ev.description}" /></p>
                    </div>
                    <div class="event-footer">
                        <span class="badge badge-approved"><c:out value="${ev.status}" /></span>
                        <a class="btn btn-primary btn-sm" href="${pageContext.request.contextPath}/events/details?id=${ev.id}">View Details</a>
                    </div>
                </article>
            </c:forEach>
        </div>
    </div>
</section>

<section class="section" style="padding-top: 0;">
    <div class="container">
        <div class="section-header">
            <div>
                <h2>Role-Based Portals</h2>
                <p class="section-subtitle">Dedicated dashboards tailored for every user role in EventPulse.</p>
            </div>
        </div>
        <div class="grid-3">
            <div class="card">
                <span class="badge badge-approved">Admin Portal</span>
                <h3 style="margin: 0.7rem 0 0.4rem;">Governance &amp; Approvals</h3>
                <p style="color: var(--text-secondary); font-size: 0.92rem;">
                    Inspect submitted events, approve or reject listings, monitor users, and verify live database status.
                </p>
                <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/admin/dashboard">Open Admin Dashboard</a>
            </div>
            <div class="card">
                <span class="badge badge-pending">Organizer Portal</span>
                <h3 style="margin: 0.7rem 0 0.4rem;">Event &amp; Ticket Studio</h3>
                <p style="color: var(--text-secondary); font-size: 0.92rem;">
                    Create events, configure ticket tiers and pricing, and track attendee registrations per venue.
                </p>
                <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/organizer/dashboard">Open Organizer Dashboard</a>
            </div>
            <div class="card">
                <span class="badge badge-registered">Attendee Portal</span>
                <h3 style="margin: 0.7rem 0 0.4rem;">Discovery &amp; Passes</h3>
                <p style="color: var(--text-secondary); font-size: 0.92rem;">
                    Browse approved events, inspect ticket availability, register for sessions, and view registration history.
                </p>
                <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/attendee/dashboard">Open Attendee Dashboard</a>
            </div>
        </div>
    </div>
</section>

<%@ include file="/WEB-INF/jsp/includes/footer.jspf" %>
