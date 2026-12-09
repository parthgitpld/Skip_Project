#!/usr/bin/env python3
"""Quick Bites: a small in-memory food-delivery API for test-automation practice."""

import json
import os
import re
import threading
import uuid
from datetime import datetime, timezone
from decimal import ROUND_HALF_UP, Decimal
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import urlparse

TAX_RATE = Decimal("0.13")
CENT = Decimal("0.01")
MAX_QUANTITY = 20
EMAIL_PATTERN = re.compile(r"^[^@\s]+@[^@\s]+\.[^@\s]+$")
_INVALID = object()

TRANSITIONS = {
    "PLACED": {"ACCEPTED", "CANCELLED"},
    "ACCEPTED": {"PREPARING", "CANCELLED"},
    "PREPARING": {"OUT_FOR_DELIVERY"},
    "OUT_FOR_DELIVERY": {"DELIVERED"},
    "DELIVERED": set(),
    "CANCELLED": set(),
}

RESTAURANTS = {
    "r1": {
        "id": "r1",
        "name": "Maple Burger Co.",
        "open": True,
        "menu": {
            "m1": {"name": "Classic Burger", "price": Decimal("12.50")},
            "m2": {"name": "Fries", "price": Decimal("4.00")},
            "m3": {"name": "Poutine", "price": Decimal("9.75")},
        },
    },
    "r2": {
        "id": "r2",
        "name": "Sushi Ember",
        "open": False,
        "menu": {
            "m4": {"name": "Salmon Roll", "price": Decimal("8.25")},
        },
    },
}

ORDERS = {}
LOCK = threading.Lock()


def money(value):
    return float(value.quantize(CENT, rounding=ROUND_HALF_UP))


def restaurant_detail(restaurant):
    return {
        "id": restaurant["id"],
        "name": restaurant["name"],
        "open": restaurant["open"],
        "menu": {
            menu_id: {"name": item["name"], "price": money(item["price"])}
            for menu_id, item in restaurant["menu"].items()
        },
    }


