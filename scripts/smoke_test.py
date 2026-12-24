#!/usr/bin/env python3
"""Uses a running KDBank like a browser would, then tries to break it.

Start the app with KDBANK_DEMO_MODE=true on a practice database, then run:
    python scripts/smoke_test.py http://localhost:8080/kdbank
It registers new customers, so don't point it at data you care about.
"""
import http.cookiejar
import random
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
import uuid

BASE = (sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080/kdbank").rstrip("/")
PASSWORD = "a long enough one"
failures = 0


class Browser:
    def __init__(self):
        self.jar = http.cookiejar.CookieJar()
        self.http = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(self.jar))
        self.html = ""

    def open(self, path, data=None):
        body = urllib.parse.urlencode(data).encode() if data is not None else None
        try:
            res = self.http.open(BASE + path, body)
        except urllib.error.HTTPError as e:
            res = e
        self.raw = res.read()
        self.html = self.raw.decode("utf-8", "replace")
        self.headers = res.headers
        self.url = res.geturl()
        return res.status

    def field(self, name):
        found = re.search(rf'name="{name}" value="([^"]*)"', self.html)
        return found.group(1) if found else ""

    def post(self, path, page, **data):
        """Opens the page first, so the form's hidden fields are the real ones."""
        self.open(page)
        data.setdefault("csrf", self.field("csrf"))
        data.setdefault("requestId", str(uuid.uuid4()))
        return self.open(path, data)

    def session_id(self):
        return next((c.value for c in self.jar if c.name == "JSESSIONID"), None)


def check(name, ok):
    global failures
    print(("ok    " if ok else "FAIL  ") + name)
    failures += not ok


def join(full_name):
    b = Browser()
    b.username = "t" + uuid.uuid4().hex[:12]
    phone = "9" + "".join(random.choice("0123456789") for _ in range(9))
    b.post("/register", "/register", username=b.username, fullName=full_name, phone=phone, email="",
           password=PASSWORD, confirm=PASSWORD)
    check(f"{full_name[:12]!r} can register", "Your accounts are open" in b.html)
    b.post("/login", "/login", login=b.username, password=PASSWORD)
    before = b.session_id()
    code = re.search(r'id="demo-code">(\d{6})<', b.html)
    if not code:
        sys.exit("No code on the page. Is KDBANK_DEMO_MODE=true?")
    b.post("/otp", "/otp", code=code.group(1))
    check("password and code log in", b.url.endswith("/dashboard"))
    check("session id changes at login", b.session_id() != before)
    b.ids = list(dict.fromkeys(re.findall(r'name="account" value="(\d+)"', b.html)))
    b.open("/statement")
    b.numbers = [n.replace(" ", "") for n in re.findall(r"\b\d{12}\b", b.html)]
    return b


def balance(b, index=0):
    b.open("/dashboard")
    return re.findall(r'class="balance">(.*?)<', b.html)[index]


asha = join("Asha K")
ravi = join("Ravi <script>alert(1)</script>")

check("a name can't inject a script", "<script>alert" not in (ravi.open("/dashboard") and ravi.html))
check("the rupee sign is correct", balance(asha) == "\u20b91,000.00")

asha.post("/deposit", "/dashboard", account=asha.ids[0], amount="500")
check("deposit", balance(asha) == "\u20b91,500.00")
asha.post("/withdraw", "/dashboard", account=asha.ids[0], amount="200")
check("withdraw", balance(asha) == "\u20b91,300.00")
asha.post("/withdraw", "/dashboard", account=asha.ids[0], amount="99999")
check("overdraft shows a clear message", "Not enough money" in asha.html)
asha.post("/payees", "/payees", number=ravi.numbers[0], nickname="Ravi")
check("add payee", "Payee added" in asha.html and "<script>alert" not in asha.html)
asha.post("/transfer", "/dashboard", **{"from": asha.ids[0], "toNumber": ravi.numbers[0], "amount": "300", "note": "\u0bb5\u0bbe\u0b9f\u0b95\u0bc8"})
check("transfer", balance(asha) == "\u20b91,000.00" and balance(ravi) == "\u20b91,300.00")
ravi.open("/statement")
check("note in Tamil survives", "\u0bb5\u0bbe\u0b9f\u0b95\u0bc8" in ravi.html)
form = str(uuid.uuid4())
for _ in range(2):
    asha.post("/deposit", "/dashboard", account=asha.ids[0], amount="50", requestId=form)
