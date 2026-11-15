"""topup_gui.py - a simple top-up store GUI using tkinter (built into Python)."""
import tkinter as tk
from tkinter import ttk, messagebox

# category -> (field label, list of (item name, usual price, our price))
CATALOG = {
    "Game credits": ("Player ID", [
        ("50 Gems", 49, 44),
        ("150 Gems", 149, 134),
        ("500 Gems", 499, 449),
        ("1,000 Gems", 999, 899),
    ]),
    "Mobile load": ("Mobile number", [
        ("P50 load", 50, 48),
        ("P100 load", 100, 96),
        ("P300 load", 300, 288),
    ]),
    "Gift cards": ("Email", [
        ("P200 card", 200, 190),
        ("P500 card", 500, 475),
    ]),
}

ORDERS_FILE = "orders.txt"


class TopUpApp:
    def __init__(self, root):
        self.root = root
        root.title("Buseng Top-Up")
        root.geometry("380x420")

        ttk.Label(root, text="Category").pack(anchor="w", padx=10, pady=(10, 0))
        self.category = ttk.Combobox(root, values=list(CATALOG), state="readonly")
        self.category.current(0)
        self.category.pack(fill="x", padx=10)
        self.category.bind("<<ComboboxSelected>>", self.refresh_items)

        ttk.Label(root, text="Choose an amount").pack(anchor="w", padx=10, pady=(10, 0))
        self.listbox = tk.Listbox(root, height=6, exportselection=False)
        self.listbox.pack(fill="x", padx=10)
        self.listbox.bind("<<ListboxSelect>>", self.update_total)

        self.field_label = ttk.Label(root, text="")
        self.field_label.pack(anchor="w", padx=10, pady=(10, 0))
        self.account = ttk.Entry(root)
        self.account.pack(fill="x", padx=10)

        self.total_label = ttk.Label(root, text="Select an amount to see the total.")
        self.total_label.pack(anchor="w", padx=10, pady=15)

        ttk.Button(root, text="Buy now", command=self.buy).pack(padx=10)

        self.refresh_items()

    def current_items(self):
        return CATALOG[self.category.get()][1]

    def refresh_items(self, event=None):
        label, items = CATALOG[self.category.get()]
        self.field_label.config(text=label)
        self.listbox.delete(0, tk.END)
        for name, usual, price in items:
            self.listbox.insert(tk.END, f"{name}  -  P{price}  (usual P{usual})")
        self.total_label.config(text="Select an amount to see the total.")

    def selected_item(self):
        chosen = self.listbox.curselection()
        if not chosen:
            return None
        return self.current_items()[chosen[0]]

    def update_total(self, event=None):
        item = self.selected_item()
        if item:
            name, usual, price = item
            self.total_label.config(text=f"Total: P{price}   (you save P{usual - price})")

    def buy(self):
        item = self.selected_item()
        account = self.account.get().strip()
        if item is None:
            messagebox.showwarning("Missing amount", "Please choose an amount.")
            return
        if not account:
            messagebox.showwarning("Missing details", f"Please enter your {CATALOG[self.category.get()][0]}.")
            return
        name, usual, price = item
        try:
            with open(ORDERS_FILE, "a", encoding="utf-8") as file:
                file.write(f"{self.category.get()} | {name} | P{price} | {account}\n")
        except OSError as error:
            messagebox.showerror("File error", str(error))
            return
        messagebox.showinfo("Order saved", f"{name} for P{price} saved to {ORDERS_FILE}.\n(Demo only: no payment taken.)")
        self.account.delete(0, tk.END)


if __name__ == "__main__":
    window = tk.Tk()
    TopUpApp(window)
    window.mainloop()