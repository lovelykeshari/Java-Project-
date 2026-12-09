<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/jsp/includes/header.jspf" %>

<main class="auth-wrapper">
    <div class="auth-card">
        <h1>Create Your Account</h1>
        <p class="auth-sub">Join EventPulse as an Attendee or Event Organizer.</p>

        <c:if test="${not empty errorMessage}">
            <div class="alert alert-error"><c:out value="${errorMessage}" /></div>
        </c:if>

        <c:if test="${dbStatus != null && !dbStatus.connected()}">
            <div class="alert alert-warning">
                <strong>Database Offline:</strong> Account registration requires an active MySQL connection to
                <code>online_event_management</code>.
            </div>
        </c:if>

        <form class="form-grid" method="post" action="${pageContext.request.contextPath}/register">
            <input type="hidden" name="csrf" value="<c:out value='${sessionScope.csrfToken}'/>">

            <div class="form-group">
                <label for="name">Full Name</label>
                <input class="form-control" id="name" name="name" type="text"
                       value="<c:out value='${param.name}'/>" placeholder="Arjun Mehta" required>
            </div>

            <div class="form-group">
                <label for="email">Email Address</label>
                <input class="form-control" id="email" name="email" type="email"
                       value="<c:out value='${param.email}'/>" placeholder="arjun@example.com" required>
            </div>

            <div class="form-group">
                <label for="password">Password (8+ characters)</label>
                <input class="form-control" id="password" name="password" type="password"
                       minlength="8" placeholder="Create a strong password" required>
            </div>

            <div class="grid-2">
                <div class="form-group">
                    <label for="city">City</label>
                    <input class="form-control" id="city" name="city" type="text"
                           value="<c:out value='${param.city}'/>" placeholder="Bengaluru">
                </div>

                <div class="form-group">
                    <label for="role">Account Role</label>
                    <select class="form-control" id="role" name="role">
                        <option value="ATTENDEE" ${param.role == 'ATTENDEE' ? 'selected' : ''}>Attendee</option>
                        <option value="ORGANIZER" ${param.role == 'ORGANIZER' ? 'selected' : ''}>Organizer</option>
                    </select>
                </div>
            </div>

            <button class="btn btn-primary" type="submit">Create Account</button>
        </form>

        <p style="margin: 1.25rem 0 0; font-size: 0.9rem; color: var(--text-secondary);">
            Already registered? <a href="${pageContext.request.contextPath}/login">Sign in</a>.
        </p>
    </div>
</main>

<%@ include file="/WEB-INF/jsp/includes/footer.jspf" %>
