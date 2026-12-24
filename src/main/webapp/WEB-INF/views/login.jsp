<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="Log in" tab="login">
  <div class="entry">
    <div class="book" aria-hidden="true">
      <span class="book-name">KDBank</span>
      <span class="book-kind">Passbook</span>
    </div>
    <div>
      <h1>Log in</h1>
      <p class="lead">You'll need your password, then a code sent to your phone.</p>
      <form action="${root}/login" method="post" class="stack">
        <input type="hidden" name="csrf" value="${csrf}">
        <label>Username or mobile number
          <input name="login" value="<c:out value='${param.login}'/>" autocomplete="username" autocapitalize="none" required autofocus>
        </label>
        <label>Password
          <input type="password" name="password" autocomplete="current-password" required>
        </label>
        <button type="submit">Continue</button>
      </form>
      <p>New to KDBank? <a href="${root}/register">Open an account</a></p>
    </div>
  </div>
</t:page>
