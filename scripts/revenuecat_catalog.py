#!/usr/bin/env python3
"""Fills the RevenueCat catalog of the premium (ADR-0007), through its REST API v2: the Google Play
products, the `premium` entitlement, and the current `default` offering the app shows.

    python3 scripts/revenuecat_catalog.py <file-of-the-v2-key> show    # what the catalog holds, nothing written
    python3 scripts/revenuecat_catalog.py <file-of-the-v2-key> apply   # creates what is missing

The key is a secret v2 key of the project (Project configuration: apps read; products, entitlements,
offerings and packages read and write), read from a file, never printed nor committed. Run again, it
creates nothing twice. The products must exist on Google Play first (scripts/play_products.py).
"""
import json
import sys
import urllib.error
import urllib.request

API = "https://api.revenuecat.com/v2"
# The project of Escapy, shown in its settings (not a secret)
PROJECT = "proj65891fe7"
PACKAGE_NAME = "fr.skyle.escapy"

# Google Play reads a subscription as productId:basePlanId; the prepaid pass is a subscription too
PRODUCTS = ["premium:monthly", "premium:yearly", "event_pass:week"]
ENTITLEMENT = ("premium", "Premium")
OFFERING = ("default", "Premium")
# lookup_key, display name, product: the app looks the packages up by these keys
PACKAGES = [
    ("$rc_monthly", "Mois", "premium:monthly"),
    ("$rc_annual", "An", "premium:yearly"),
    ("event_pass", "Pass événement", "event_pass:week"),
]


class Client:
    def __init__(self, key):
        self.key = key

    def call(self, method, path, body=None):
        data = json.dumps(body).encode() if body is not None else None
        request = urllib.request.Request(f"{API}/projects/{PROJECT}{path}", data=data, method=method, headers={
            "Authorization": f"Bearer {self.key}", "Content-Type": "application/json"})
        try:
            raw = urllib.request.urlopen(request).read()
            return json.loads(raw) if raw.strip() else {}
        except urllib.error.HTTPError as error:
            sys.exit(f"{method} {path}: {error.code} {error.read().decode()[:300]}")

    def all(self, path):
        separator = "&" if "?" in path else "?"
        items, cursor = [], None
        while True:
            page = self.call("GET", f"{path}{separator}limit=100" + (f"&starting_after={cursor}" if cursor else ""))
            items += page.get("items", [])
            if not page.get("next_page") or not page.get("items"):
                return items
            cursor = page["items"][-1]["id"]


def main():
    if len(sys.argv) != 3 or sys.argv[2] not in ("show", "apply"):
        sys.exit(__doc__)
    with open(sys.argv[1]) as file:
        client = Client(file.read().strip())
    apply = sys.argv[2] == "apply"

    apps = [app for app in client.all("/apps") if app["type"] == "play_store"
            and app.get("play_store", {}).get("package_name") == PACKAGE_NAME]
    if len(apps) != 1:
        sys.exit(f"Expected one Play Store app {PACKAGE_NAME}, found {len(apps)}")
    app = apps[0]
    print("app", app["name"], "credentials configured:", app["play_store"].get("play_service_account_credentials_configured"))

    # Products
    products = {product["store_identifier"]: product for product in client.all(f"/products?app_id={app['id']}")}
    for identifier in PRODUCTS:
        if identifier not in products and apply:
            products[identifier] = client.call("POST", "/products", {
                "store_identifier": identifier, "app_id": app["id"], "type": "subscription", "display_name": identifier})
            print("created product", identifier)
        print("product", identifier, "present" if identifier in products else "missing")

    # Entitlement, with every product
    lookup, name = ENTITLEMENT
    entitlement = next((item for item in client.all("/entitlements") if item["lookup_key"] == lookup), None)
    if entitlement is None and apply:
        entitlement = client.call("POST", "/entitlements", {"lookup_key": lookup, "display_name": name})
        print("created entitlement", lookup)
    if entitlement is not None:
        attached = {product["id"] for product in client.all(f"/entitlements/{entitlement['id']}/products")}
        missing = [products[identifier]["id"] for identifier in PRODUCTS if identifier in products and products[identifier]["id"] not in attached]
        if missing and apply:
            client.call("POST", f"/entitlements/{entitlement['id']}/actions/attach_products", {"product_ids": missing})
            print("attached to the entitlement", len(missing), "product(s)")
        print("entitlement", lookup, "products missing:", 0 if apply else len(missing))
    else:
        print("entitlement", lookup, "missing")

    # Offering, current, with its packages
    lookup, name = OFFERING
    offering = next((item for item in client.all("/offerings") if item["lookup_key"] == lookup), None)
    if offering is None and apply:
        offering = client.call("POST", "/offerings", {"lookup_key": lookup, "display_name": name})
        print("created offering", lookup)
    if offering is None:
        print("offering", lookup, "missing")
        return
    if not offering.get("is_current") and apply:
        offering = client.call("POST", f"/offerings/{offering['id']}", {"is_current": True})
        print("offering", lookup, "made current")
    print("offering", lookup, "current:", offering.get("is_current"))

    packages = {package["lookup_key"]: package for package in client.all(f"/offerings/{offering['id']}/packages")}
    for position, (package_lookup, display, identifier) in enumerate(PACKAGES, start=1):
        package = packages.get(package_lookup)
        if package is None and apply:
            package = client.call("POST", f"/offerings/{offering['id']}/packages",
                                  {"lookup_key": package_lookup, "display_name": display, "position": position})
            print("created package", package_lookup)
        if package is None:
            print("package", package_lookup, "missing")
            continue
        # A package lists its products with their eligibility: {"product": {...}, "eligibility_criteria": ...}
        attached = {item["product"]["id"] for item in client.all(f"/packages/{package['id']}/products")}
        product = products.get(identifier)
        if product is not None and product["id"] not in attached and apply:
            client.call("POST", f"/packages/{package['id']}/actions/attach_products",
                        {"products": [{"product_id": product["id"], "eligibility_criteria": "all"}]})
            attached.add(product["id"])
            print("attached", identifier, "to", package_lookup)
        print("package", package_lookup, "->", identifier, "attached" if product is not None and product["id"] in attached else "not attached")


if __name__ == "__main__":
    main()
