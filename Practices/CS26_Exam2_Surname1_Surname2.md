# CS 26 Exam 2 – Technical Documentation

**Program name:** Buseng Top-Up (`topup_gui.py`)
**Author(s):** _(Lora, Mahinay)_
**Date:** _(date)_

> **Before you submit (delete this note):**
> 1. Write your names and date above.
> 2. The test results in Section J came from a test harness that replaced the tkinter widgets with simple stand-ins, because tkinter was not available where the tests were run. Run `python topup_gui.py` on your own computer, repeat the six scenarios by clicking, and correct the "Actual result" column if anything differs.
> 3. Section L asks you to acknowledge help. This report and program were prepared with AI assistance; say so there, and check your instructor's rules on AI help.

---

## A. Program Title and Overview

**Buseng Top-Up** is a small desktop application written in Python with the `tkinter` library. It lets a user choose a product category (game credits, mobile load, or gift cards), pick an amount, enter the account detail the top-up is for, and place an order. The window shows the discounted price, the usual price, and how much the buyer saves.

It is meant for a small seller who offers top-ups at lower prices than the usual rate and wants a simple tool to take and record orders. This is a demonstration program: it records orders in a text file but does not process real payments.

## B. Problem Description

Without a tool, a seller taking top-up orders has to write down the item, price and the buyer's ID by hand. This is slow, and mistakes are easy: the wrong price, a missing ID, or a lost note. The program gives a fixed list of products with correct prices, checks that required information is filled in, and saves each order automatically.

### Inputs
- Product category (chosen from a drop-down).
- Amount (chosen from a list).
- Account detail: Player ID, mobile number, or email, depending on the category.

### Processing
- Look up the chosen item's usual price and discounted price.
- Compute the saving (usual price − discounted price).
- Check that an amount is selected and the account field is not empty.
- Append the order to a file.

### Outputs
- Total and saving shown in the window.
- Warning pop-ups for missing information.
- A confirmation pop-up, and a new line in `orders.txt`.

## C. Program Objectives

1. Display the products for the selected category with discounted and usual prices.
2. Calculate and display the total price and the amount saved for the selected item.
3. Refuse to place an order when no amount is selected or the account field is blank (or only spaces).
4. Save each valid order as one line in `orders.txt` that persists after the program is closed.
5. Show an error message, instead of crashing, if the orders file cannot be written.

## D. Program Requirements and Features

### Implemented features
- Category drop-down that changes the item list and the account field label.
- Item list showing name, discounted price and usual price.
- Live total and savings display.
- Input checks with warning pop-ups.
- Order saving to `orders.txt` with a confirmation pop-up.

### Planned enhancements (not implemented)
- Real payment processing.
- Checking that an ID, number or email has a valid format.
- A cart for several items, and a screen to view past orders.
- Loading the product catalog from a file instead of the source code.

### Assumptions and limitations
- Prices and items are fixed sample data inside the program.
- The account field accepts any non-empty text; its format is not checked.
- Orders are only written to a file; there is no payment, delivery, or order history screen.
- The program uses "P" instead of the peso sign to avoid font problems.

## E. Program Structure and Modules

```text
project/
├── topup_gui.py   # the whole program: data, window, and order logic
└── orders.txt     # created automatically when the first order is saved
```

`topup_gui.py` is the only program file. It uses three modules from Python's standard library, imported at the top:

```python
import tkinter as tk
from tkinter import ttk, messagebox
```

- `tkinter` provides the window and the `Listbox` widget.
- `tkinter.ttk` provides the themed widgets: `Label`, `Entry`, `Combobox` and `Button`.
- `tkinter.messagebox` provides the pop-up dialogs (`showinfo`, `showwarning`, `showerror`).

The file's `TopUpApp` class uses these modules to build the window in `__init__`, and the `buy` method calls `messagebox` to report results to the user.

## F. Data Structures

