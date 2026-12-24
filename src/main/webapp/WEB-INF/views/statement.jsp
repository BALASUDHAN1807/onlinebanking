<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="KDBank Statement">
  <div class="container page">
    <div class="card">
      <h1>Statement</h1>
      <form action="${root}/statement" method="get" class="filter">
        <div><label for="account">Account</label>
          <select name="account" id="account">
            <c:forEach var="a" items="${accounts}">
              <option value="${a.id()}"${a.id() eq account.id() ? ' selected' : ''}>${a.number()} (${a.type()})</option>
            </c:forEach>
          </select></div>
        <div><label for="from">From</label> <input type="date" name="from" id="from" value="${from}"></div>
        <div><label for="to">To</label> <input type="date" name="to" id="to" value="${to}"></div>
        <button type="submit">Show</button>
      </form>
    </div>
    <c:set var="query" value="account=${account.id()}&amp;from=${from}&amp;to=${to}"/>
    <div class="card">
      <c:choose>
        <c:when test="${empty lines}"><p>No transactions in this period. Choose an earlier start date to see more.</p></c:when>
        <c:otherwise>
          <div class="scroll" role="region" aria-label="Transactions" tabindex="0">
          <table class="lines">
            <tr><th>Date</th><th>Particulars</th><th class="num">Debit</th><th class="num">Credit</th><th class="num">Balance</th></tr>
            <c:forEach var="t" items="${lines}">
              <tr>
                <td>${kd:dateTime(t.createdAt())}</td>
                <td><c:out value="${t.particulars()}"/><br><span class="muted-text">${t.reference()}<c:if test="${not empty t.note()}">, <c:out value="${t.note()}"/></c:if></span></td>
                <td class="num">${t.credit() ? '' : kd:money(t.amount())}</td>
                <td class="num">${t.credit() ? kd:money(t.amount()) : ''}</td>
                <td class="num">${kd:money(t.balanceAfter())}</td>
              </tr>
            </c:forEach>
          </table>
          </div>
        </c:otherwise>
      </c:choose>
      <p class="links">
        <c:if test="${page gt 1}"><a href="${root}/statement?${query}&amp;page=${page - 1}">Newer</a></c:if>
        <c:if test="${hasOlder}"><a href="${root}/statement?${query}&amp;page=${page + 1}">Older</a></c:if>
        <a href="${root}/statement/download?${query}&amp;format=pdf">Download PDF</a>
        <a href="${root}/statement/download?${query}&amp;format=csv">Download CSV</a>
      </p>
    </div>
  </div>
</t:page>
