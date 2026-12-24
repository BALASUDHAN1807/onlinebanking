<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<c:set var="csrf" value="${sessionScope.csrfToken}" scope="request"/>
<c:set var="code" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<c:choose>
  <c:when test="${code eq 403}"><c:set var="heading" value="This page was open too long"/><c:set var="help" value="Nothing was changed. Go back to the start and try again."/></c:when>
  <c:when test="${code eq 404 or code eq 405}"><c:set var="heading" value="There is no page here"/><c:set var="help" value="The link may be old or mistyped."/></c:when>
  <c:when test="${code ge 400 and code lt 500}"><c:set var="heading" value="That request didn't make sense"/><c:set var="help" value="Nothing was changed. Go back to the start and try again."/></c:when>
  <c:otherwise><c:set var="heading" value="Something broke on our side"/><c:set var="help" value="If you were moving money, check your statement before you try again."/></c:otherwise>
</c:choose>
<t:page title="${heading}">
  <div class="container">
    <div class="card medium">
      <h1>${heading}</h1>
      <p>${help}</p>
      <p><a href="${root}/">Go to the start</a></p>
    </div>
  </div>
</t:page>
