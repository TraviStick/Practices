import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.Comparator;
import java.util.PriorityQueue;
// Class representing a Food Order
class FoodOrder implements Comparable<FoodOrder> {
private String customerName;
private String foodItem;
private int priorityTime; // Prep time in minutes (used as heap priority)
public FoodOrder(String customerName, String foodItem, int priorityTime) {
this.customerName = customerName;
this.foodItem = foodItem;
this.priorityTime = priorityTime;
}
public String getCustomerName() { return customerName; }
public String getFoodItem() { return foodItem; }
public int getPriorityTime() { return priorityTime; }
// Min-Heap comparison based on priorityTime (lowest prep time gets highest priority)
@Override
public int compareTo(FoodOrder other) {
return Integer.compare(this.priorityTime, other.priorityTime);
}
}
public class RestaurantHeapSystem extends JFrame {
// Priority Queue acts as our Min-Heap data structure
private PriorityQueue<FoodOrder> orderHeap;
// GUI Components
private JTextField nameField, itemField, timeField;
private JTable orderTable;
private DefaultTableModel tableModel;
public RestaurantHeapSystem() {
orderHeap = new PriorityQueue<>();
setTitle("Restaurant Priority Order System (Heap-based)");
setSize(750, 500);
setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
setLocationRelativeTo(null);
// Main Layout
setLayout(new BorderLayout(10, 10));
// --- TOP PANEL: INPUT FORM ---
JPanel inputPanel = new JPanel(new GridLayout(2, 4, 8, 8));
inputPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
inputPanel.setBackground(new Color(245, 245, 245));
nameField = new JTextField();
itemField = new JTextField();
timeField = new JTextField();
inputPanel.add(new JLabel("Customer Name:"));
inputPanel.add(new JLabel("Food Item:"));
inputPanel.add(new JLabel("Prep Time (Mins - Heap Key):"));
inputPanel.add(new JLabel("Action:"));
inputPanel.add(nameField);
inputPanel.add(itemField);
inputPanel.add(timeField);
JButton addButton = new JButton("Add Order (Push)");
addButton.setBackground(new Color(46, 139, 87));
addButton.setForeground(Color.WHITE);
inputPanel.add(addButton);
add(inputPanel, BorderLayout.NORTH);
// --- CENTER PANEL: TABLE DISPLAYING HEAP ORDERS ---
tableModel = new DefaultTableModel(new String[]{"Customer", "Food Item", "Prep Time (Mins)"},
0);
orderTable = new JTable(tableModel);
add(new JScrollPane(orderTable), BorderLayout.CENTER);
// --- BOTTOM PANEL: PROCESSING ORDERS VIA HEAP ---
JPanel controlPanel = new JPanel();
controlPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
JButton processButton = new JButton("Process Next Quick Order (Pop Heap)");
processButton.setBackground(new Color(220, 20, 60));
processButton.setForeground(Color.WHITE);
controlPanel.add(processButton);
add(controlPanel, BorderLayout.SOUTH);
// --- EVENT LISTENERS ---
addButton.addActionListener(e -> addOrderToHeap());
processButton.addActionListener(e -> processNextOrder());
}
private void addOrderToHeap() {
String name = nameField.getText().trim();
String item = itemField.getText().trim();
String timeStr = timeField.getText().trim();
if (name.isEmpty() || item.isEmpty() || timeStr.isEmpty()) {
JOptionPane.showMessageDialog(this, "Please fill in all fields!", "Error",
JOptionPane.ERROR_MESSAGE);
return;
}
try {
int time = Integer.parseInt(timeStr);
FoodOrder newOrder = new FoodOrder(name, item, time);
// Push into PriorityQueue (Heap insertion)
orderHeap.add(newOrder);
refreshTable();
nameField.setText("");
itemField.setText("");
timeField.setText("");
} catch (NumberFormatException ex) {
JOptionPane.showMessageDialog(this, "Prep time must be a valid number!", "Error",
JOptionPane.ERROR_MESSAGE);
}
}
private void processNextOrder() {
if (orderHeap.isEmpty()) {JOptionPane.showMessageDialog(this, "No orders left in the queue!", "Information",
JOptionPane.INFORMATION_MESSAGE);
return;
}
// Pop from PriorityQueue (Extracts minimum/root element from Heap)
FoodOrder nextOrder = orderHeap.poll();
JOptionPane.showMessageDialog(this,
"Now Preparing:\nCustomer: " + nextOrder.getCustomerName() +
"\nItem: " + nextOrder.getFoodItem() +
"\nPrep Time: " + nextOrder.getPriorityTime() + " mins",
"Order Processed", JOptionPane.INFORMATION_MESSAGE);
refreshTable();
}
private void refreshTable() {
tableModel.setRowCount(0); // Clear table
// Convert to array or iterate to show sorted heap structure visually
for (FoodOrder order : orderHeap) {
tableModel.addRow(new Object[]{order.getCustomerName(), order.getFoodItem(),
order.getPriorityTime()});
}
}
public static void main(String[] args) {
SwingUtilities.invokeLater(() -> {
new RestaurantHeapSystem().setVisible(true);
});
}
}