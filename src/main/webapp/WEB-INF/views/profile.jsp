<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="KDBank Profile">
  <div class="container page">
    <div class="grid">
      <div>
        <div class="card">
          <h1>Profile</h1>
          <t:messages/>
          <table class="lines">
            <tr><th scope="row">Full name</th><td class="txs"><c:out value="${user.fullName()}"/></td></tr>
            <tr><th scope="row">Username</th><td><c:out value="${user.username()}"/></td></tr>
            <tr><th scope="row">Mobile number</th><td><c:out value="${user.phone()}"/></td></tr>
            <tr><th scope="row">Customer since</th><td>${kd:date(user.createdAt())}</td></tr>
          </table>
        </div>
        <div class="card">
          <h2 class="sub">Recent security activity</h2>
          <ul>
            <c:forEach var="e" items="${activity}">
              <li>${kd:words(e.event())}<c:if test="${not empty e.detail()}"> (<c:out value="${e.detail()}"/>)</c:if> on ${kd:dateTime(e.createdAt())}</li>
            </c:forEach>
          </ul>
          <p>If something here wasn't you, change your password.</p>
        </div>
      </div>
      <div>
        <div class="card">
          <h2 class="sub">Email</h2>
          <form action="${root}/profile/email" method="post">
            <input type="hidden" name="csrf" value="${csrf}">
            <label for="email">Email address</label>
            <input type="email" name="email" id="email" value="<c:out value='${user.email()}'/>" maxlength="100" autocomplete="email">
            <button type="submit">Save email</button>
          </form>
        </div>
        <div class="card">
          <h2 class="sub">Password</h2>
          <form action="${root}/profile/password" method="post">
            <input type="hidden" name="csrf" value="${csrf}">
            <label for="current">Current password</label>
            <input type="password" name="current" id="current" autocomplete="current-password" required>
            <label for="next">New password (at least 10 characters)</label>
            <input type="password" name="next" id="next" minlength="10" maxlength="128" autocomplete="new-password" required>
            <label for="confirm">New password again</label>
            <input type="password" name="confirm" id="confirm" minlength="10" maxlength="128" autocomplete="new-password" required>
            <button type="submit">Change password</button>
          </form>
        </div>
      </div>
    </div>
  </div>
</t:page>
