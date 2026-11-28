import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
public class HeapGUI2 extends JFrame {
private final HeapEngine heapEngine;
private final HeapVisualPanel visualPanel;
private final JTextField inputField;
private final JComboBox<String> typeComboBox;
public HeapGUI2() {
heapEngine = new HeapEngine(true); // Default to Min-Heap
setTitle("Min/Max Heap Visualizer");
setSize(800, 600);
setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
setLocationRelativeTo(null);
setLayout(new BorderLayout());
// --- CONTROL PANEL (Top) ---
JPanel controlPanel = new JPanel();
controlPanel.setBackground(new Color(240, 242, 245));
typeComboBox = new JComboBox<>(new String[]{"Min-Heap", "Max-Heap"});
inputField = new JTextField(5);
JButton insertButton = new JButton("Insert");
JButton deleteButton = new JButton("Delete Root");
JButton clearButton = new JButton("Clear");
controlPanel.add(new JLabel("Heap Type:"));
controlPanel.add(typeComboBox);
controlPanel.add(new JLabel("Value:"));
controlPanel.add(inputField);
controlPanel.add(insertButton);
controlPanel.add(deleteButton);
controlPanel.add(clearButton);
add(controlPanel, BorderLayout.NORTH);
// --- VISUALIZATION PANEL (Center) ---
visualPanel = new HeapVisualPanel();
add(new JScrollPane(visualPanel), BorderLayout.CENTER);
// --- EVENT LISTENERS ---
typeComboBox.addActionListener(e -> {
boolean isMinHeap = typeComboBox.getSelectedIndex() == 0;
heapEngine.setHeapType(isMinHeap);
visualPanel.repaint();
});
insertButton.addActionListener(e -> handleInsert());
inputField.addActionListener(e -> handleInsert());
deleteButton.addActionListener(e -> {
try {
int removed = heapEngine.extractRoot();
JOptionPane.showMessageDialog(this, "Extracted root element: " + removed);
visualPanel.repaint();
} catch (IllegalStateException ex) {
JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
}
});
clearButton.addActionListener(e -> {
heapEngine.clear();
visualPanel.repaint();
});
}
private void handleInsert() {
try {
int val = Integer.parseInt(inputField.getText().trim());
heapEngine.insert(val);
inputField.setText("");
inputField.requestFocus();
visualPanel.repaint();
} catch (NumberFormatException ex) {
JOptionPane.showMessageDialog(this, "Please enter a valid integer.", "Invalid Input",
JOptionPane.ERROR_MESSAGE);
}
}
// ==========================================
// BACKEND: HEAP IMPLEMENTATION ENGINE
// ==========================================
private static class HeapEngine {
private final ArrayList<Integer> heap = new ArrayList<>();
private boolean isMinHeap;
public HeapEngine(boolean isMinHeap) {
this.isMinHeap = isMinHeap;
}
public void setHeapType(boolean isMinHeap) {
if (this.isMinHeap != isMinHeap) {
this.isMinHeap = isMinHeap;
rebuildHeap();
}
}
public ArrayList<Integer> getHeapData() {
return heap;
}
public void clear() {
heap.clear();
}
public void insert(int val) {
heap.add(val);
siftUp(heap.size() - 1);
}
public int extractRoot() {
if (heap.isEmpty()) throw new IllegalStateException("Heap is empty!");
int rootVal = heap.get(0);
int lastVal = heap.remove(heap.size() - 1);
if (!heap.isEmpty()) {
heap.set(0, lastVal);
siftDown(0);
}
return rootVal;
}
private void rebuildHeap() {
for (int i = (heap.size() / 2) - 1; i >= 0; i--) {
siftDown(i);
}
}
private void siftUp(int index) {
while (index > 0) {
int parent = (index - 1) / 2;
if (compare(heap.get(index), heap.get(parent))) {
swap(index, parent);
index = parent;
} else {
break;
}
}
}
private void siftDown(int index) {
int size = heap.size();
while ((2 * index + 1) < size) {
int left = 2 * index + 1;
int right = 2 * index + 2;
int target = left;
if (right < size && compare(heap.get(right), heap.get(left))) {
target = right;
}
if (compare(heap.get(target), heap.get(index))) {
swap(index, target);
index = target;
} else {
break;
}
}
}
private boolean compare(int child, int parent) {
return isMinHeap ? child < parent : child > parent;
}
private void swap(int i, int j) {
int temp = heap.get(i);
heap.set(i, heap.get(j));
heap.set(j, temp);
}
}
// ==========================================
// FRONTEND: CUSTOM PAINT PANEL FOR DRAWING TREE
// ==========================================
private class HeapVisualPanel extends JPanel {
private final int nodeRadius = 20;
private final int rowHeight = 60;
public HeapVisualPanel() {
setBackground(Color.WHITE);
setPreferredSize(new Dimension(800, 500));
}
@Override
protected void paintComponent(Graphics g) {
super.paintComponent(g);
Graphics2D g2 = (Graphics2D) g;
g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
ArrayList<Integer> data = heapEngine.getHeapData();
if (data.isEmpty()) {
g2.setColor(Color.LIGHT_GRAY);
g2.setFont(new Font("SansSerif", Font.BOLD, 16));
g2.drawString("Heap Empty. Insert nodes to visualize.", getWidth() / 2 - 130, getHeight() / 2);
return;
}
// Recursively draw nodes starting from the root index 0
drawNode(g2, 0, getWidth() / 2, 40, getWidth() / 4, data);
}
private void drawNode(Graphics2D g2, int index, int x, int y, int hGap, ArrayList<Integer> data) {
if (index >= data.size()) return;
int leftChild = 2 * index + 1;
int rightChild = 2 * index + 2;
// Draw connection lines to children first (so they sit behind nodes)
g2.setColor(new Color(150, 150, 150));
g2.setStroke(new BasicStroke(2));
if (leftChild < data.size()) {
g2.drawLine(x, y, x - hGap, y + rowHeight);
drawNode(g2, leftChild, x - hGap, y + rowHeight, hGap / 2, data);
}
if (rightChild < data.size()) {
g2.drawLine(x, y, x + hGap, y + rowHeight);
drawNode(g2, rightChild, x + hGap, y + rowHeight, hGap / 2, data);
}
// Draw current node background circle
g2.setColor(typeComboBox.getSelectedIndex() == 0 ? new Color(70, 130, 180) : new Color(220, 53, 69));
g2.fillOval(x - nodeRadius, y - nodeRadius, nodeRadius * 2, nodeRadius * 2);
// Draw node border outline
g2.setColor(Color.DARK_GRAY);
g2.drawOval(x - nodeRadius, y - nodeRadius, nodeRadius * 2, nodeRadius * 2);
// Print the numerical value inside the node
g2.setColor(Color.WHITE);
g2.setFont(new Font("SansSerif", Font.BOLD, 13));
String valStr = String.valueOf(data.get(index));
FontMetrics fm = g2.getFontMetrics();
int textX = x - fm.stringWidth(valStr) / 2;
int textY = y + fm.getAscent() / 2 - 2;
g2.drawString(valStr, textX, textY);
// Subtle Array-Index mapping display above each node
g2.setColor(Color.GRAY);
g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
g2.drawString("[" + index + "]", x - 8, y - nodeRadius - 4);
}
}
public static void main(String[] args) {
SwingUtilities.invokeLater(() -> new HeapGUI2().setVisible(true));
}
}