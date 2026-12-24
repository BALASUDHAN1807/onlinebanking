<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="KDBank Payees">
  <div class="container page">
    <div class="grid">
      <div>
        <div class="card">
          <h1>Payees</h1>
          <t:messages/>
          <c:choose>
            <c:when test="${empty payees}"><p>No payees yet. Add an account you pay often, and it will appear in the transfer list.</p></c:when>
            <c:otherwise>
              <div class="scroll" role="region" aria-label="Payees" tabindex="0">
              <table class="lines">
                <tr><th>Nickname</th><th>Account holder</th><th>Account No</th><th>Actions</th></tr>
                <c:forEach var="p" items="${payees}">
                  <tr>
                    <td><c:out value="${p.nickname()}"/></td>
                    <td><c:out value="${p.holderName()}"/></td>
                    <td>${p.accountNumber()}</td>
                    <td><form action="${root}/payees/remove" method="post">
                      <input type="hidden" name="csrf" value="${csrf}">
                      <input type="hidden" name="payee" value="${p.id()}">
                      <button class="as-link" type="submit">Remove<span class="unseen"> <c:out value="${p.nickname()}"/></span></button>
                    </form></td>
                  </tr>
                </c:forEach>
              </table>
              </div>
            </c:otherwise>
          </c:choose>
        </div>
      </div>
      <div>
        <div class="card">
          <h2 class="sub">Add Payee</h2>
          <form action="${root}/payees" method="post">
            <input type="hidden" name="csrf" value="${csrf}">
            <label for="number">Account number (12 digits)</label>
            <input type="text" name="number" id="number" value="<c:out value='${param.number}'/>" inputmode="numeric" maxlength="14" autocomplete="off" required>
            <label for="nickname">Nickname</label>
            <input type="text" name="nickname" id="nickname" value="<c:out value='${param.nickname}'/>" maxlength="40" autocomplete="off" required>
            <button type="submit">Add payee</button>
          </form>
        </div>
      </div>
    </div>
  </div>
</t:page>
