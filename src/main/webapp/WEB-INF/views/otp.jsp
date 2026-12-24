<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="Enter your code" tab="login">
  <div class="entry">
    <div class="book" aria-hidden="true">
      <span class="book-name">KDBank</span>
      <span class="book-kind">Passbook</span>
    </div>
    <div>
      <h1>Enter your code</h1>
      <p class="lead">We sent a 6-digit code to your mobile number. It works for 5 minutes.</p>
      <c:if test="${not empty demoCode}">
        <p class="note demo">Demo mode is on, so no SMS was sent. Your code is <strong id="demo-code">${demoCode}</strong>.</p>
      </c:if>
      <form action="${root}/otp" method="post" class="stack">
        <input type="hidden" name="csrf" value="${csrf}">
        <label>Code
          <input class="code" name="code" inputmode="numeric" pattern="[0-9]{6}" maxlength="6" title="6 digits" autocomplete="one-time-code" required autofocus>
        </label>
        <button type="submit">Log in</button>
      </form>
      <form action="${root}/otp/resend" method="post">
        <input type="hidden" name="csrf" value="${csrf}">
        <button class="link" type="submit">Send a new code</button>
      </form>
    </div>
  </div>
</t:page>
