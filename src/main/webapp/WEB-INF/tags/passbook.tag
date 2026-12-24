<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="lines" required="true" type="java.util.List" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<table class="ledger">
  <thead>
    <tr>
      <th scope="col">Date</th>
      <th scope="col">Particulars</th>
      <th scope="col" class="num">Money out</th>
      <th scope="col" class="num">Money in</th>
      <th scope="col" class="num">Balance</th>
    </tr>
  </thead>
  <tbody>
    <c:forEach var="t" items="${lines}">
      <tr>
        <td class="when">${kd:date(t.createdAt())}</td>
        <td class="what">
          <c:out value="${t.particulars()}"/>
          <small><c:if test="${not empty t.note()}"><span><c:out value="${t.note()}"/></span> </c:if>${t.reference()}</small>
        </td>
        <td class="num out">${t.credit() ? '' : kd:money(t.amount())}</td>
        <td class="num in">${t.credit() ? kd:money(t.amount()) : ''}</td>
        <td class="num left">${kd:money(t.balanceAfter())}</td>
      </tr>
    </c:forEach>
  </tbody>
</table>
