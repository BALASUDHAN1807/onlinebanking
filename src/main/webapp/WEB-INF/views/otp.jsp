<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="Enter OTP">
  <div class="container">
    <div class="card narrow">
      <h1>One-Time Password</h1>
      <c:choose>
        <c:when test="${not empty demoCode}"><p class="good">Your OTP is: <span id="demo-code">${demoCode}</span> (sms not sent)</p></c:when>
        <c:otherwise><p class="good">An OTP has been sent to your mobile number.</p></c:otherwise>
      </c:choose>
      <form action="${root}/otp" method="post">
        <input type="hidden" name="csrf" value="${csrf}">
        <input type="text" name="code" placeholder="6-digit OTP" aria-label="6-digit OTP" inputmode="numeric" pattern="[0-9]{6}" maxlength="6" title="6 digits" autocomplete="one-time-code" required>
        <button type="submit">Verify</button>
      </form>
      <t:messages/>
      <form action="${root}/otp/resend" method="post" class="spaced">
        <input type="hidden" name="csrf" value="${csrf}">
        <button class="as-link" type="submit">Send a new OTP</button>
      </form>
    </div>
  </div>
</t:page>
