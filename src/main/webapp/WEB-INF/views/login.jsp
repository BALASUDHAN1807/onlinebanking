<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="KDBank Login">
  <div class="container">
    <div class="card narrow">
      <h1>Login with OTP</h1>
      <p class="muted">Enter your registered mobile number and password to receive a one-time password.</p>
      <form action="${root}/login" method="post">
        <input type="hidden" name="csrf" value="${csrf}">
        <input type="text" name="login" value="<c:out value='${param.login}'/>" placeholder="Enter phone number or username" aria-label="Phone number or username" autocomplete="username" autocapitalize="none" required>
        <input type="password" name="password" placeholder="Password" aria-label="Password" autocomplete="current-password" required>
        <button type="submit">Get OTP</button>
      </form>
      <t:messages/>
      <p class="spaced"><a href="${root}/register">Create an account</a></p>
    </div>
  </div>
</t:page>
