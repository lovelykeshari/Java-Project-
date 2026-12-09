<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ include file="/WEB-INF/jsp/includes/header.jspf" %>

<section class="section">
    <div class="container" style="max-width: 780px;">
        <div class="card">
            <h1 style="margin: 0 0 0.4rem;">MySQL JDBC Connection Verification</h1>
            <p class="section-subtitle" style="margin-bottom: 1.4rem;">
                Live diagnostic check executed via <code>com.ems.util.DBConnection.testConnection()</code>.
            </p>

            <c:choose>
                <c:when test="${dbStatus != null && dbStatus.connected()}">
                    <div class="alert alert-success">
                        <strong>Connected:</strong> <c:out value="${dbStatus.message()}" />
                    </div>
                </c:when>
                <c:otherwise>
                    <div class="alert alert-error">
                        <strong>Not Connected:</strong> <c:out value="${dbStatus != null ? dbStatus.message() : 'Unknown error'}" />
                    </div>
                </c:otherwise>
            </c:choose>

            <div class="table-wrap" style="margin-bottom: 1.4rem;">
                <table>
                    <tbody>
                        <tr>
                            <th>Connection Pool</th>
                            <td>HikariCP 5.1.0 + MySQL Connector/J 8.4.0</td>
                        </tr>
                        <tr>
                            <th>Database Product</th>
                            <td><c:out value="${dbStatus != null ? dbStatus.databaseProduct() : 'MySQL'}" /></td>
                        </tr>
                        <tr>
                            <th>Database Version</th>
                            <td><c:out value="${dbStatus != null ? dbStatus.databaseVersion() : '-'}" /></td>
                        </tr>
                        <tr>
                            <th>Target Schema</th>
                            <td><code><c:out value="${dbStatus != null ? dbStatus.catalog() : 'online_event_management'}" /></code></td>
                        </tr>
                    </tbody>
                </table>
            </div>

            <div class="alert alert-info" style="margin-bottom: 1rem;">
                Configure <code>EMS_DB_URL</code>, <code>EMS_DB_USER</code>, and <code>EMS_DB_PASSWORD</code> (or
                <code>src/main/resources/db.properties</code>) and run <code>database/schema.sql</code> in MySQL 8.0.
            </div>

            <a class="btn btn-primary btn-sm" href="${pageContext.request.contextPath}/db-status">Re-test Connection</a>
            <a class="btn btn-secondary btn-sm" href="${pageContext.request.contextPath}/">Return Home</a>
        </div>
    </div>
</section>

<%@ include file="/WEB-INF/jsp/includes/footer.jspf" %>
