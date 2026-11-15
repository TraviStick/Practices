# CS 26 Exam 2 – Technical Documentation

**Program name:** Buseng Top-Up (CRUD order manager)
**Author(s):** _(Lora, Mahinay)_
**Date:** _(date)_


---

## A. Program Title and Overview

**Buseng Top-Up** is a desktop program written in Python with `tkinter`. A seller uses it to take top-up orders for game credits, mobile load and gift cards, and to manage those orders afterwards: create new ones, view them in a table, edit them, and delete them (CRUD: Create, Read, Update, Delete).

It is meant for a small seller who wants to record orders at lower-than-usual prices without keeping handwritten notes. The program is a demonstration: it records and manages orders in a file but does not process real payments.

## B. Problem Description

Without a tool, a seller writes orders down by hand. This is slow, and mistakes are common: a wrong price, a missing ID, a duplicated or lost order, or a correction that nobody can find. The program keeps a fixed price list, checks that the required details are present, saves every order to a file, and lets the seller correct or remove orders later.

### Inputs
- Product category (drop-down) and amount (list).
- Account detail: Player ID, mobile number or email, depending on the category.
- Button clicks and a table row selection (to choose which order to update or delete).

### Processing
- Look up the item's price in the catalog.
- Validate the input (item exists in the category, account is not blank).
- Create, find, change or remove an order in the list of orders.
- Save the list to a file after every change.

### Outputs
- A table of all orders, with the order count and total sales.
- The total and savings for the item being chosen.
- Warning, error and confirmation pop-ups.
- `orders.json`, which keeps the orders between runs.

## C. Program Objectives

1. **Create:** add a new order with the correct price taken from the catalog and a unique ID.
2. **Read:** show all saved orders in a table, and reload them from `orders.json` when the program starts.
3. **Update:** change the item, category or account of an existing order and recalculate its price.
4. **Delete:** remove an order after the user confirms.
5. Reject blank accounts, items that do not belong to the category, and unknown order IDs without crashing.

## D. Program Requirements and Features

### Implemented features
- Category drop-down, amount list, and a live total/savings line.
- Add order, update selected order, delete selected order (with confirmation), and clear form buttons.
- Order table; clicking a row loads that order back into the form.
- Order count and total sales summary.
- Orders saved to `orders.json` after each change and reloaded at start-up.

### Planned enhancements (not implemented)
- Real payment processing.
- Checking the format of mobile numbers and emails.
- Loading the catalog from a file instead of the source code.
- Search and filter in the order table.

### Assumptions and limitations
- Prices and items are fixed sample data in `catalog.py`.
- The account field accepts any non-empty text.
- New IDs are the highest existing ID plus one, so if the highest-numbered order is deleted, its ID can be given to the next new order.
- "P" is used instead of the peso sign to avoid font problems.

## E. Program Structure and Modules

```text
project/
├── topup_gui.py   # window, buttons, table, and event handling
├── orders.py      # CRUD functions and reading/writing orders.json
├── catalog.py     # product data (the CATALOG dictionary)
└── orders.json    # created automatically on the first save
```

- `catalog.py` holds only data. It imports nothing.
- `orders.py` holds the program's logic and file handling and has no GUI code. It uses `catalog.py` to look up prices:

```python
from catalog import CATALOG
```

- `topup_gui.py` builds the window and calls the other two modules:

```python
import orders as ops
from catalog import CATALOG
```

Keeping the logic in `orders.py` separate from the window means the CRUD functions can be tested without opening a window. `topup_gui.py` also imports `tkinter`, `tkinter.ttk` and `tkinter.messagebox` from Python's standard library.

## F. Data Structures

### Dictionary
Each order is a dictionary, and the catalog is a dictionary mapping category names to their details.

```python
order = {"id": 1, "category": "Game credits", "item": "150 Gems",
         "price": 134, "account": "12345"}
```

A dictionary fits because each piece of an order has a name (`order["price"]`), which is clearer than remembering positions, and it converts directly to and from JSON. The catalog is also looked up by name: `CATALOG[category]`.

### List
All orders are kept in one list, and each category has a list of items.

```python
orders = [order1, order2, order3]
```

A list fits because orders are added and removed while the program runs, the order of creation is kept, and the list can be looped over to fill the table or sum the sales.

### Tuple
Each catalog item is a tuple of `(name, usual price, our price)`.

```python
("150 Gems", 149, 134)
```

A tuple fits because an item's details belong together and do not change while the program runs. Unpacking is simple: `for name, usual, price in CATALOG[category][1]:`.

## G. Functions

### `orders.py`

