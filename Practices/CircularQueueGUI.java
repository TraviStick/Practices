import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
public class CircularQueueGUI extends JFrame {
private int capacity = 10;
private int[] queue = new int[capacity];
private int front = -1;
private int rear = -1;
private int count = 0;
private JTextField inputField;
private JTextArea displayArea;
private JLabel statusLabel;
public CircularQueueGUI() {
setTitle("Circular Queue GUI in Java");
setSize(450, 350);
setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
setLayout(new BorderLayout(10, 10));
// Top Panel for Input and Buttons
JPanel controlPanel = new JPanel();
controlPanel.setLayout(new FlowLayout());
inputField = new JTextField(8);
JButton enqueueBtn = new JButton("Enqueue");
JButton dequeueBtn = new JButton("Dequeue");
JButton displayBtn = new JButton("Display");
controlPanel.add(new JLabel("Value:"));
controlPanel.add(inputField);
controlPanel.add(enqueueBtn);
controlPanel.add(dequeueBtn);
controlPanel.add(displayBtn);
add(controlPanel, BorderLayout.NORTH);
// Center Panel for Displaying Queue State
displayArea = new JTextArea();
displayArea.setEditable(false);
displayArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
add(new JScrollPane(displayArea), BorderLayout.CENTER);
// Bottom Status Label
statusLabel = new JLabel("Queue is empty. Capacity: " + capacity, JLabel.CENTER);
add(statusLabel, BorderLayout.SOUTH);
// Action Listeners
enqueueBtn.addActionListener(new ActionListener() {
@Override
public void actionPerformed(ActionEvent e) {
try {
int val = Integer.parseInt(inputField.getText());
enqueue(val);
inputField.setText("");
updateDisplay();
} catch (NumberFormatException ex) {
statusLabel.setText("Please enter a valid integer.");
}
}
});
dequeueBtn.addActionListener(new ActionListener() {
@Override
public void actionPerformed(ActionEvent e) {
dequeue();
updateDisplay();
}
});
displayBtn.addActionListener(new ActionListener() {
@Override
public void actionPerformed(ActionEvent e) {
updateDisplay();
}
});
updateDisplay();
}
private boolean isFull() {
return count == capacity;
}
private boolean isEmpty() {
return count == 0;
}
private void enqueue(int val) {
if (isFull()) {
statusLabel.setText("Overflow! Queue is full.");
return;
}
if (isEmpty()) {
front = 0;
}
rear = (rear + 1) % capacity;
queue[rear] = val;
count++;
statusLabel.setText("Inserted " + val);
}
private void dequeue() {
if (isEmpty()) {
statusLabel.setText("Underflow! Queue is empty.");
return;
}
int removedVal = queue[front];
if (front == rear) {
// Queue has only one element
front = -1;
rear = -1;
} else {
front = (front + 1) % capacity;
}
count--;
statusLabel.setText("Removed " + removedVal);
}
private void updateDisplay() {
StringBuilder sb = new StringBuilder();
sb.append("--- Circular Queue State ---\n");
sb.append("Capacity : ").append(capacity).append("\n");
sb.append("Front : ").append(front).append("\n");
sb.append("Rear : ").append(rear).append("\n");
sb.append("Count : ").append(count).append("\n\n");
sb.append("Array Elements:\n");
for (int i = 0; i < capacity; i++) {
sb.append("Index ").append(i).append(": ");
boolean occupied = false;
if (!isEmpty()) {
if (front <= rear) {
if (i >= front && i <= rear) occupied = true;
} else {
if (i >= front || i <= rear) occupied = true;
}
}
if (occupied) {
sb.append("[ ").append(queue[i]).append(" ]");
} else {
sb.append("[ ]");
}
if (i == front) sb.append(" <--- FRONT");
if (i == rear) sb.append(" <--- REAR");
sb.append("\n");
}
displayArea.setText(sb.toString());
}
public static void main(String[] args) {
SwingUtilities.invokeLater(new Runnable() {
public void queueRun() {}
@Override
public void run() {
new CircularQueueGUI().setVisible(true);
}
});
}
}