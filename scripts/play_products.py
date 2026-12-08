#!/usr/bin/env python3
"""Creates the products of the premium on Google Play (ADR-0007), through the Play Developer API.

    python3 scripts/play_products.py <service-account.json> convert    # the prices Google gives, nothing written
    python3 scripts/play_products.py <service-account.json> create     # the subscriptions, as drafts
    python3 scripts/play_products.py <service-account.json> activate   # their base plans, for sale
    python3 scripts/play_products.py <service-account.json> list       # the subscriptions and their state

The key is the one of the workflows' service account (PLAY_SERVICE_ACCOUNT_JSON), never committed.
The monetization calls were refused to it (403) whatever its rights on the app and the account, and
went through with the admin role, given for the time of the run and removed after: see
docs/Common/04_BUILD.md. `create` fails for a product that already exists. Needs `cryptography`.
"""
import base64
import json
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import padding

PACKAGE = "fr.skyle.escapy"
API = f"https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PACKAGE}"
# The VAT the prices of ADR-0007 include, in France
FRENCH_VAT = 1.2

BENEFITS_FR = ["10 scénarios gardés sans limite", "5 parties menées à la fois"]
BENEFITS_EN = ["10 scenarios kept with no time limit", "5 games run at once"]

# productId -> (listings, [(basePlanId, kind, period, price in euros with VAT)]); the server knows a
# purchase by its productId (firebase/functions/src/account/revenueCat.ts)
PRODUCTS = {
    "premium": (
        [
            {"languageCode": "fr-FR", "title": "Premium", "benefits": BENEFITS_FR,
             "description": "Gardez vos scénarios et menez plusieurs parties à la fois."},
            {"languageCode": "en-US", "title": "Premium", "benefits": BENEFITS_EN,
             "description": "Keep your scenarios and run several games at once."},
        ],
        [("monthly", "auto", "P1M", "1.99"), ("yearly", "auto", "P1Y", "14.99")],
    ),
    "event_pass": (
        [
            {"languageCode": "fr-FR", "title": "Pass événement", "benefits": BENEFITS_FR,
             "description": "Le premium pendant 7 jours, sans renouvellement."},
            {"languageCode": "en-US", "title": "Event pass", "benefits": BENEFITS_EN,
             "description": "Premium for 7 days, with no renewal."},
        ],
        [("week", "prepaid", "P1W", "0.99")],
    ),
}


def money(currency, amount):
    """A price of the API, from an amount such as 1.99."""
    cents = round(float(amount) * 100)
    return {"currencyCode": currency, "units": str(cents // 100), "nanos": (cents % 100) * 10_000_000}


def access_token(key):
    encode = lambda raw: base64.urlsafe_b64encode(raw).rstrip(b"=")
    now = int(time.time())
    header = encode(json.dumps({"alg": "RS256", "typ": "JWT"}).encode())
    claims = encode(json.dumps({
        "iss": key["client_email"], "scope": "https://www.googleapis.com/auth/androidpublisher",
        "aud": key["token_uri"], "iat": now, "exp": now + 1800,
    }).encode())
    private_key = serialization.load_pem_private_key(key["private_key"].encode(), password=None)
    signature = encode(private_key.sign(header + b"." + claims, padding.PKCS1v15(), hashes.SHA256()))
    body = urllib.parse.urlencode({
        "grant_type": "urn:ietf:params:oauth:grant-type:jwt-bearer",
        "assertion": (header + b"." + claims + b"." + signature).decode(),
    }).encode()
    return json.load(urllib.request.urlopen(key["token_uri"], body))["access_token"]


def call(token, method, path, body=None):
    data = json.dumps(body).encode() if body is not None else None
    request = urllib.request.Request(API + path, data=data, method=method, headers={
        "Authorization": f"Bearer {token}", "Content-Type": "application/json"})
    try:
        raw = urllib.request.urlopen(request).read()
        return json.loads(raw) if raw.strip() else {}
    except urllib.error.HTTPError as error:
        message = json.loads(error.read() or b"{}").get("error", {}).get("message", "")
        sys.exit(f"{method} {path}: {error.code} {message}")


def base_plan(token, plan_id, kind, period, price):
    """A base plan sold in every region. Google converts from a price before tax and adds the tax of
    each country: the conversion starts from the French price before tax, and every region paying in
    euros gets the very price of ADR-0007, with its VAT."""
    with_vat = money("EUR", price)
    before_tax = money("EUR", f"{float(price) / FRENCH_VAT:.2f}")
    prices = call(token, "POST", "/pricing:convertRegionPrices", {"price": before_tax})
    regional = [
        {"regionCode": code, "newSubscriberAvailability": True,
         "price": with_vat if entry["price"]["currencyCode"] == "EUR" else entry["price"]}
        for code, entry in sorted(prices["convertedRegionPrices"].items())
    ]
    plan = {
        "basePlanId": plan_id,
        "regionalConfigs": regional,
        "otherRegionsConfig": {
            "usdPrice": prices["convertedOtherRegionsPrice"]["usdPrice"],
            "eurPrice": prices["convertedOtherRegionsPrice"]["eurPrice"],
            "newSubscriberAvailability": True,
        },
    }
    if kind == "auto":
        plan["autoRenewingBasePlanType"] = {"billingPeriodDuration": period}
    else:
        plan["prepaidBasePlanType"] = {"billingPeriodDuration": period, "timeExtension": "TIME_EXTENSION_ACTIVE"}
    return plan, prices["regionVersion"]["version"]


def shown(price):
    return f'{price.get("units", "0")}.{str(price.get("nanos", 0)).zfill(9)[:2]} {price["currencyCode"]}'


def main():
    if len(sys.argv) != 3 or sys.argv[2] not in ("convert", "create", "activate", "list"):
        sys.exit(__doc__)
    with open(sys.argv[1]) as file:
        token = access_token(json.load(file))
    action = sys.argv[2]

    if action == "list":
        for product in call(token, "GET", "/subscriptions").get("subscriptions", []):
            print(product["productId"], [(plan["basePlanId"], plan.get("state")) for plan in product.get("basePlans", [])])
        return

    for product_id, (listings, plans) in PRODUCTS.items():
        if action == "activate":
            for plan_id, *_ in plans:
                call(token, "POST", f"/subscriptions/{product_id}/basePlans/{plan_id}:activate",
                     {"packageName": PACKAGE, "productId": product_id, "basePlanId": plan_id})
                print("activated", product_id, plan_id)
            continue
        built, version = [], None
        for plan_id, kind, period, price in plans:
            plan, version = base_plan(token, plan_id, kind, period, price)
            built.append(plan)
            sample = {config["regionCode"]: shown(config["price"]) for config in plan["regionalConfigs"]
                      if config["regionCode"] in ("FR", "DE", "US", "GB", "CH", "JP")}
            print(product_id, plan_id, period, f"{len(plan['regionalConfigs'])} regions", sample)
        if action == "create":
            query = urllib.parse.urlencode({"productId": product_id, "regionsVersion.version": version})
            created = call(token, "POST", f"/subscriptions?{query}",
                           {"packageName": PACKAGE, "productId": product_id, "listings": listings, "basePlans": built})
            print("created", created["productId"], [(plan["basePlanId"], plan.get("state")) for plan in created["basePlans"]])


if __name__ == "__main__":
    main()
