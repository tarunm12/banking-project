"""Run only from smoke.py with the isolated test database."""
from secrets import token_hex

BASE = "http://127.0.0.1:4200/api"

def get(ctx, path):
    response = ctx.request.get(BASE + path)
    if response.status != 200:
        raise AssertionError(f"GET {path} returned {response.status}")
    return response.json()

def reject(ctx, label, path, body, expected):
    get(ctx, "/auth/csrf")
    token = next(c["value"] for c in ctx.cookies(BASE + path) if c["name"] == "XSRF-TOKEN")
    response = ctx.request.post(BASE + path, data=body, headers={"X-XSRF-TOKEN": token})
    if response.status not in expected:
        raise AssertionError(f"{label}: received HTTP {response.status}, expected {expected}")
    print(f"Rejected {label} (HTTP {response.status})", flush=True)

def check_rejections(page, browser):
    ctx = page.context
    accounts = get(ctx, "/accounts")
    if len(accounts) != 1 or str(accounts[0]["balance"]) != "80.15":
        raise AssertionError("Expected the isolated single-account fixture with 80.15")
    account = accounts[0]["accountId"]
    path = f"/accounts/{account}"
    history = get(ctx, path + "/transactions")
    if len(history) != 2:
        raise AssertionError("Expected two transactions before testing rejection")
    guest = browser.new_context()
    try:
        reject(guest, "duplicate registration", "/auth/register",
               {"username":"demobank", "password":token_hex(16)}, (409,))
    finally:
        guest.close()
    for label, endpoint, payload in [
        ("insufficient funds", path + "/withdrawals", {"amount":80.16}),
        ("negative deposit", path + "/deposits", {"amount":-1}),
        ("negative withdrawal", path + "/withdrawals", {"amount":-1}),
        ("same-account A2A", "/payments",
         {"type":"A2A","sourceAccountId":account,"targetAccountId":account,"amount":1}),
    ]:
        reject(ctx, label, endpoint, payload, (400,409,422))
        if get(ctx, "/accounts") != accounts or get(ctx, path + "/transactions") != history:
            raise AssertionError(f"Ledger changed after {label}")
    print("PASS: rejected requests left accounts and transaction history unchanged",flush=True)
