"""topup_gui.py - simple top-up store GUI (tkinter) with Create/Read/Update/Delete."""
import tkinter as tk
from tkinter import ttk, messagebox

import orders as ops
from catalog import CATALOG


class TopUpApp:
    def __init__(self, root):
        self.root = root
        root.title("Buseng Top-Up")
        root.geometry("640x620")
        self.orders = ops.load_orders()

        # ----- order form -----
        ttk.Label(root, text="Category").pack(anchor="w", padx=10, pady=(10, 0))
        self.category = ttk.Combobox(root, values=list(CATALOG), state="readonly")
        self.category.current(0)
        self.category.pack(fill="x", padx=10)
        self.category.bind("<<ComboboxSelected>>", self.refresh_items)

        ttk.Label(root, text="Amount").pack(anchor="w", padx=10, pady=(10, 0))
        self.listbox = tk.Listbox(root, height=5, exportselection=False)
        self.listbox.pack(fill="x", padx=10)
        self.listbox.bind("<<ListboxSelect>>", self.update_total)

        self.field_label = ttk.Label(root, text="")
        self.field_label.pack(anchor="w", padx=10, pady=(10, 0))
        self.account = ttk.Entry(root)
        self.account.pack(fill="x", padx=10)

        self.total_label = ttk.Label(root, text="")
        self.total_label.pack(anchor="w", padx=10, pady=8)

        # ----- CRUD buttons -----
        buttons = ttk.Frame(root)
        buttons.pack(padx=10)
        ttk.Button(buttons, text="Add order", command=self.add_order).pack(side="left", padx=4)
        ttk.Button(buttons, text="Update selected", command=self.update_order).pack(side="left", padx=4)
        ttk.Button(buttons, text="Delete selected", command=self.delete_order).pack(side="left", padx=4)
        ttk.Button(buttons, text="Clear form", command=self.clear_form).pack(side="left", padx=4)

        # ----- order table (Read) -----
        ttk.Label(root, text="Orders (click a row to edit or delete it)").pack(anchor="w", padx=10, pady=(12, 0))
        columns = ("id", "category", "item", "price", "account")
        self.table = ttk.Treeview(root, columns=columns, show="headings", height=8)
        for name in columns:
            self.table.heading(name, text=name.title())
            self.table.column(name, width=100)
        self.table.column("id", width=40)
        self.table.pack(fill="both", expand=True, padx=10)
        self.table.bind("<<TreeviewSelect>>", self.on_row_select)

        self.summary_label = ttk.Label(root, text="")
        self.summary_label.pack(anchor="w", padx=10, pady=8)

        self.refresh_items()
        self.refresh_table()

    # ---------- form helpers ----------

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

    def form_values(self):
        item = self.selected_item()
        item_name = item[0] if item else ""
        return self.category.get(), item_name, self.account.get()

    def clear_form(self):
        self.account.delete(0, tk.END)
        self.listbox.selection_clear(0, tk.END)
        self.table.selection_set(())
        self.total_label.config(text="Select an amount to see the total.")

    def selected_order_id(self):
        chosen = self.table.selection()
        if not chosen:
            return None
        return int(chosen[0])

    # ---------- table (READ) ----------

    def refresh_table(self):
        self.table.delete(*self.table.get_children())
        for order in self.orders:
            self.table.insert("", tk.END, iid=str(order["id"]),
                              values=(order["id"], order["category"], order["item"],
                                      f"P{order['price']}", order["account"]))
        self.summary_label.config(
            text=f"Orders: {len(self.orders)}   Total sales: P{ops.total_sales(self.orders)}")

    def on_row_select(self, event=None):
        order_id = self.selected_order_id()
        if order_id is None:
            return
        order = ops.get_order(self.orders, order_id)
        self.category.set(order["category"])
        self.refresh_items()
        names = [item[0] for item in self.current_items()]
        if order["item"] in names:
            index = names.index(order["item"])
            self.listbox.selection_clear(0, tk.END)
            self.listbox.selection_set(index)
            self.update_total()
        self.account.delete(0, tk.END)
        self.account.insert(0, order["account"])

    # ---------- CRUD actions ----------

    def save(self):
        """Save to file; return True on success."""
        try:
            ops.save_orders(self.orders)
        except OSError as error:
            messagebox.showerror("File error", str(error))
            return False
        return True

    def add_order(self):
        """CREATE"""
        category, item_name, account = self.form_values()
        try:
            ops.create_order(self.orders, category, item_name, account)
        except ValueError as error:
            messagebox.showwarning("Cannot add order", str(error))
            return
        if self.save():
            self.refresh_table()
            self.clear_form()
            messagebox.showinfo("Order added", "Order saved. (Demo only: no payment taken.)")

    def update_order(self):
        """UPDATE"""
        order_id = self.selected_order_id()
        if order_id is None:
            messagebox.showwarning("Nothing selected", "Click an order in the table first.")
            return
        category, item_name, account = self.form_values()
        try:
            ops.update_order(self.orders, order_id, category, item_name, account)
        except ValueError as error:
            messagebox.showwarning("Cannot update order", str(error))
            return
        if self.save():
            self.refresh_table()
            messagebox.showinfo("Order updated", f"Order {order_id} updated.")

    def delete_order(self):
        """DELETE"""
        order_id = self.selected_order_id()
        if order_id is None:
            messagebox.showwarning("Nothing selected", "Click an order in the table first.")
            return
        if not messagebox.askyesno("Delete order", f"Delete order {order_id}?"):
            return
        ops.delete_order(self.orders, order_id)
        if self.save():
            self.refresh_table()
            self.clear_form()


if __name__ == "__main__":
    window = tk.Tk()
    TopUpApp(window)
    window.mainloop()
