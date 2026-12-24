<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ taglib prefix="kd" uri="/WEB-INF/kdbank.tld" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<c:set var="root" value="${pageContext.request.contextPath}"/>
<t:page title="KDBank Dashboard">
  <div class="container page">
    <div class="card">
      <div class="welcome">
        <div>
          <h1>Welcome, <c:out value="${user.fullName()}"/>!</h1>
          <div class="muted">Phone: <c:out value="${user.phone()}"/> | Email: <c:out value="${user.email()}" default="not given"/></div>
        </div>
        <div class="top-actions">
          <form action="${root}/logout" method="post">
            <input type="hidden" name="csrf" value="${csrf}">
            <button class="as-link" type="submit">Logout</button>
          </form>
        </div>
      </div>
      <t:messages/>
    </div>

    <div class="grid wide">
      <div>
        <div class="card">
          <h2 class="sub">Accounts</h2>
          <table class="accounts">
            <tr><th>Account No</th><th>Type</th><th>Balance</th><th>Actions</th></tr>
            <c:forEach var="a" items="${accounts}">
              <tr>
                <td>${a.number()}</td>
                <td>${a.type()}<c:if test="${a.frozen()}"><span class="stamp">FROZEN</span></c:if></td>
                <td class="balance">${kd:money(a.balance())}</td>
                <td class="actions">
                  <form action="${root}/deposit" method="post" class="inline">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="requestId" value="${kd:requestId()}">
                    <input type="hidden" name="account" value="${a.id()}">
                    <input class="amt" type="text" name="amount" placeholder="Amt" aria-label="Amount to deposit, ${a.type()}" inputmode="decimal" autocomplete="off" required ${a.frozen() ? 'disabled' : ''}>
                    <button type="submit" ${a.frozen() ? 'disabled' : ''}>Deposit</button>
                  </form>
                  <form action="${root}/withdraw" method="post" class="inline">
                    <input type="hidden" name="csrf" value="${csrf}">
                    <input type="hidden" name="requestId" value="${kd:requestId()}">
                    <input type="hidden" name="account" value="${a.id()}">
                    <input class="amt" type="text" name="amount" placeholder="Amt" aria-label="Amount to withdraw, ${a.type()}" inputmode="decimal" autocomplete="off" required ${a.frozen() ? 'disabled' : ''}>
                    <button type="submit" ${a.frozen() ? 'disabled' : ''}>Withdraw</button>
                  </form>
                </td>
              </tr>
              <tr><td colspan="4" class="txs">
                <b>Recent Transactions:</b>
                <ul>
                  <c:forEach var="t" items="${transactions[a.id()]}">
                    <li>${t.credit() ? 'CREDIT ' : 'DEBIT '} ${kd:money(t.amount())} on ${kd:dateTime(t.createdAt())}<br>
                      <span class="muted-text"><c:out value="${t.particulars()}"/><c:if test="${not empty t.note()}">: <c:out value="${t.note()}"/></c:if></span></li>
                  </c:forEach>
                </ul>
                <a href="${root}/statement?account=${a.id()}">Full statement<span class="unseen"> for ${a.number()}</span></a>
              </td></tr>
            </c:forEach>
          </table>
        </div>
      </div>

      <div>
        <div class="card">
          <h2 class="sub">Transfer Money</h2>
          <form action="${root}/transfer" method="post">
            <input type="hidden" name="csrf" value="${csrf}">
            <input type="hidden" name="requestId" value="${kd:requestId()}">
            <label for="from">From</label>
            <select name="from" id="from">
              <c:forEach var="a" items="${accounts}">
                <option value="${a.id()}">${a.number()} (${kd:money(a.balance())})</option>
              </c:forEach>
            </select>
            <label for="to">To (choose an account or enter destination account number)</label>
            <select name="to" id="to">
              <option value="">-- Select account --</option>
              <c:forEach var="a" items="${accounts}">
                <option value="${a.number()}">${a.number()} (${a.type()})</option>
              </c:forEach>
              <c:forEach var="p" items="${payees}">
                <option value="${p.accountNumber()}"><c:out value="${p.nickname()}"/> (<c:out value="${p.holderName()}"/>)</option>
              </c:forEach>
            </select>
            <div class="spaced">
              <input type="text" name="toNumber" placeholder="Or enter destination account number" aria-label="Destination account number" inputmode="numeric" maxlength="14" autocomplete="off">
            </div>
            <label for="amount">Amount</label>
            <input type="text" name="amount" id="amount" inputmode="decimal" autocomplete="off" required>
            <label for="note">Note (optional)</label>
            <input type="text" name="note" id="note" maxlength="80" autocomplete="off">
            <button type="submit">Transfer</button>
          </form>
        </div>
      </div>
    </div>
  </div>
</t:page>
