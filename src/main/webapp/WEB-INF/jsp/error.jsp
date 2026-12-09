<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/jsp/includes/header.jspf" %>

<main class="auth-wrapper">
    <div class="auth-card" style="text-align: center;">
        <span class="badge badge-rejected">HTTP <c:out value="${requestScope['jakarta.servlet.error.status_code'] != null ? requestScope['jakarta.servlet.error.status_code'] : 'Error'}" /></span>
        <h1 style="margin-top: 0.75rem;">Unable to Complete Request</h1>
        <p class="auth-sub">
            <c:out value="${errorMessage != null ? errorMessage : 'The requested page could not be accessed or an unexpected error occurred.'}" />
        </p>
        <a class="btn btn-primary" href="${pageContext.request.contextPath}/">Back to Home</a>
    </div>
</main>

<%@ include file="/WEB-INF/jsp/includes/footer.jspf" %>