### Dictionary
The catalog is a dictionary that maps each category name to its details.

```python
CATALOG = {
    "Game credits": ("Player ID", [
        ("50 Gems", 49, 44),
        ...
    ]),
    "Mobile load": ("Mobile number", [ ... ]),
}
```

A dictionary fits because the program looks things up by category name (`CATALOG[self.category.get()]`), which is faster and clearer than searching a list.

### List
Each category holds a list of items.

```python
[("50 Gems", 49, 44), ("150 Gems", 149, 134), ("500 Gems", 499, 449), ("1,000 Gems", 999, 899)]
```

A list fits because the number of items can change and their order matters: the position of an item in the list matches its row in the on-screen `Listbox`, so `curselection()` gives the index to use.

### Tuple
Each item is a tuple of `(name, usual price, our price)`, and each category's value is a tuple of `(field label, items)`.

```python
("150 Gems", 149, 134)
```

A tuple fits because one item's details belong together and are not meant to change while the program runs. Unpacking is simple: `name, usual, price = item`.

## G. Functions

All functions are methods of the `TopUpApp` class.

| Function | Parameters | Returns | Purpose |
|---|---|---|---|
| `__init__` | `root` | None | Builds the window: category drop-down, item list, account entry, total label, Buy button. |
| `current_items` | none | list of item tuples | Returns the items for the category now selected. |
| `refresh_items` | `event=None` | None | Updates the field label, refills the item list, and resets the total text. |
| `selected_item` | none | item tuple or `None` | Returns the chosen item, or `None` if nothing is selected. |
| `update_total` | `event=None` | None | Shows the total and the saving for the selected item. |
| `buy` | none | None | Validates input, writes the order to the file, and shows the result. |

### Code excerpt 1: `update_total`

```python
def update_total(self, event=None):
    item = self.selected_item()
    if item:
        name, usual, price = item
        self.total_label.config(text=f"Total: P{price}   (you save P{usual - price})")
```

It gets the selected tuple, unpacks it into three variables, and updates the label. The `if item:` check prevents an error when nothing is selected, because `selected_item` returns `None` in that case. The `event=None` parameter lets the same method be called directly or by a `<<ListboxSelect>>` event.

### Code excerpt 2: `buy` (validation part)

```python
item = self.selected_item()
account = self.account.get().strip()
if item is None:
    messagebox.showwarning("Missing amount", "Please choose an amount.")
    return
if not account:
    messagebox.showwarning("Missing details", f"Please enter your {CATALOG[self.category.get()][0]}.")
    return
```

`.strip()` removes spaces, so an entry containing only spaces counts as empty. Each failed check shows a warning and uses `return` to stop the function early, so nothing is saved.

## H. File Handling

- **File name and format:** `orders.txt`, plain text, one order per line in the form `category | item | price | account`.
- **Mode used:** `"a"` (append), so new orders are added to the end and earlier orders are kept.
- **Role of `with open(...)`:** it opens the file and closes it automatically when the block ends, even if an error occurs.

```python
with open(ORDERS_FILE, "a", encoding="utf-8") as file:
    file.write(f"{self.category.get()} | {name} | P{price} | {account}\n")
```

- **Missing file:** append mode creates `orders.txt` if it does not exist, so no separate check is needed.
- **Malformed file:** the program never reads the file back, so a malformed file cannot break it. Reading orders back is a planned enhancement.
- **Persistence:** orders persist between runs because they are stored in the file. The product catalog does not persist; it is rebuilt from the source code each time.

## I. Error Handling

| Expected problem | Where it can happen | How it is handled |
|---|---|---|
| No amount selected | `buy` | `if item is None` → warning pop-up, order not saved. |
| Blank account field | `buy` | `if not account` → warning pop-up, order not saved. |
| Orders file cannot be written (for example, the path is a folder or is read-only) | `buy`, inside `with open(...)` | `try`/`except OSError` → error pop-up, order not saved. |

