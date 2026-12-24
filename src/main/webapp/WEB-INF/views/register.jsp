<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="KDBank Register">
  <div class="container">
    <div class="card medium">
      <h1>Create your KDBank account</h1>
      <form action="${root}/register" method="post">
        <input type="hidden" name="csrf" value="${csrf}">
        <input type="text" name="username" value="<c:out value='${param.username}'/>" placeholder="Username" aria-label="Username" minlength="4" maxlength="30" autocomplete="username" autocapitalize="none" required>
        <input type="text" name="fullName" value="<c:out value='${param.fullName}'/>" placeholder="Full name" aria-label="Full name" maxlength="80" autocomplete="name" required>
        <input type="text" name="phone" value="<c:out value='${param.phone}'/>" placeholder="Mobile number" aria-label="Mobile number" inputmode="numeric" pattern="[6-9][0-9]{9}" maxlength="10" title="10 digits, without +91" autocomplete="tel-national" required>
        <input type="email" name="email" value="<c:out value='${param.email}'/>" placeholder="Email (optional)" aria-label="Email (optional)" maxlength="100" autocomplete="email">
        <input type="password" name="password" placeholder="Password (at least 10 characters)" aria-label="Password, at least 10 characters" minlength="10" maxlength="128" autocomplete="new-password" required>
        <input type="password" name="confirm" placeholder="Password again" aria-label="Password again" minlength="10" maxlength="128" autocomplete="new-password" required>
        <button type="submit">Register</button>
      </form>
      <t:messages/>
      <p class="spaced"><a href="${root}/login">Back to login</a></p>
    </div>
  </div>
</t:page>