class QuickBitesHandler(BaseHTTPRequestHandler):
    server_version = "QuickBites/1.0"

    def log_message(self, format, *args):
        if os.environ.get("QUIET") != "1":
            super().log_message(format, *args)

    def _send(self, status, body=None):
        payload = b"" if body is None else json.dumps(body).encode("utf-8")
        self.send_response(status)
        if payload:
            self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(payload)))
        self.end_headers()
        self.wfile.write(payload)

    def _error(self, status, message):
        self._send(status, {"error": message})

    def _read_json(self):
        length = int(self.headers.get("Content-Length") or 0)
        raw = self.rfile.read(length) if length > 0 else b""
        try:
            return json.loads(raw)
        except (ValueError, UnicodeDecodeError):
            return _INVALID

    def _path(self):
        return urlparse(self.path).path.rstrip("/") or "/"

    def do_GET(self):
        path = self._path()
        if path == "/health":
            return self._send(200, {"status": "UP"})
        if path == "/restaurants":
            return self._send(200, [
                {"id": r["id"], "name": r["name"], "open": r["open"]}
                for r in RESTAURANTS.values()
            ])
        match = re.fullmatch(r"/restaurants/([^/]+)", path)
        if match:
            restaurant = RESTAURANTS.get(match.group(1))
            if restaurant is None:
                return self._error(404, "Restaurant not found")
            return self._send(200, restaurant_detail(restaurant))
        match = re.fullmatch(r"/orders/([^/]+)", path)
        if match:
            with LOCK:
                order = ORDERS.get(match.group(1))
                order = dict(order) if order else None
            if order is None:
                return self._error(404, "Order not found")
            return self._send(200, order)
        return self._error(404, "Not found")

    def do_POST(self):
        path = self._path()
        if path == "/orders":
            return self._create_order()
        match = re.fullmatch(r"/orders/([^/]+)/status", path)
        if match:
            return self._change_status(match.group(1))
        if path == "/test/reset" and os.environ.get("ENABLE_TEST_RESET", "true") == "true":
            with LOCK:
                ORDERS.clear()
            return self._send(204)
        return self._error(404, "Not found")

    def _create_order(self):
        body = self._read_json()
        if not isinstance(body, dict):
            return self._error(400, "Body must be a JSON object")

        email = body.get("customerEmail")
        if not isinstance(email, str) or not EMAIL_PATTERN.match(email):
            return self._error(400, "customerEmail is invalid")

        items = body.get("items")
        if not isinstance(items, list) or not items:
            return self._error(400, "items must be a non-empty list")

        restaurant_id = body.get("restaurantId")
        if not isinstance(restaurant_id, str) or not restaurant_id:
            return self._error(400, "restaurantId is required")
        restaurant = RESTAURANTS.get(restaurant_id)
        if restaurant is None:
            return self._error(404, "Restaurant not found")
        if not restaurant["open"]:
            return self._error(409, "Restaurant is closed")

        lines, seen = [], set()
        subtotal = Decimal("0")
        for item in items:
            if not isinstance(item, dict):
                return self._error(400, "each item must be an object")
            menu_item_id = item.get("menuItemId")
            quantity = item.get("quantity")
            if not isinstance(menu_item_id, str) or not menu_item_id:
                return self._error(400, "menuItemId is required")
            if isinstance(quantity, bool) or not isinstance(quantity, int) or not 1 <= quantity <= MAX_QUANTITY:
                return self._error(400, f"quantity must be an integer between 1 and {MAX_QUANTITY}")
            if menu_item_id in seen:
                return self._error(400, f"duplicate menuItemId {menu_item_id}")
            seen.add(menu_item_id)
            menu_item = restaurant["menu"].get(menu_item_id)
            if menu_item is None:
                return self._error(422, "menuItemId is not on this restaurant's menu")
            line_total = menu_item["price"] * quantity
            subtotal += line_total
            lines.append({
                "menuItemId": menu_item_id,
                "name": menu_item["name"],
                "quantity": quantity,
                "unitPrice": money(menu_item["price"]),
                "lineTotal": money(line_total),
            })

        subtotal = subtotal.quantize(CENT)
        tax = (subtotal * TAX_RATE).quantize(CENT, rounding=ROUND_HALF_UP)
        order = {
            "id": str(uuid.uuid4()),
            "restaurantId": restaurant_id,
            "customerEmail": email,
            "items": lines,
            "subtotal": money(subtotal),
            "tax": money(tax),
            "total": money(subtotal + tax),
            "status": "PLACED",
            "createdAt": datetime.now(timezone.utc).isoformat(),
        }
        with LOCK:
            ORDERS[order["id"]] = order
        return self._send(201, order)

    def _change_status(self, order_id):
        body = self._read_json()
        if not isinstance(body, dict):
            return self._error(400, "Body must be a JSON object")
        new_status = body.get("status")
        if not isinstance(new_status, str) or new_status not in TRANSITIONS:
            return self._error(400, f"Unknown status: {new_status}")

        with LOCK:
            order = ORDERS.get(order_id)
            if order is None:
                error = (404, "Order not found")
            elif new_status not in TRANSITIONS[order["status"]]:
                error = (409, f"Cannot move order from {order['status']} to {new_status}")
            else:
                order["status"] = new_status
                error = None
            snapshot = dict(order) if error is None else None

        if error is not None:
            return self._error(*error)
        return self._send(200, snapshot)


def main():
    port = int(os.environ.get("PORT", "8080"))
    host = os.environ.get("HOST", "127.0.0.1")
    server = ThreadingHTTPServer((host, port), QuickBitesHandler)
    print(f"Quick Bites listening on http://{host}:{port}", flush=True)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        pass
    finally:
        server.server_close()


if __name__ == "__main__":
    main()
