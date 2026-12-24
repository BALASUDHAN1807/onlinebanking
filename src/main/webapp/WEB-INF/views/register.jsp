<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="Open an account" tab="register">
  <div class="entry">
    <div class="book" aria-hidden="true">
      <span class="book-name">KDBank</span>
      <span class="book-kind">Passbook</span>
    </div>
    <div>
      <h1>Open an account</h1>
      <p class="lead">You get a savings and a current account, with practice money already in them.</p>
      <form action="${root}/register" method="post" class="stack">
        <input type="hidden" name="csrf" value="${csrf}">
        <label>Full name
          <input name="fullName" value="<c:out value='${param.fullName}'/>" maxlength="80" autocomplete="name" required>
        </label>
        <label>Mobile number
          <input name="phone" value="<c:out value='${param.phone}'/>" inputmode="numeric" maxlength="10" pattern="[6-9][0-9]{9}" title="10 digits, without +91" autocomplete="tel-national" required>
          <small>10 digits, without +91. Your login codes go here.</small>
        </label>
        <label>Email (optional)
          <input name="email" value="<c:out value='${param.email}'/>" type="email" maxlength="100" autocomplete="email">
        </label>
        <label>Username
          <input name="username" value="<c:out value='${param.username}'/>" minlength="4" maxlength="30" autocomplete="username" autocapitalize="none" required>
        </label>
        <label>Password
          <input type="password" name="password" minlength="10" maxlength="128" autocomplete="new-password" required>
          <small>At least 10 characters.</small>
        </label>
        <label>Password again
          <input type="password" name="confirm" minlength="10" maxlength="128" autocomplete="new-password" required>
        </label>
        <button type="submit">Open account</button>
      </form>
      <p>Already have one? <a href="${root}/login">Log in</a></p>
    </div>
  </div>
</t:page>
