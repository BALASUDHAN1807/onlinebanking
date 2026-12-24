<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="Payees" tab="payees">
  <h1>Payees</h1>
  <div class="split">
    <section>
      <c:choose>
        <c:when test="${empty payees}">
          <p class="empty sheet">No payees yet. Add someone's KDBank account number to send them money.</p>
        </c:when>
        <c:otherwise>
          <ul class="people sheet">
            <c:forEach var="p" items="${payees}">
              <li>
                <div>
                  <strong><c:out value="${p.nickname()}"/></strong>
                  <small>Account holder <c:out value="${p.holderName()}"/>, ${kd:number(p.accountNumber())}</small>
                </div>
                <form action="${root}/payees/remove" method="post">
                  <input type="hidden" name="csrf" value="${csrf}">
                  <input type="hidden" name="payee" value="${p.id()}">
                  <button class="link" type="submit">Remove<span class="unseen"> <c:out value="${p.nickname()}"/></span></button>
                </form>
              </li>
            </c:forEach>
          </ul>
        </c:otherwise>
      </c:choose>
    </section>
    <aside class="side">
      <h2>Add a payee</h2>
      <form action="${root}/payees" method="post" class="stack">
        <input type="hidden" name="csrf" value="${csrf}">
        <label>Account number
          <input name="number" value="<c:out value='${param.number}'/>" inputmode="numeric" maxlength="14" autocomplete="off" required>
          <small>12 digits</small>
        </label>
        <label>Nickname
          <input name="nickname" value="<c:out value='${param.nickname}'/>" maxlength="40" autocomplete="off" required>
        </label>
        <button type="submit">Add payee</button>
      </form>
    </aside>
  </div>
</t:page>
