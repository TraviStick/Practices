import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
public class StackLibraryGUI extends JFrame {
private BookStack returnPile;
// UI Elements
private JTextField txtIsbn;
private JTextField txtTitle;
private JTextField txtAuthor;
private DefaultListModel<String> listModel;
private JList<String> visualList;
private JLabel lblStatus;
public StackLibraryGUI() {
returnPile = new BookStack();
initializeUI();
}
private void initializeUI() {
// Main window configurations
setTitle("Library Return Management System (Stack GUI)");
setSize(750, 450);
setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
setLocationRelativeTo(null);
setLayout(new BorderLayout(10, 10));
// --- TITLE HEADER ---
JLabel lblHeader = new JLabel("📚 Book Return Desk Tracker (LIFO Stack)", JLabel.CENTER);
lblHeader.setFont(new Font("Arial", Font.BOLD, 18));
lblHeader.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
add(lblHeader, BorderLayout.NORTH);
// --- LEFT PANEL: Operations and Input Form ---
JPanel leftPanel = new JPanel();
leftPanel.setLayout(new BoxLayout(leftPanel, BoxLayout.Y_AXIS));
leftPanel.setBorder(BorderFactory.createTitledBorder("Manage Returns"));
leftPanel.setPreferredSize(new Dimension(320, 400));
// Form fields
JPanel formPanel = new JPanel(new GridLayout(3, 2, 5, 10));
formPanel.setMaximumSize(new Dimension(300, 100));
formPanel.add(new JLabel("Title:"));
txtTitle = new JTextField();
formPanel.add(txtTitle);
formPanel.add(new JLabel("Author:"));
txtAuthor = new JTextField();
formPanel.add(txtAuthor);
formPanel.add(new JLabel("ISBN:"));
txtIsbn = new JTextField();
formPanel.add(txtIsbn);
leftPanel.add(formPanel);
leftPanel.add(Box.createRigidArea(new Dimension(0, 15)));
// Action Buttons
JButton btnPush = new JButton("Push Book (Add to Pile)");
JButton btnPop = new JButton("Pop Book (Process & Shelve)");
JButton btnPeek = new JButton("Peek Book (Check Top)");
btnPush.setAlignmentX(Component.CENTER_ALIGNMENT);
btnPop.setAlignmentX(Component.CENTER_ALIGNMENT);
btnPeek.setAlignmentX(Component.CENTER_ALIGNMENT);
// Styling buttons to fill widths slightly
Dimension btnSize = new Dimension(250, 30);
btnPush.setMaximumSize(btnSize);
btnPop.setMaximumSize(btnSize);
btnPeek.setMaximumSize(btnSize);
leftPanel.add(btnPush);
leftPanel.add(Box.createRigidArea(new Dimension(0, 10)));
leftPanel.add(btnPop);
leftPanel.add(Box.createRigidArea(new Dimension(0, 10)));
leftPanel.add(btnPeek);
add(leftPanel, BorderLayout.WEST);
// --- RIGHT PANEL: Visual Stack Representation ---
JPanel rightPanel = new JPanel(new BorderLayout());
rightPanel.setBorder(BorderFactory.createTitledBorder("Current Return Desk Pile (Top of Pile is onTop)"));
listModel = new DefaultListModel<>();
visualList = new JList<>(listModel);
visualList.setFont(new Font("Monospaced", Font.PLAIN, 12));
visualList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
// Render top item with a distinct background or marker
visualList.setCellRenderer(new DefaultListCellRenderer() {
@Override
public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean
isSelected, boolean cellHasFocus) {
JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected,
cellHasFocus);
if (index == 0) {
label.setText("🔥 [TOP] " + value.toString());
label.setBackground(new Color(230, 245, 255));
label.setFont(label.getFont().deriveFont(Font.BOLD));
} else {
label.setText(" ║ " + value.toString());
}
return label;
}
});
JScrollPane scrollPane = new JScrollPane(visualList);
rightPanel.add(scrollPane, BorderLayout.CENTER);
add(rightPanel, BorderLayout.CENTER);
// --- SOUTH PANEL: Live Status Strip ---
lblStatus = new JLabel("System Ready. Return pile is empty.");
lblStatus.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
lblStatus.setForeground(Color.BLUE);
add(lblStatus, BorderLayout.SOUTH);
// --- ACTION LISTENERS ---
// PUSH ACTION
btnPush.addActionListener(new ActionListener() {
@Override
public void actionPerformed(ActionEvent e) {
String title = txtTitle.getText().trim();
String author = txtAuthor.getText().trim();
String isbn = txtIsbn.getText().trim();
if (title.isEmpty() || author.isEmpty() || isbn.isEmpty()) {
JOptionPane.showMessageDialog(StackLibraryGUI.this, "Please fill in all book details beforeadding.", "Input Error", JOptionPane.ERROR_MESSAGE);
return;
}
Book newBook = new Book(isbn, title, author);
returnPile.push(newBook);
// Clear fields
txtTitle.setText("");
txtAuthor.setText("");
txtIsbn.setText("");
updateVisualStack();
lblStatus.setText("Added: \"" + newBook.getTitle() + "\" to the top of the pile.");
}
});
// POP ACTION
btnPop.addActionListener(new ActionListener() {
@Override
public void actionPerformed(ActionEvent e) {
if (returnPile.isEmpty()) {
JOptionPane.showMessageDialog(StackLibraryGUI.this, "No books in the pile to process!",
"Stack Empty", JOptionPane.WARNING_MESSAGE);
return;
}
Book processed = returnPile.pop();
updateVisualStack();
lblStatus.setText("Shelved and removed from stack: " + processed.getTitle());
}
});
// PEEK ACTION
btnPeek.addActionListener(new ActionListener() {
@Override
public void actionPerformed(ActionEvent e) {
Book topBook = returnPile.peek();
if (topBook == null) {
lblStatus.setText("The pile is currently empty.");
JOptionPane.showMessageDialog(StackLibraryGUI.this, "The return stack is empty.", "StackPeek", JOptionPane.INFORMATION_MESSAGE);
} else {
lblStatus.setText("Inspecting top item.");
JOptionPane.showMessageDialog(StackLibraryGUI.this, "Next up for shelving:\n" +
topBook.toString(), "Peek Top Book", JOptionPane.INFORMATION_MESSAGE);
}
}
});
// Add some initialization placeholder items
returnPile.push(new Book("978-0134685991", "Effective Java", "Joshua Bloch"));
returnPile.push(new Book("978-0132350884", "Clean Code", "Robert C. Martin"));
updateVisualStack();
}
// Refreshes the JList components to match internal data state
private void updateVisualStack() {
listModel.clear();
String[] stackItems = returnPile.toArrayStrings();
for (String item : stackItems) {
listModel.addElement(item);
}
if (returnPile.isEmpty()) {
lblStatus.setText("Pile is empty. All books re-shelved.");
}
}
public static void main(String[] args) {
// Run GUI thread safely
SwingUtilities.invokeLater(new Runnable() {
@Override
public void run() {
new StackLibraryGUI().setVisible(true);
}
});
}
}