check("the same form sent twice counts once", balance(asha) == "\u20b91,050.00")

asha.post("/withdraw", "/dashboard", account=asha.ids[0], amount="50", requestId=form)
check("a used form can't claim another payment", "already used" in asha.html and balance(asha) == "\u20b91,050.00")

for path in ("/dashboard", "/statement", "/payees", "/profile", "/statement?from=x&to=y&page=-4", "/statement?from=abc"):
    check(f"{path} opens", asha.open(path) == 200)
check("PDF statement", asha.open("/statement/download?format=pdf") == 200 and asha.raw.startswith(b"%PDF"))
check("CSV statement", asha.open("/statement/download?format=csv") == 200 and "Cash deposit" in asha.html)

# Attacks. The first four worked on version 1.
stranger = Browser()
check("not logged in: transfer refused", stranger.open("/transfer", {"from": asha.ids[0], "to": ravi.numbers[0], "amount": "1"}) == 403)
stranger.post("/withdraw", "/login", account=asha.ids[0], amount="1")
check("not logged in, with a token: sent to login", stranger.url.endswith("/login"))
ravi.post("/withdraw", "/dashboard", account=asha.ids[0], amount="1")
check("someone else's account: refused", "not available" in ravi.html)
asha.post("/transfer", "/dashboard", **{"from": asha.ids[0], "to": ravi.numbers[0], "amount": "-500"})
check("negative amount: refused", "above zero" in asha.html)
check("someone else's statement: not found", ravi.open(f"/statement?account={asha.ids[0]}") == 404)
check("someone else's PDF: not found", ravi.open(f"/statement/download?format=pdf&account={asha.ids[0]}") == 404)
check("missing token: refused", asha.open("/deposit", {"account": asha.ids[0], "amount": "1", "requestId": str(uuid.uuid4())}) == 403)
check("customers can't see the staff page", asha.open("/admin") == 404)
check("customers can't post staff actions", asha.post("/admin/freeze", "/dashboard", account=ravi.ids[0]) == 404)
check("page templates aren't reachable", asha.open("/WEB-INF/views/admin.jsp") == 404)
check("errors don't show code", asha.open("/deposit") == 405 and "Exception" not in asha.html)
asha.open("/login?x=" + "A" * 20000)
check("a broken request doesn't show the server's insides", "Exception" not in asha.html and "Apache Tomcat/" not in asha.html)
check("nothing moved", balance(asha) == "\u20b91,050.00" and balance(ravi) == "\u20b91,300.00")

guesser = Browser()
guesser.post("/login", "/login", login=asha.username, password=PASSWORD)
real = re.search(r'id="demo-code">(\d{6})<', guesser.html).group(1)
wrong = "000000" if real != "000000" else "000001"
for _ in range(5):
    guesser.post("/otp", "/otp", code=wrong)
guesser.post("/otp", "/otp", code=real)
check("the right code fails after 5 wrong ones", guesser.url.endswith("/login"))
guesser.post("/login", "/login", login=asha.username, password=PASSWORD)
check("login is then locked", "don&#039;t match" in guesser.html or "don't match" in guesser.html)

ravi.post("/logout", "/dashboard")
check("log out", ravi.url.endswith("/login") and "logged out" in ravi.html)
ravi.open("/dashboard")
check("the dashboard is closed after logout", ravi.url.endswith("/login"))

print("\nAll checks passed." if not failures else f"\n{failures} checks failed.")
sys.exit(1 if failures else 0)
