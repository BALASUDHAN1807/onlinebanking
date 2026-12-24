<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="Accounts" tab="home">
  <h1>Hello, <c:out value="${user.fullName()}"/></h1>
  <div class="split">
    <section class="passbook" aria-label="${open.typeName()} account">
      <nav class="tabs" aria-label="Your accounts">
        <c:forEach var="a" items="${accounts}">
          <a href="${root}/dashboard?account=${a.id()}"${a.id() eq open.id() ? ' aria-current="true"' : ''}>${a.typeName()} <span>${kd:money(a.balance())}</span></a>
        </c:forEach>
      </nav>
      <div class="cover">
        <p class="holder">Account ${kd:number(open.number())}</p>
        <p class="balance">${kd:money(open.balance())}</p>
        <c:if test="${open.frozen()}"><p class="stamp">Frozen</p></c:if>
      </div>
      <t:passbook lines="${lines}"/>
      <p class="below"><a href="${root}/statement?account=${open.id()}">See the full statement</a></p>
    </section>

    <aside class="side">
      <a class="button wide" href="${root}/transfer?from=${open.id()}">Send money</a>
      <h2>Cash counter</h2>
      <p>For your ${open.typeName()} account. You can send or withdraw up to ₹1,00,000.00 a day.</p>
      <form method="post" action="${root}/deposit" class="stack">
        <input type="hidden" name="csrf" value="${csrf}">
        <input type="hidden" name="requestId" value="${kd:requestId()}">
        <input type="hidden" name="account" value="${open.id()}">
        <label>Amount in rupees
          <input name="amount" inputmode="decimal" autocomplete="off" required ${open.frozen() ? 'disabled' : ''}>
        </label>
        <div class="pair">
          <button type="submit" ${open.frozen() ? 'disabled' : ''}>Deposit</button>
          <button type="submit" class="second" formaction="${root}/withdraw" ${open.frozen() ? 'disabled' : ''}>Withdraw</button>
        </div>
      </form>
    </aside>
  </div>
</t:page>
