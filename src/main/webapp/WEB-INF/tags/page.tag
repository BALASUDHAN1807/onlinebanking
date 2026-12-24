<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="title" required="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<!doctype html>
<html lang="en">
  <head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${title}"/></title>
    <link rel="stylesheet" href="${root}/static/styles.css">
    <script src="${root}/static/app.js" defer></script>
  </head>
  <body>
    <header class="site-header">
      <div class="container header-inner">
        <div class="brand">
          <a href="${root}/" class="logo">KDBank</a>
          <span class="tag">Secure. Simple. Smart.</span>
        </div>
        <nav class="nav" aria-label="Main">
          <c:choose>
            <c:when test="${not empty user}">
              <a href="${root}/dashboard">Dashboard</a>
              <a href="${root}/statement">Statement</a>
              <a href="${root}/payees">Payees</a>
              <a href="${root}/profile">Profile</a>
              <c:if test="${user.admin()}"><a href="${root}/admin">Staff</a></c:if>
              <form action="${root}/logout" method="post">
                <input type="hidden" name="csrf" value="${csrf}">
                <button class="as-link" type="submit">Logout</button>
              </form>
            </c:when>
            <c:otherwise>
              <a href="${root}/login">Login</a>
              <a href="${root}/register">Register</a>
              <a href="${root}/dashboard">Dashboard</a>
            </c:otherwise>
          </c:choose>
        </nav>
      </div>
      <div class="brand-bar"></div>
    </header>
    <main>
      <jsp:doBody/>
    </main>
    <footer>
      <div class="container">
        <p>&copy; ${kd:year()} KDBank. All rights reserved.</p>
        <p class="muted-text">Student demo project, not a real bank. Please don't enter real personal details.</p>
      </div>
    </footer>
  </body>
</html>
