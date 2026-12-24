<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="Send money" tab="transfer">
  <h1>Send money</h1>
  <form action="${root}/transfer" method="post" class="stack narrow">
    <input type="hidden" name="csrf" value="${csrf}">
    <input type="hidden" name="requestId" value="${kd:requestId()}">
    <label>From
      <select name="from">
        <c:forEach var="a" items="${accounts}">
          <option value="${a.id()}"${fromId eq a.id() ? ' selected' : ''}>${a.typeName()}, ${kd:money(a.balance())}</option>
        </c:forEach>
      </select>
    </label>
    <label>To
      <select name="to" required>
        <option value="">Choose who to pay</option>
        <c:if test="${not empty payees}">
          <optgroup label="Payees">
            <c:forEach var="p" items="${payees}">
              <option value="${p.accountNumber()}"${param.to eq p.accountNumber() ? ' selected' : ''}><c:out value="${p.nickname()}"/> (<c:out value="${p.holderName()}"/>)</option>
            </c:forEach>
          </optgroup>
        </c:if>
        <optgroup label="Your own accounts">
          <c:forEach var="a" items="${accounts}">
            <option value="${a.number()}"${param.to eq a.number() ? ' selected' : ''}>${a.typeName()}</option>
          </c:forEach>
        </optgroup>
      </select>
      <small>To pay someone new, <a href="${root}/payees">add them as a payee</a> first.</small>
    </label>
    <label>Amount in rupees
      <input name="amount" value="<c:out value='${param.amount}'/>" inputmode="decimal" autocomplete="off" required>
    </label>
    <label>Note (optional)
      <input name="note" value="<c:out value='${param.note}'/>" maxlength="80" autocomplete="off">
      <small>Both of you will see this on your statements.</small>
    </label>
    <button type="submit">Send money</button>
  </form>
</t:page>
