<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/jsp/includes/header.jspf" %>

<div class="dashboard-shell">
    <aside id="dashboardSidebar" class="sidebar">
        <div class="sidebar-role">
            <strong>Admin Workspace</strong>
            <span>Platform Governance &amp; Approvals</span>
        </div>
        <nav class="sidebar-nav">
            <a class="sidebar-link active" href="#overview">Overview &amp; KPIs</a>
            <a class="sidebar-link" href="#approvals">Event Approvals</a>
            <a class="sidebar-link" href="#users">Registered Users</a>
            <a class="sidebar-link" href="${pageContext.request.contextPath}/db-status">JDBC Connectivity</a>
            <a class="sidebar-link" href="${pageContext.request.contextPath}/events">Public Event Catalog</a>
        </nav>
    </aside>

    <main class="dashboard-main">
        <div class="dashboard-top">
            <div>
                <h1>Admin Dashboard</h1>
                <p class="section-subtitle">Monitor system metrics, moderate submitted events, and inspect user accounts.</p>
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
                <strong>Prototype Showcase Mode:</strong> Displaying sample governance records. Connect MySQL and sign in as an
                <code>ADMIN</code> to persist event approval and user actions.
            </div>
        </c:if>
        <div id="prototypeToast" class="alert alert-info" style="display: none;"></div>

        <section id="overview" class="grid-4" style="margin-bottom: 1.75rem;">
            <div class="stat-card">
                <div class="stat-label">Registered Users</div>
                <div class="stat-value"><c:out value="${metrics.totalUsers}" /></div>
                <div class="stat-note">Admins, Organizers, Attendees</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Total Events</div>
                <div class="stat-value"><c:out value="${metrics.totalEvents}" /></div>
                <div class="stat-note"><c:out value="${metrics.approvedEvents}" /> Approved &bull; <c:out value="${metrics.pendingEvents}" /> Pending</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Registrations</div>
                <div class="stat-value"><c:out value="${metrics.totalRegistrations}" /></div>
                <div class="stat-note">Confirmed attendee seats</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Tickets Sold</div>
                <div class="stat-value"><c:out value="${metrics.ticketsSold}" /></div>
                <div class="stat-note">Across all active tiers</div>
            </div>
        </section>

        <section id="approvals" style="margin-bottom: 1.75rem;">
            <div class="section-header" style="margin-bottom: 0.9rem;">
                <div>
                    <h2>Event Moderation Queue</h2>
                    <p class="section-subtitle">Approve or reject organizer event submissions.</p>
                </div>
            </div>
            <div class="table-wrap">
                <table>
                    <thead>
                        <tr>
                            <th>ID</th>
                            <th>Event Title</th>
                            <th>Category</th>
                            <th>Date &amp; Venue</th>
                            <th>Status</th>
                            <th>Action</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="ev" items="${events}">
                            <tr>
                                <td>#<c:out value="${ev.id}" /></td>
                                <td><strong><c:out value="${ev.title}" /></strong></td>
                                <td><c:out value="${ev.category}" /></td>
                                <td><c:out value="${ev.date}" /> &bull; <c:out value="${ev.venue}" /></td>
                                <td>
                                    <span class="badge badge-${ev.status.name().toLowerCase()}">
                                        <c:out value="${ev.status}" />
                                    </span>
                                </td>
                                <td>
                                    <c:choose>
                                        <c:when test="${!usingSampleData && sessionScope.authUser != null && sessionScope.authUser.role == 'ADMIN'}">
                                            <form method="post" action="${pageContext.request.contextPath}/admin/decide" style="display:inline;">
                                                <input type="hidden" name="csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                                                <input type="hidden" name="eventId" value="${ev.id}">
                                                <input type="hidden" name="decision" value="approve">
                                                <button class="btn btn-success btn-sm" type="submit">Approve</button>
                                            </form>
                                            <form method="post" action="${pageContext.request.contextPath}/admin/decide" style="display:inline;">
                                                <input type="hidden" name="csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                                                <input type="hidden" name="eventId" value="${ev.id}">
                                                <input type="hidden" name="decision" value="reject">
                                                <button class="btn btn-danger btn-sm" type="submit">Reject</button>
                                            </form>
                                        </c:when>
                                        <c:otherwise>
                                            <form data-prototype-form="preview-only" style="display:inline;">
                                                <button class="btn btn-secondary btn-sm" type="submit">Review (Prototype)</button>
                                            </form>
                                        </c:otherwise>
                                    </c:choose>
                                </td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </section>

        <section id="users">
            <div class="section-header" style="margin-bottom: 0.9rem;">
                <div>
                    <h2>Registered Platform Users</h2>
                    <p class="section-subtitle">Overview of accounts from the <code>users</code> table.</p>
                </div>
            </div>
            <div class="table-wrap">
                <table>
                    <thead>
                        <tr>
                            <th>ID</th>
                            <th>Name</th>
                            <th>Email</th>
                            <th>Role</th>
                            <th>City</th>
                            <th>Status</th>
                        </tr>
                    </thead>
                    <tbody>
                        <c:forEach var="u" items="${users}">
                            <tr>
                                <td>#<c:out value="${u.id}" /></td>
                                <td><strong><c:out value="${u.name}" /></strong></td>
                                <td><c:out value="${u.email}" /></td>
                                <td><span class="badge badge-approved"><c:out value="${u.role}" /></span></td>
                                <td><c:out value="${u.city}" /></td>
                                <td><span class="badge badge-active"><c:out value="${u.status}" /></span></td>
                            </tr>
                        </c:forEach>
                    </tbody>
                </table>
            </div>
        </section>
    </main>
</div>

<%@ include file="/WEB-INF/jsp/includes/footer.jspf" %>
