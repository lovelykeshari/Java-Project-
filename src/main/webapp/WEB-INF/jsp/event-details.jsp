<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/jsp/includes/header.jspf" %>

<section class="section">
    <div class="container">
        <div style="margin-bottom: 1.25rem;">
            <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/events">&larr; Back to All Events</a>
        </div>

        <c:if test="${not empty sessionScope.flashSuccess}">
            <div class="alert alert-success"><c:out value="${sessionScope.flashSuccess}" /></div>
            <c:remove var="flashSuccess" scope="session" />
        </c:if>
        <c:if test="${not empty errorMessage}">
            <div class="alert alert-error"><c:out value="${errorMessage}" /></div>
        </c:if>

        <div id="prototypeToast" class="alert alert-info" style="display: none;"></div>

        <c:choose>
            <c:when test="${event == null}">
                <div class="alert alert-error">Event not found or not available.</div>
            </c:when>
            <c:otherwise>
                <div class="grid-2" style="grid-template-columns: 1.35fr 0.85fr; align-items: start;">
                    <div class="card">
                        <div style="display: flex; justify-content: space-between; gap: 0.75rem; align-items: center; flex-wrap: wrap;">
                            <span class="badge badge-approved"><c:out value="${event.status}" /></span>
                            <span class="badge badge-prototype"><c:out value="${event.category}" /></span>
                        </div>
                        <h1 style="margin: 0.85rem 0 0.5rem; font-size: 1.8rem;"><c:out value="${event.title}" /></h1>
                        <p style="color: var(--text-secondary); margin-bottom: 1.5rem;"><c:out value="${event.description}" /></p>

                        <div class="grid-2" style="gap: 0.85rem; margin-bottom: 1.5rem;">
                            <div class="stat-card">
                                <div class="stat-label">Schedule</div>
                                <div style="font-weight: 700; margin-top: 0.25rem;">
                                    <c:out value="${event.date}" /> at <c:out value="${event.time}" />
                                </div>
                            </div>
                            <div class="stat-card">
                                <div class="stat-label">Venue</div>
                                <div style="font-weight: 700; margin-top: 0.25rem;">
                                    <c:out value="${event.venue}" /><c:if test="${not empty event.city}">, <c:out value="${event.city}" /></c:if>
                                </div>
                            </div>
                        </div>

                        <h2 style="font-size: 1.15rem; margin: 0 0 0.75rem;">Available Ticket Tiers</h2>
                        <div class="table-wrap">
                            <table>
                                <thead>
                                    <tr>
                                        <th>Tier</th>
                                        <th>Price</th>
                                        <th>Available</th>
                                        <th>Status</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <c:forEach var="t" items="${tickets}">
                                        <tr>
                                            <td><strong><c:out value="${t.tierName}" /></strong></td>
                                            <td>&#8377;<c:out value="${t.price}" /></td>
                                            <td><c:out value="${t.available}" /> / <c:out value="${t.quantity}" /></td>
                                            <td>
                                                <span class="badge ${t.available > 0 ? 'badge-available' : 'badge-sold_out'}">
                                                    <c:out value="${t.available > 0 ? 'AVAILABLE' : 'SOLD OUT'}" />
                                                </span>
                                            </td>
                                        </tr>
                                    </c:forEach>
                                    <c:if test="${empty tickets}">
                                        <tr>
                                            <td colspan="4">Free entry — no paid ticket tiers configured.</td>
                                        </tr>
                                    </c:if>
                                </tbody>
                            </table>
                        </div>
                    </div>

                    <aside class="card">
                        <h2 style="margin: 0 0 0.4rem; font-size: 1.2rem;">Event Registration</h2>
                        <p style="color: var(--text-secondary); font-size: 0.9rem; margin-bottom: 1.2rem;">
                            Reserve your seat for this event.
                        </p>

                        <c:choose>
                            <c:when test="${!usingSampleData && sessionScope.authUser != null && sessionScope.authUser.role == 'ATTENDEE'}">
                                <form class="form-grid" method="post" action="${pageContext.request.contextPath}/attendee/register">
                                    <input type="hidden" name="csrf" value="<c:out value='${sessionScope.csrfToken}'/>">
                                    <input type="hidden" name="eventId" value="${event.id}">
                                    <button class="btn btn-primary" type="submit">Confirm Registration</button>
                                </form>
                            </c:when>
                            <c:otherwise>
                                <form class="form-grid" data-prototype-form="preview-only">
                                    <div class="form-group">
                                        <label for="protoTier">Select Ticket Tier (Preview)</label>
                                        <select class="form-control" id="protoTier">
                                            <c:forEach var="t" items="${tickets}">
                                                <option><c:out value="${t.tierName}" /> — &#8377;<c:out value="${t.price}" /></option>
                                            </c:forEach>
                                            <c:if test="${empty tickets}">
                                                <option>General Free Registration</option>
                                            </c:if>
                                        </select>
                                    </div>
                                    <button class="btn btn-primary" type="submit">Register for Event (Prototype)</button>
                                </form>
                                <p style="margin: 0.9rem 0 0; font-size: 0.82rem; color: var(--text-muted);">
                                    <c:choose>
                                        <c:when test="${usingSampleData}">
                                            Prototype control: connect MySQL and sign in as an Attendee to save real registrations.
                                        </c:when>
                                        <c:otherwise>
                                            Sign in as an <strong>Attendee</strong> to persist registration in MySQL.
                                        </c:otherwise>
                                    </c:choose>
                                </p>
                            </c:otherwise>
                        </c:choose>
                    </aside>
                </div>
            </c:otherwise>
        </c:choose>
    </div>
</section>

<%@ include file="/WEB-INF/jsp/includes/footer.jspf" %>
