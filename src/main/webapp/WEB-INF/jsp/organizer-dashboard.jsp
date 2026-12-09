<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/jsp/includes/header.jspf" %>

<div class="dashboard-shell">
    <aside id="dashboardSidebar" class="sidebar">
        <div class="sidebar-role">
            <strong>Organizer Studio</strong>
            <span>Events, Tickets &amp; Attendees</span>
        </div>
        <nav class="sidebar-nav">
            <a class="sidebar-link active" href="#metrics">Event Analytics</a>
            <a class="sidebar-link" href="#create">Submit New Event</a>
            <a class="sidebar-link" href="#my-events">Managed Events</a>
            <a class="sidebar-link" href="${pageContext.request.contextPath}/events">Public Event Catalog</a>
        </nav>
    </aside>

    <main class="dashboard-main">
        <div class="dashboard-top">
            <div>
                <h1>Organizer Dashboard</h1>
                <p class="section-subtitle">Create new events, configure ticket tiers, and track registration performance.</p>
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
        <c:if test="${not empty errorMessage}">
            <div class="alert alert-error"><c:out value="${errorMessage}" /></div>
        </c:if>
        <c:if test="${usingSampleData}">
            <div class="alert alert-info">
                <strong>Prototype Showcase Mode:</strong> Displaying sample organizer metrics and event rows. Connect MySQL and
                sign in as an <code>ORGANIZER</code> to save new events.
            </div>
        </c:if>
        <div id="prototypeToast" class="alert alert-info" style="display: none;"></div>

        <section id="metrics" class="grid-4" style="margin-bottom: 1.75rem;">
            <div class="stat-card">
                <div class="stat-label">My Events</div>
                <div class="stat-value"><c:out value="${metrics.myEventCount}" /></div>
                <div class="stat-note">Submitted &amp; approved</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Total Registrations</div>
                <div class="stat-value"><c:out value="${metrics.myRegistrations}" /></div>
                <div class="stat-note">Across hosted events</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Tickets Sold</div>
                <div class="stat-value"><c:out value="${metrics.myTicketsSold}" /></div>
                <div class="stat-note">Confirmed passes</div>
            </div>
            <div class="stat-card">
                <div class="stat-label">Estimated Revenue</div>
                <div class="stat-value">&#8377;<c:out value="${metrics.myRevenue}" /></div>
                <div class="stat-note">Based on registrations</div>
            </div>
        </section>

        <div class="grid-2" style="grid-template-columns: 0.95fr 1.25fr; align-items: start;">
            <section id="create" class="card">
                <h2 style="margin: 0 0 0.35rem; font-size: 1.2rem;">Submit New Event</h2>
                <p style="color: var(--text-secondary); font-size: 0.88rem; margin-bottom: 1rem;">
                    Submitted events enter <code>PENDING</code> status until reviewed by an Admin.
                </p>

                <c:choose>
                    <c:when test="${!usingSampleData && sessionScope.authUser != null && sessionScope.authUser.role == 'ORGANIZER'}">
                        <form class="form-grid" method="post" action="${pageContext.request.contextPath}/organizer/create">
                            <input type="hidden" name="csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                            <div class="form-group">
                                <label for="title">Event Title</label>
                                <input class="form-control" id="title" name="title" type="text" required>
                            </div>
                            <div class="grid-2">
                                <div class="form-group">
                                    <label for="category">Category</label>
                                    <select class="form-control" id="category" name="category">
                                        <option>Technology</option>
                                        <option>Workshop</option>
                                        <option>Music &amp; Arts</option>
                                        <option>Business</option>
                                    </select>
                                </div>
                                <div class="form-group">
                                    <label for="city">City</label>
                                    <input class="form-control" id="city" name="city" type="text" required>
                                </div>
                            </div>
                            <div class="grid-2">
                                <div class="form-group">
                                    <label for="date">Event Date</label>
                                    <input class="form-control" id="date" name="date" type="date" required>
                                </div>
                                <div class="form-group">
                                    <label for="time">Start Time</label>
                                    <input class="form-control" id="time" name="time" type="time" required>
                                </div>
                            </div>
                            <div class="form-group">
                                <label for="venue">Venue</label>
                                <input class="form-control" id="venue" name="venue" type="text" required>
                            </div>
                            <div class="form-group">
                                <label for="description">Description</label>
                                <textarea class="form-control" id="description" name="description" rows="3"></textarea>
                            </div>
                            <button class="btn btn-primary" type="submit">Submit Event</button>
                        </form>
                    </c:when>
                    <c:otherwise>
                        <form class="form-grid" data-prototype-form="preview-only">
                            <div class="form-group">
                                <label for="pTitle">Event Title</label>
                                <input class="form-control" id="pTitle" type="text" placeholder="Cloud Native Architecture Day" required>
                            </div>
                            <div class="grid-2">
                                <div class="form-group">
                                    <label for="pCategory">Category</label>
                                    <select class="form-control" id="pCategory">
                                        <option>Technology</option>
                                        <option>Workshop</option>
                                        <option>Music &amp; Arts</option>
                                        <option>Business</option>
                                    </select>
                                </div>
                                <div class="form-group">
                                    <label for="pCity">City</label>
                                    <input class="form-control" id="pCity" type="text" placeholder="Bengaluru">
                                </div>
                            </div>
                            <div class="grid-2">
                                <div class="form-group">
                                    <label for="pDate">Event Date</label>
                                    <input class="form-control" id="pDate" type="date">
                                </div>
                                <div class="form-group">
                                    <label for="pTime">Start Time</label>
                                    <input class="form-control" id="pTime" type="time">
                                </div>
                            </div>
                            <div class="form-group">
                                <label for="pVenue">Venue</label>
                                <input class="form-control" id="pVenue" type="text" placeholder="Convention Hall B">
                            </div>
                            <button class="btn btn-primary" type="submit">Submit Event (Prototype)</button>
                        </form>
                    </c:otherwise>
                </c:choose>
            </section>

            <section id="my-events">
                <h2 style="margin: 0 0 0.85rem; font-size: 1.2rem;">My Managed Events</h2>
                <div class="table-wrap">
                    <table>
                        <thead>
                            <tr>
                                <th>Event</th>
                                <th>Date</th>
                                <th>Venue</th>
                                <th>Status</th>
                                <th>Details</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="ev" items="${events}">
                                <tr>
                                    <td><strong><c:out value="${ev.title}" /></strong><br><small><c:out value="${ev.category}" /></small></td>
                                    <td><c:out value="${ev.date}" /> <c:out value="${ev.time}" /></td>
                                    <td><c:out value="${ev.venue}" /></td>
                                    <td><span class="badge badge-${ev.status.name().toLowerCase()}"><c:out value="${ev.status}" /></span></td>
                                    <td><a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/events/details?id=${ev.id}">View</a></td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </div>
            </section>
        </div>
    </main>
</div>

<%@ include file="/WEB-INF/jsp/includes/footer.jspf" %>
