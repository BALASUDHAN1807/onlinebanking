<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:if test="${not empty sessionScope.flashSuccess}">
  <p class="good" role="status"><c:out value="${sessionScope.flashSuccess}"/></p>
  <c:remove var="flashSuccess" scope="session"/>
</c:if>
<c:if test="${not empty sessionScope.flashError}">
  <p class="bad" role="alert"><c:out value="${sessionScope.flashError}"/></p>
  <c:remove var="flashError" scope="session"/>
</c:if>
<c:if test="${not empty error}">
  <p class="bad" role="alert"><c:out value="${error}"/></p>
</c:if>
