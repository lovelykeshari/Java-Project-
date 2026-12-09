<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/jsp/includes/header.jspf" %>

<section class="section">
    <div class="container">
        <div class="section-header">
            <div>
                <h1>Explore Approved Events</h1>
                <p class="section-subtitle">Filter upcoming conferences, workshops, and live performances.</p>
            </div>
            <span class="badge ${usingSampleData ? 'badge-prototype' : 'badge-approved'}">
                <c:out value="${usingSampleData ? 'UI Prototype Sample Data' : 'Live MySQL Data'}" />
            </span>
        </div>

        <c:if test="${usingSampleData}">
            <div class="alert alert-info">
                <strong>Prototype Data Mode:</strong> MySQL is currently disconnected. Displaying sample event cards aligned with <code>database/schema.sql</code>.
            </div>
        </c:if>

        <div class="filter-bar">
            <input id="eventSearch" class="form-control" type="search" placeholder="Search by event title or city..." style="max-width: 340px;">
            <select id="categoryFilter" class="form-control" style="max-width: 220px;">
                <option value="ALL">All Categories</option>
                <option value="Technology">Technology</option>
                <option value="Music &amp; Arts">Music &amp; Arts</option>
                <option value="Workshop">Workshop</option>
                <option value="Business">Business</option>
            </select>
        </div>

        <div class="grid-3">
            <c:forEach var="ev" items="${events}">
                <article class="event-card"
                         data-event-card="true"
                         data-title="<c:out value='${ev.title}'/>"
                         data-city="<c:out value='${ev.city}'/>"
                         data-category="<c:out value='${ev.category}'/>">
                    <div class="event-banner ${ev.category == 'Music & Arts' ? 'music' : (ev.category == 'Workshop' ? 'workshop' : (ev.category == 'Business' ? 'business' : ''))}">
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
                        <a class="btn btn-primary btn-sm" href="${pageContext.request.contextPath}/events/details?id=${ev.id}">Details &amp; Tickets</a>
                    </div>
                </article>
            </c:forEach>
        </div>

        <div id="eventsEmptyFilter" class="alert alert-warning" style="display: none; margin-top: 1.5rem;">
            No events match your current search filter.
        </div>
    </div>
</section>

<%@ include file="/WEB-INF/jsp/includes/footer.jspf" %>
