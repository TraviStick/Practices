import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
public class ClinicScheduler extends JFrame {
// Graph Data Structure: Adjacency List
// Maps a vertex (Entity) to a list of its connected vertices (Appointments)
private final Map<String, List<String>> graph = new HashMap<>();
// UI Components
private final DefaultListModel<String> entitiesListModel = new DefaultListModel<>();
private final JList<String> entitiesList = new JList<>(entitiesListModel);
private final DefaultTableModel appointmentsTableModel;
private final JTable appointmentsTable;
private final JTextField entityNameField = new JTextField(10);
private final JComboBox<String> entityTypeBox = new JComboBox<>(new String[]{"Doctor",
"Patient"});
private final JComboBox<String> sourceCombo = new JComboBox<>();
private final JComboBox<String> targetCombo = new JComboBox<>();
private final JTextField appointmentTimeField = new JTextField(10);
public ClinicScheduler() {
setTitle("Clinic Scheduler System (Graph Based)");
setSize(850, 500);
setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
setLocationRelativeTo(null);
setLayout(new BorderLayout(10, 10));
// --- Left Panel: Manage Vertices (Doctors/Patients) ---
JPanel leftPanel = new JPanel(new BorderLayout(5, 5));
leftPanel.setBorder(BorderFactory.createTitledBorder("Manage Clinic Entities (Vertices)"));
JPanel entityInputPanel = new JPanel(new GridLayout(3, 2, 5, 5));
entityInputPanel.add(new JLabel("Name:"));
entityInputPanel.add(entityNameField);
entityInputPanel.add(new JLabel("Type:"));
entityInputPanel.add(entityTypeBox);
JButton addEntityBtn = new JButton("Add Entity");
JButton deleteEntityBtn = new JButton("Delete Entity");
entityInputPanel.add(addEntityBtn);
entityInputPanel.add(deleteEntityBtn);
leftPanel.add(entityInputPanel, BorderLayout.NORTH);
leftPanel.add(new JScrollPane(entitiesList), BorderLayout.CENTER);
// --- Right Panel: Manage Edges (Appointments) ---
JPanel rightPanel = new JPanel(new BorderLayout(5, 5));
rightPanel.setBorder(BorderFactory.createTitledBorder("Schedule Appointments (Edges)"));
JPanel edgeInputPanel = new JPanel(new GridLayout(4, 2, 5, 5));
edgeInputPanel.add(new JLabel("Doctor/Patient 1:"));
edgeInputPanel.add(sourceCombo);
edgeInputPanel.add(new JLabel("Doctor/Patient 2:"));
edgeInputPanel.add(targetCombo);
edgeInputPanel.add(new JLabel("Schedule Details:"));
edgeInputPanel.add(appointmentTimeField);
JPanel edgeActionPanel = new JPanel(new FlowLayout());
JButton addEdgeBtn = new JButton("Book");
JButton editEdgeBtn = new JButton("Edit Selected");
JButton deleteEdgeBtn = new JButton("Cancel Appt");
edgeActionPanel.add(addEdgeBtn);
edgeActionPanel.add(editEdgeBtn);
edgeActionPanel.add(deleteEdgeBtn);
JPanel edgeTopContainer = new JPanel(new BorderLayout());
edgeTopContainer.add(edgeInputPanel, BorderLayout.CENTER);
edgeTopContainer.add(edgeActionPanel, BorderLayout.SOUTH);
rightPanel.add(edgeTopContainer, BorderLayout.NORTH);
String[] columns = {"Entity A", "Entity B", "Schedule Details"};
appointmentsTableModel = new DefaultTableModel(columns, 0);
appointmentsTable = new JTable(appointmentsTableModel);
rightPanel.add(new JScrollPane(appointmentsTable), BorderLayout.CENTER);
// Split Pane layout setup
JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, leftPanel, rightPanel);
splitPane.setDividerLocation(300);
add(splitPane, BorderLayout.CENTER);// --- Event Listeners (CRUD Operations) ---
// 1. CREATE VERTEX: Add Doctor or Patient
addEntityBtn.addActionListener(e -> {
String name = entityNameField.getText().trim();
String type = (String) entityTypeBox.getSelectedItem();
if (name.isEmpty()) {
JOptionPane.showMessageDialog(this, "Please enter a name.");
return;
}
String vertexKey = name + " (" + type + ")";
if (graph.containsKey(vertexKey)) {
JOptionPane.showMessageDialog(this, "Entity already exists!");
return;
}
// Add to Graph structure
graph.put(vertexKey, new ArrayList<>());
// Update UI
entitiesListModel.addElement(vertexKey);
sourceCombo.addItem(vertexKey);
targetCombo.addItem(vertexKey);
entityNameField.setText("");
});
// 2. DELETE VERTEX: Remove Doctor/Patient and all their connections
deleteEntityBtn.addActionListener(e -> {
String selected = entitiesList.getSelectedValue();
if (selected == null) {
JOptionPane.showMessageDialog(this, "Select an entity from the list to delete.");
return;
}
// Remove from graph data structure
graph.remove(selected);
for (List<String> neighbors : graph.values()) {
neighbors.removeIf(edge -> edge.startsWith(selected + " ->") || edge.endsWith("-> " +
selected));
}
// Sync UI components
entitiesListModel.removeElement(selected);
sourceCombo.removeItem(selected);
targetCombo.removeItem(selected);
refreshAppointmentsTable();
});
// 3. CREATE EDGE: Connect Doctor and Patient with a schedule
addEdgeBtn.addActionListener(e -> {
String p1 = (String) sourceCombo.getSelectedItem();
String p2 = (String) targetCombo.getSelectedItem();
String details = appointmentTimeField.getText().trim();
if (p1 == null || p2 == null || p1.equals(p2)) {
JOptionPane.showMessageDialog(this, "Select two different valid entities.");
return;
}
if (details.isEmpty()) {
JOptionPane.showMessageDialog(this, "Please enter schedule details (e.g., Time/Room).");
return;
}
// Create undirected graph edge representation
graph.get(p1).add(p2 + " [" + details + "]");
graph.get(p2).add(p1 + " [" + details + "]");
refreshAppointmentsTable();
appointmentTimeField.setText("");
});
// 4. UPDATE EDGE: Edit an existing appointment details
editEdgeBtn.addActionListener(e -> {
int selectedRow = appointmentsTable.getSelectedRow();
if (selectedRow == -1) {
JOptionPane.showMessageDialog(this, "Select an appointment from the table to edit.");
return;
}
String p1 = (String) appointmentsTableModel.getValueAt(selectedRow, 0);
String p2 = (String) appointmentsTableModel.getValueAt(selectedRow, 1);
String oldDetails = (String) appointmentsTableModel.getValueAt(selectedRow, 2);
String newDetails = JOptionPane.showInputDialog(this, "Edit schedule details:", oldDetails);
if (newDetails == null || newDetails.trim().isEmpty()) return;
// Remove old graph edge relationships
graph.get(p1).remove(p2 + " [" + oldDetails + "]");graph.get(p2).remove(p1 + " [" + oldDetails + "]");
// Insert updated edge data
graph.get(p1).add(p2 + " [" + newDetails.trim() + "]");
graph.get(p2).add(p1 + " [" + newDetails.trim() + "]");
refreshAppointmentsTable();
});
// 5. DELETE EDGE: Cancel an existing appointment link
deleteEdgeBtn.addActionListener(e -> {
int selectedRow = appointmentsTable.getSelectedRow();
if (selectedRow == -1) {
JOptionPane.showMessageDialog(this, "Select an appointment from the table to cancel.");
return;
}
String p1 = (String) appointmentsTableModel.getValueAt(selectedRow, 0);
String p2 = (String) appointmentsTableModel.getValueAt(selectedRow, 1);
String details = (String) appointmentsTableModel.getValueAt(selectedRow, 2);
// Sever the graph connections
graph.get(p1).remove(p2 + " [" + details + "]");
graph.get(p2).remove(p1 + " [" + details + "]");
refreshAppointmentsTable();
});
}
// Helper method to sync the visual table panel with the inner map graph state
private void refreshAppointmentsTable() {
appointmentsTableModel.setRowCount(0);
List<String> renderedEdges = new ArrayList<>();
for (Map.Entry<String, List<String>> entry : graph.entrySet()) {
String nodeA = entry.getKey();
for (String connection : entry.getValue()) {
// Parse the target node name and schedule metadata
int splitIndex = connection.indexOf(" [");
String nodeB = connection.substring(0, splitIndex);
String details = connection.substring(splitIndex + 2, connection.length() - 1);
// Prevent duplicates in visual table since it's an undirected graph
String uniqueEdgeId = nodeA.compareTo(nodeB) < 0 ? nodeA + "||" + nodeB : nodeB + "||" +
nodeA;
if (!renderedEdges.contains(uniqueEdgeId)) {
renderedEdges.add(uniqueEdgeId);
appointmentsTableModel.addRow(new Object[]{nodeA, nodeB, details});
}
}
}
}
public static void main(String[] args) {
SwingUtilities.invokeLater(() -> new ClinicScheduler().setVisible(true));
}
}