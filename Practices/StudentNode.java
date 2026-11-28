import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
// Student Node class for BST
class StudentNode {
int id;
String name;
String course;
StudentNode left, right;
public StudentNode(int id, String name, String course) {
this.id = id;
this.name = name;
this.course = course;
left = right = null;
}
}