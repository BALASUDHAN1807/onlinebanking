<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="Profile" tab="profile">
  <h1>Profile</h1>
  <div class="split">
    <section>
      <dl class="facts sheet">
        <div><dt>Full name</dt><dd><c:out value="${user.fullName()}"/></dd></div>
        <div><dt>Username</dt><dd><c:out value="${user.username()}"/></dd></div>
        <div><dt>Mobile number</dt><dd>+91 <c:out value="${user.phone()}"/></dd></div>
        <div><dt>Customer since</dt><dd>${kd:date(user.createdAt())}</dd></div>
      </dl>
      <h2>Recent security activity</h2>
      <ul class="events sheet">
        <c:forEach var="e" items="${activity}">
          <li><span>${kd:words(e.event())}<c:if test="${not empty e.detail()}"><small><c:out value="${e.detail()}"/></small></c:if></span>
            <time>${kd:dateTime(e.createdAt())}</time></li>
        </c:forEach>
      </ul>
      <p>Something here that wasn't you? Change your password.</p>
    </section>
    <aside class="side">
      <h2>Email</h2>
      <form action="${root}/profile/email" method="post" class="stack">
        <input type="hidden" name="csrf" value="${csrf}">
        <label>Email address
          <input type="email" name="email" value="<c:out value='${user.email()}'/>" maxlength="100" autocomplete="email">
        </label>
        <button type="submit" class="second">Save email</button>
      </form>
      <h2>Password</h2>
      <form action="${root}/profile/password" method="post" class="stack">
        <input type="hidden" name="csrf" value="${csrf}">
        <label>Current password <input type="password" name="current" autocomplete="current-password" required></label>
        <label>New password
          <input type="password" name="next" minlength="10" maxlength="128" autocomplete="new-password" required>
          <small>At least 10 characters.</small>
        </label>
        <label>New password again <input type="password" name="confirm" minlength="10" maxlength="128" autocomplete="new-password" required></label>
        <button type="submit" class="second">Change password</button>
      </form>
    </aside>
  </div>
</t:page>
