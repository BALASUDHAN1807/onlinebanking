<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="KDBank Staff">
  <div class="container page">
  <div class="card">
  <h1>Customers</h1>
  <t:messages/>
  <div class="scroll" role="region" aria-label="Customer list" tabindex="0">
    <table class="lines">
      <thead><tr><th scope="col">Customer</th><th scope="col">Mobile</th><th scope="col">Login</th><th scope="col">Accounts</th></tr></thead>
      <tbody>
        <c:forEach var="k" items="${customers}">
          <tr>
            <td><strong><c:out value="${k.user().fullName()}"/></strong><br><span class="muted-text"><c:out value="${k.user().username()}"/>${k.user().admin() ? ', staff' : ''}</span></td>
            <td><c:out value="${k.user().phone()}"/></td>
            <td>
              <c:choose>
                <c:when test="${k.locked()}">
                  <form action="${root}/admin/unlock" method="post">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="customer" value="${k.user().id()}">
                    Locked <button class="as-link" type="submit">Unlock</button>
                  </form>
                </c:when>
                <c:otherwise>Working</c:otherwise>
              </c:choose>
            </td>
            <td>
              <c:forEach var="a" items="${k.accounts()}">
                <form action="${root}/admin/${a.frozen() ? 'unfreeze' : 'freeze'}" method="post" class="line">
                  <input type="hidden" name="csrf" value="${csrf}">
                  <input type="hidden" name="account" value="${a.id()}">
                  <span>${a.type()}, ${a.number()}</span>
                  <button class="as-link" type="submit">${a.frozen() ? 'Unfreeze' : 'Freeze'}<span class="unseen"> ${a.number()}</span></button>
                </form>
              </c:forEach>
            </td>
          </tr>
        </c:forEach>
      </tbody>
    </table>
  </div>
  </div>
  <div class="card">
  <h2 class="sub">Audit log</h2>
  <div class="scroll" role="region" aria-label="Audit log" tabindex="0">
    <table class="lines">
      <thead><tr><th scope="col">When</th><th scope="col">Who</th><th scope="col">Event</th><th scope="col">Detail</th><th scope="col">IP address</th></tr></thead>
      <tbody>
        <c:forEach var="e" items="${events}">
          <tr><td>${kd:dateTime(e.createdAt())}</td><td><c:out value="${e.username()}"/></td><td>${kd:words(e.event())}</td><td><c:out value="${e.detail()}"/></td><td><c:out value="${e.ip()}"/></td></tr>
        </c:forEach>
      </tbody>
    </table>
  </div>
  </div>
  </div>
</t:page>
