<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="title" required="true" %>
<%@ attribute name="tab" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!doctype html>
<html lang="en">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title><c:out value="${title}"/> | KDBank</title>
  <c:set var="root" value="${pageContext.request.contextPath}"/>
  <link rel="icon" href="${root}/static/icon.svg" type="image/svg+xml">
  <link rel="stylesheet" href="${root}/static/app.css">
  <script src="${root}/static/app.js" defer></script>
</head>
<body>
  <a class="skip" href="#main">Skip to content</a>
  <header class="bar">
    <div class="wrap bar-in">
      <a class="logo" href="${root}/">KDBank</a>
      <c:choose>
        <c:when test="${not empty user}">
          <nav aria-label="Main">
            <a href="${root}/dashboard"${tab eq 'home' ? ' aria-current="page"' : ''}>Accounts</a>
            <a href="${root}/transfer"${tab eq 'transfer' ? ' aria-current="page"' : ''}>Send money</a>
            <a href="${root}/statement"${tab eq 'statement' ? ' aria-current="page"' : ''}>Statement</a>
            <a href="${root}/payees"${tab eq 'payees' ? ' aria-current="page"' : ''}>Payees</a>
            <a href="${root}/profile"${tab eq 'profile' ? ' aria-current="page"' : ''}>Profile</a>
            <c:if test="${user.admin()}">
              <a href="${root}/admin"${tab eq 'admin' ? ' aria-current="page"' : ''}>Staff</a>
            </c:if>
          </nav>
          <form action="${root}/logout" method="post">
            <input type="hidden" name="csrf" value="${csrf}">
            <button class="plain" type="submit">Log out</button>
          </form>
        </c:when>
        <c:otherwise>
          <nav aria-label="Main">
            <a href="${root}/login"${tab eq 'login' ? ' aria-current="page"' : ''}>Log in</a>
            <a href="${root}/register"${tab eq 'register' ? ' aria-current="page"' : ''}>Open an account</a>
          </nav>
        </c:otherwise>
      </c:choose>
    </div>
  </header>
  <main id="main" class="wrap">
    <c:if test="${not empty sessionScope.flashSuccess}">
      <p class="note good" role="status"><c:out value="${sessionScope.flashSuccess}"/></p>
      <c:remove var="flashSuccess" scope="session"/>
    </c:if>
    <c:if test="${not empty sessionScope.flashError}">
      <p class="note bad" role="alert"><c:out value="${sessionScope.flashError}"/></p>
      <c:remove var="flashError" scope="session"/>
    </c:if>
    <c:if test="${not empty error}">
      <p class="note bad" role="alert"><c:out value="${error}"/></p>
    </c:if>
    <jsp:doBody/>
  </main>
  <footer class="wrap">
    <p>KDBank is a student project. No real money or bank is involved.</p>
  </footer>
</body>
</html>