| Function | Parameters | Returns | Purpose |
|---|---|---|---|
| `load_orders` | `path` | list of orders | Reads `orders.json`; returns `[]` if missing or unusable. |
| `save_orders` | `orders`, `path` | None | Writes the list to the file. |
| `find_price` | `category`, `item_name` | price (int) | Looks up the price; raises `ValueError` for unknown category or item. |
| `create_order` | `orders`, `category`, `item_name`, `account` | the new order | **Create.** Validates, assigns an ID, appends. |
| `get_order` | `orders`, `order_id` | the order | **Read.** Finds one order; raises `KeyError` if absent. |
| `update_order` | `orders`, `order_id`, `category`, `item_name`, `account` | the order | **Update.** Validates, then changes the fields and price. |
| `delete_order` | `orders`, `order_id` | None | **Delete.** Removes the order; raises `KeyError` if absent. |
| `total_sales` | `orders` | number | Adds up all order prices. |

### `topup_gui.py` (class `TopUpApp`)

| Method | Parameters | Returns | Purpose |
|---|---|---|---|
| `refresh_items` | `event` | None | Refills the amount list and field label for the chosen category. |
| `update_total` | `event` | None | Shows total and savings for the selected amount. |
| `refresh_table` | none | None | Rebuilds the order table and summary line. |
| `on_row_select` | `event` | None | Loads the clicked order into the form. |
| `add_order` / `update_order` / `delete_order` | none | None | Button handlers that call `orders.py`, save, and report the result. |

### Code excerpt 1: `create_order`

```python
def create_order(orders, category, item_name, account):
    price = find_price(category, item_name)
    account = _check_account(account)
    new_id = max((order["id"] for order in orders), default=0) + 1
    order = {"id": new_id, "category": category, "item": item_name,
             "price": price, "account": account}
    orders.append(order)
    return order
```

The price comes from the catalog, not from the user, so it cannot be typed wrongly. Both checks run before anything is added, so a bad request leaves the list unchanged. `max(..., default=0) + 1` gives ID 1 for an empty list and otherwise one more than the largest existing ID.

### Code excerpt 2: `add_order` in the GUI

```python
def add_order(self):
    category, item_name, account = self.form_values()
    try:
        ops.create_order(self.orders, category, item_name, account)
    except ValueError as error:
        messagebox.showwarning("Cannot add order", str(error))
        return
    if self.save():
        self.refresh_table()
        self.clear_form()
```

The GUI does not contain any rules itself: it passes the form values to `orders.py` and shows the module's error message if a `ValueError` comes back. On success it saves, redraws the table and clears the form.

## H. File Handling

- **File name and format:** `orders.json`, a JSON list of order dictionaries.
- **Modes used:** `"r"` (read) in `load_orders` at start-up; `"w"` (write) in `save_orders`, which rewrites the whole file after every create, update or delete.
- **Role of `with open(...)`:** it opens the file and closes it automatically when the block ends, even if an error occurs.

```python
with open(path, "w", encoding="utf-8") as file:
    json.dump(orders, file, indent=2)
```

- **Missing file:** `load_orders` checks `os.path.exists` and returns an empty list, so the first run starts with no orders.
- **Malformed file:** invalid JSON raises `json.JSONDecodeError`, which is caught; a warning is printed and the program starts with no orders. If the JSON is valid but not a list, the same happens.
- **Persistence:** yes. Orders are saved after each change and reloaded the next time the program starts. The catalog does not persist; it comes from `catalog.py`.

## I. Error Handling

| Expected problem | Where it happens | How it is handled |
|---|---|---|
| Blank account, or item not sold in the chosen category | `create_order`, `update_order` | They raise `ValueError`; the GUI catches it and shows a warning. Nothing is changed. |
| Unknown order ID | `get_order`, `delete_order`, `update_order` | They raise `KeyError`. |
| Nothing selected in the table or list | GUI buttons | Ordinary `if` checks show a "Nothing selected" or "Cannot add order" warning. |
| Orders file cannot be read as JSON | `load_orders` | `except json.JSONDecodeError` → warning, empty list. |
| Orders file cannot be written | `TopUpApp.save` | `except OSError` → error pop-up. |

```python
try:
    ops.save_orders(self.orders)
except OSError as error:
    messagebox.showerror("File error", str(error))
    return False
```

**Input-validation errors** (a blank field, a wrong item) are mistakes the user is expected to make, so they are checked in advance and reported with a clear message. **File errors** depend on the computer and cannot be predicted, so they are handled with `try`/`except`. The code catches specific exceptions (`ValueError`, `OSError`, `json.JSONDecodeError`) instead of a bare `except:`, because a bare `except` would also hide real programming mistakes that should be seen and fixed.

## J. Testing, Debugging, and Results

