import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
// Node class representing each element in the BST
class Node {
int key;
Node left, right;
public Node(int item) {
key = item;
left = right = null;
}
}