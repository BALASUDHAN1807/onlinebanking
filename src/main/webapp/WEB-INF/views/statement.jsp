<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="Statement" tab="statement">
  <h1>Statement</h1>
  <form action="${root}/statement" method="get" class="filter">
    <label>Account
      <select name="account">
        <c:forEach var="a" items="${accounts}">
          <option value="${a.id()}"${a.id() eq account.id() ? ' selected' : ''}>${a.typeName()}, ${kd:number(a.number())}</option>
        </c:forEach>
      </select>
    </label>
    <label>From <input type="date" name="from" value="${from}"></label>
    <label>To <input type="date" name="to" value="${to}"></label>
    <button type="submit">Show</button>
  </form>
  <c:set var="query" value="account=${account.id()}&amp;from=${from}&amp;to=${to}"/>
  <section class="passbook">
    <c:choose>
      <c:when test="${empty lines}">
        <p class="empty">Nothing in this period. Choose an earlier start date to see more.</p>
      </c:when>
      <c:otherwise>
        <t:passbook lines="${lines}"/>
      </c:otherwise>
    </c:choose>
  </section>
  <div class="pager">
    <c:if test="${page gt 1}"><a href="${root}/statement?${query}&amp;page=${page - 1}">Newer</a></c:if>
    <c:if test="${hasOlder}"><a href="${root}/statement?${query}&amp;page=${page + 1}">Older</a></c:if>
    <span class="files">
      <a href="${root}/statement/download?${query}&amp;format=pdf">Download PDF</a>
      <a href="${root}/statement/download?${query}&amp;format=csv">Download CSV</a>
    </span>
  </div>
</t:page>