**Test method:** T1–T10 were run by calling the functions in `orders.py` directly with a test script. T11–T12 ran the GUI class with stand-in widgets, since real tkinter was not available. _(Re-run T11–T12 by clicking in the real window and correct the results if needed.)_

| Test ID | Scenario | Input | Expected result | Actual result | Status |
|---|---|---|---|---|---|
| T1 | Create, normal | Game credits, "150 Gems", account `12345` | Order added with ID 1 and price 134 | `{'id': 1, 'category': 'Game credits', 'item': '150 Gems', 'price': 134, 'account': '12345'}` | Pass |
| T2 | Create, boundary: cheapest item, spaces around account | Mobile load, "P50 load", account `"  09170000000 "` | ID 2, price 48, spaces removed | `{'id': 2, ..., 'price': 48, 'account': '09170000000'}` | Pass |
| T3 | Read: save then reload; get one order | `save_orders`, `load_orders`, `get_order(2)` | Reloaded list equals the list in memory; order 2 returned | `True`; order 2 returned with the same data | Pass |
| T4 | Update | Order 1 → "500 Gems", account `99999` | Price recalculated to 449; total sales 449 + 48 = 497 | Price `449`, account `99999`; `total_sales` gave `497` | Pass |
| T5 | Delete | Delete order 1, then `get_order(1)` | Order removed, then not found | Delete returned `None`; `get_order(1)` raised `KeyError 'Order 1 not found.'` | Pass |
| T6 | Invalid: blank account | `"   "` (spaces only) | `ValueError`, nothing added | `ValueError: Account detail cannot be empty.` | Pass |
| T7 | Invalid: item not in category | Gift cards, "50 Gems" | `ValueError` | `ValueError: '50 Gems' is not sold in Gift cards.` | Pass |
| T8 | Failure: delete/update unknown ID | ID `42` | `KeyError` for both | Both raised `KeyError 'Order 42 not found.'` | Pass |
| T9 | File problems on load | Missing file; file containing `{broken`; file containing `{"a":1}` | Each returns `[]`; the last two print a warning | All returned `[]`; the corrupted and wrong-format files printed a warning | Pass |
| T10 | Failure: file cannot be written | `save_orders` with a folder as the path | An `OSError` | `IsADirectoryError` (a kind of `OSError`), which the GUI's `except OSError` handles | Pass |
| T11 | GUI create, read, update (stand-in widgets) | Add 150 Gems for `12345`; click the row; change it to Mobile load "P300 load", `09171234567`; click Update | Row appears with P134; clicking the row refills the form; update changes the row to P288 | Row `(1, 'Game credits', '150 Gems', 'P134', '12345')`; form refilled and total `P134 (you save P15)`; row became `(1, 'Mobile load', 'P300 load', 'P288', '09171234567')` | Pass |
| T12 | GUI delete and invalid actions (stand-in widgets) | Delete with "No"; delete with "Yes"; update/delete with no row; add with blank account | Cancel keeps the order; confirm removes it and saves `[]`; the others show warnings | Cancel left 1 order; confirm left 0 and `orders.json` held `[]`; "Nothing selected" ×2; "Cannot add order" warning, order count unchanged | Pass |

### Debugging observation
- **What happened:** no defect was observed. All twelve scenarios gave the expected results the first time they were run.
- **How the program was checked instead:** the expected result of each test was written down before running it, then compared with the recorded output. Invalid requests were checked for side effects by confirming the list stayed the same size. The saved file was reloaded and compared with the in-memory list (T3), and its final contents were read back after the GUI test.
- **Design note:** the amount list is created with `exportselection=False`. Without it, tkinter clears a list's selection when the user clicks another widget, such as the account box, which would make the program forget the chosen amount.
- **Still to check:** the real window's layout, clicking behaviour and pop-up appearance were not covered by the stand-in tests and should be checked by running the program.

## K. Conclusion

Buseng Top-Up lets a seller create, view, edit and delete top-up orders. Prices come from a catalog, bad input is rejected with a clear message, file problems are reported without a crash, and orders survive between runs in `orders.json`.

**Limitations:** the catalog is fixed in `catalog.py`, accounts are not format-checked, IDs can be reused after the highest-numbered order is deleted, and there is no payment processing.

**Possible improvements:**
1. Load the catalog from a file and add search and filter to the order table.
2. Validate mobile numbers and emails, and add an order status (such as "paid" or "delivered").

## L. References

- Python Software Foundation. *tkinter – Python interface to Tcl/Tk*, Python documentation (docs.python.org).
- Python Software Foundation. *json – JSON encoder and decoder*, *Reading and Writing Files* and *Errors and Exceptions*, Python documentation and tutorial (docs.python.org).

