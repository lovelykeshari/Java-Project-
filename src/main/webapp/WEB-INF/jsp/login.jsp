<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/jsp/includes/header.jspf" %>

<main class="auth-wrapper">
    <div class="auth-card">
        <h1>Sign in to EventPulse</h1>
        <p class="auth-sub">Access your Admin, Organizer, or Attendee workspace.</p>

        <c:if test="${not empty sessionScope.flashSuccess}">
            <div class="alert alert-success"><c:out value="${sessionScope.flashSuccess}" /></div>
            <c:remove var="flashSuccess" scope="session" />
        </c:if>
        <c:if test="${not empty errorMessage}">
            <div class="alert alert-error"><c:out value="${errorMessage}" /></div>
        </c:if>

        <c:if test="${dbStatus != null && !dbStatus.connected()}">
            <div class="alert alert-warning">
                <strong>Database Offline:</strong> Live login queries MySQL <code>users</code>. Connect MySQL to authenticate
                against persisted accounts, or use the top navigation links to inspect the Review 2 dashboard prototypes.
            </div>
        </c:if>

        <form class="form-grid" method="post" action="${pageContext.request.contextPath}/login">
            <input type="hidden" name="csrf" value="<c:out value='${sessionScope.csrfToken}'/>">

            <div class="form-group">
                <label for="email">Email Address</label>
                <input class="form-control" id="email" name="email" type="email"
                       value="<c:out value='${param.email}'/>" placeholder="you@eventpulse.dev" required>
            </div>

            <div class="form-group">
                <label for="password">Password</label>
                <input class="form-control" id="password" name="password" type="password"
                       placeholder="Enter your password" required>
            </div>

            <button class="btn btn-primary" type="submit">Sign In</button>
        </form>

        <p style="margin: 1.25rem 0 0; font-size: 0.9rem; color: var(--text-secondary);">
            Don't have an account? <a href="${pageContext.request.contextPath}/register">Create one here</a>.
        </p>
    </div>
</main>

<%@ include file="/WEB-INF/jsp/includes/footer.jspf" %>
