"""orders.py - CRUD operations and file storage for top-up orders.

Each order is a dictionary: {"id", "category", "item", "price", "account"}.
All orders are kept in a list and saved to a JSON file.
"""
import json
import os

from catalog import CATALOG

ORDERS_FILE = "orders.json"


# ---------- file handling ----------

def load_orders(path=ORDERS_FILE):
    """Return the saved list of orders, or [] if the file is missing or unusable."""
    if not os.path.exists(path):
        return []
    try:
        with open(path, "r", encoding="utf-8") as file:
            data = json.load(file)
    except json.JSONDecodeError:
        print("Warning: orders file is corrupted. Starting with no orders.")
        return []
    if not isinstance(data, list):
        print("Warning: orders file has the wrong format. Starting with no orders.")
        return []
    return data


def save_orders(orders, path=ORDERS_FILE):
    """Write the list of orders to the file."""
    with open(path, "w", encoding="utf-8") as file:
        json.dump(orders, file, indent=2)


# ---------- helpers ----------

def find_price(category, item_name):
    """Return our price for an item, or raise ValueError if it does not exist."""
    if category not in CATALOG:
        raise ValueError(f"Unknown category: {category}")
    for name, usual, price in CATALOG[category][1]:
        if name == item_name:
            return price
    raise ValueError(f"'{item_name}' is not sold in {category}.")


def _check_account(account):
    account = account.strip()
    if not account:
        raise ValueError("Account detail cannot be empty.")
    return account


# ---------- CRUD ----------

def create_order(orders, category, item_name, account):
    """CREATE: add a new order and return it."""
    price = find_price(category, item_name)
    account = _check_account(account)
    new_id = max((order["id"] for order in orders), default=0) + 1
    order = {"id": new_id, "category": category, "item": item_name,
             "price": price, "account": account}
    orders.append(order)
    return order


def get_order(orders, order_id):
    """READ: return one order by id, or raise KeyError."""
    for order in orders:
        if order["id"] == order_id:
            return order
    raise KeyError(f"Order {order_id} not found.")


def update_order(orders, order_id, category, item_name, account):
    """UPDATE: change an existing order and recalculate its price."""
    order = get_order(orders, order_id)
    price = find_price(category, item_name)
    account = _check_account(account)
    order.update({"category": category, "item": item_name,
                  "price": price, "account": account})
    return order


def delete_order(orders, order_id):
    """DELETE: remove an order by id."""
    orders.remove(get_order(orders, order_id))


def total_sales(orders):
    """Return the sum of all order prices."""
    return sum(order["price"] for order in orders)