```python
try:
    with open(ORDERS_FILE, "a", encoding="utf-8") as file:
        ...
except OSError as error:
    messagebox.showerror("File error", str(error))
    return
```

**Input-validation errors** are mistakes the user is expected to make. They are handled with ordinary `if` checks, because they are predictable and do not raise exceptions. **File errors** depend on the computer and cannot be checked in advance, so they are handled with `try`/`except OSError`. The code catches `OSError` specifically instead of using a bare `except:`, because a bare `except` would also hide real programming mistakes (such as a misspelled variable) that should be seen and fixed.

## J. Testing, Debugging, and Results

**Test method:** the program's logic was run with a test script that supplied simple stand-ins for the tkinter widgets and recorded which pop-ups were requested. Real tkinter was not available where the tests were run. _(Replace or confirm these results after running the program on your own computer.)_

| Test ID | Scenario | Input | Expected result | Actual result | Status |
|---|---|---|---|---|---|
| T1 | Normal order | Game credits, "150 Gems", ID `12345`, click Buy | Total P134, saving P15; order saved; confirmation shown; ID box cleared | Total label `Total: P134 (you save P15)`; file line `Game credits \| 150 Gems \| P134 \| 12345`; "Order saved" pop-up; entry cleared | Pass |
| T2 | Boundary: cheapest item, category switch | Switch to Mobile load, select "P50 load" | Field label becomes "Mobile number"; total P48, saving P2 | Label `Mobile number`; `Total: P48 (you save P2)` | Pass |
| T3 | Invalid: no amount chosen | ID `999`, nothing selected, click Buy | Warning; nothing saved | "Missing amount" warning; file line count unchanged | Pass |
| T4 | Invalid: blank account | Item selected, account `"   "` (spaces) | Warning naming the field; nothing saved | "Missing details" warning: "Please enter your Player ID."; file line count unchanged | Pass |
| T5 | Failure: file cannot be written | `ORDERS_FILE` pointed at a folder | Error pop-up, no crash | "File error" error pop-up; program continued | Pass |
| T6 | Category switch resets state | Select an item, then switch to Gift cards | Label "Email"; total text reset; 2 items listed | Label `Email`; text `Select an amount to see the total.`; 2 rows | Pass |

### Debugging observation
- **What happened:** no defect was observed during this testing round. All six scenarios gave the expected results the first time.
- **How the program was checked instead:** each expected result was written down before the test run, then compared with the recorded output. Both the order file contents and its line count were checked, to confirm that invalid input saves nothing. The error test used a folder in place of a file to cause a real `OSError`.
- **Design note:** the item list is created with `exportselection=False`. Without it, `tkinter` clears a list's selection when the user clicks another widget, such as the account entry box, which would make the program forget the chosen amount.
- **Still to check:** visual behavior (layout, clicking, pop-up appearance) was not covered by the stand-in tests and should be checked by running the program.

## K. Conclusion

Buseng Top-Up lets a user choose a category and amount, see the discounted total and the savings, and record a valid order in a text file. It rejects incomplete orders and reports file problems without crashing.

**Limitations:** the catalog is fixed in the source code, the account field is not format-checked, the program is a single file, and there is no payment processing or order history screen.

**Possible improvements:**
1. Split the program into modules (for example, `catalog.py`, `orders.py` and `gui.py`) so the logic can be tested without opening a window.
2. Add format checks for mobile numbers and emails, and load the catalog from a JSON file.

## L. References

- Python Software Foundation. *tkinter – Python interface to Tcl/Tk*, Python documentation (docs.python.org).
- Python Software Foundation. *Reading and Writing Files* and *Errors and Exceptions*, The Python Tutorial (docs.python.org).
- **Acknowledgement of assistance:** _(State here that an AI assistant helped write the program and this report, and describe what you did yourself, such as running and checking the program, as your institution's academic-integrity policy requires.)_
