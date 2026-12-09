<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/jsp/includes/header.jspf" %>

<div class="dashboard-shell">
    <aside id="dashboardSidebar" class="sidebar">
        <div class="sidebar-role">
            <strong>Attendee Hub</strong>
            <span>My Passes &amp; Upcoming Schedule</span>
        </div>
        <nav class="sidebar-nav">
            <a class="sidebar-link active" href="#summary">My Summary</a>
            <a class="sidebar-link" href="#registrations">Registration History</a>
            <a class="sidebar-link" href="#recommended">Upcoming Approved Events</a>
            <a class="sidebar-link" href="${pageContext.request.contextPath}/events">Browse All Events</a>
        </nav>
    </aside>

    <main class="dashboard-main">
        <div class="dashboard-top">
            <div>
                <h1>Attendee Dashboard</h1>
                <p class="section-subtitle">Track your event registrations, ticket tiers, and upcoming calendar.</p>
            </div>
            <div style="display: flex; gap: 0.5rem; align-items: center;">
                <button id="sidebarToggle" class="btn btn-secondary btn-sm nav-toggle" type="button">Sidebar</button>
                <span class="badge ${usingSampleData ? 'badge-prototype' : 'badge-approved'}">
                    <c:out value="${usingSampleData ? 'UI Prototype Sample Data' : 'Live MySQL Data'}" />
                </span>
            </div>
        </div>

        <c:if test="${not empty sessionScope.flashSuccess}">
            <div class="alert alert-success"><c:out value="${sessionScope.flashSuccess}" /></div>
            <c:remove var="flashSuccess" scope="session" />
        </c:if>
        <c:if test="${usingSampleData}">
            <div class="alert alert-info">
                <strong>Prototype Showcase Mode:</strong> Displaying sample attendee registration history. Connect MySQL and
                sign in as an <code>ATTENDEE</code> to view and persist your personal registrations.
            </div>
        </c:if>

        <section id="summary" class="grid-3" style="margin-bottom: 1.75rem;">
            <div class="stat-card">
                <div class="stat-label">Registered Events</div>
                <div class="stat-value"><c:out value="${registrations.size()}" /></div>
                <div class="stat-note">Active event passes</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Upcoming Approved</div>
                <div class="stat-value"><c:out value="${recommendedEvents.size()}" /></div>
                <div class="stat-note">Open for registration</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Account Role</div>
                <div class="stat-value" style="font-size: 1.35rem;">ATTENDEE</div>
                <div class="stat-note"><c:out value="${sessionScope.authUser != null ? sessionScope.authUser.email : 'Prototype Preview Profile'}" /></div>
            </div>
        </section>

        <section id="registrations" style="margin-bottom: 1.75rem;">
            <h2 style="margin: 0 0 0.85rem; font-size: 1.2rem;">My Registration History</h2>
            <div class="table-wrap">
                <table>
                    <thead>
                        <tr>
                            <th>Reg ID</th>
                            <th>Event</th>
                            <th>Qty</th>
                            <th>Total</th>
                            <th>Status</th>
                            <th>Registered At</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="r" items="${registrations}">
                            <tr>
                                <td>#<c:out value="${r.id()}" /></td>
                                <td>
                                    <a href="${pageContext.request.contextPath}/events/details?id=${r.eventId()}">
                                        <strong><c:out value="${eventNames[r.eventId()] != null ? eventNames[r.eventId()] : 'Event #' += r.eventId()}" /></strong>
                                    </a>
                                </td>
                                <td><c:out value="${r.quantity()}" /></td>
                                <td>&#8377;<c:out value="${r.totalAmount()}" /></td>
                                <td><span class="badge badge-registered"><c:out value="${r.status()}" /></span></td>
                                <td><c:out value="${r.registeredAt().toLocalDate()}" /></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty registrations}">
                            <tr>
                                <td colspan="6">No registrations yet. <a href="${pageContext.request.contextPath}/events">Browse events</a> to register.</td>
                            </tr>
                        </c:if>
                    </tbody>
                </table>
            </div>
        </section>

        <section id="recommended">
            <h2 style="margin: 0 0 0.85rem; font-size: 1.2rem;">Recommended Upcoming Events</h2>
            <div class="grid-3">
                <c:forEach var="ev" items="${recommendedEvents}">
                    <article class="event-card">
                        <div class="event-banner ${ev.category == 'Music & Arts' ? 'music' : (ev.category == 'Workshop' ? 'workshop' : (ev.category == 'Business' ? 'business' : ''))}">
                            <span class="badge badge-category"><c:out value="${ev.category}" /></span>
                            <small><c:out value="${ev.date}" /> &bull; <c:out value="${ev.time}" /></small>
                        </div>
                        <div class="event-body">
                            <h3 class="event-title"><c:out value="${ev.title}" /></h3>
                            <div class="event-meta">&#128205; <c:out value="${ev.venue}" /></div>
                        </div>
                        <div class="event-footer">
                            <span class="badge badge-approved"><c:out value="${ev.status}" /></span>
                            <a class="btn btn-primary btn-sm" href="${pageContext.request.contextPath}/events/details?id=${ev.id}">Register</a>
                        </div>
                    </article>
                </c:forEach>
            </div>
        </section>
    </main>
</div>

<%@ include file="/WEB-INF/jsp/includes/footer.jspf" %>
