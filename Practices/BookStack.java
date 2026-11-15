// BookStack.java
public class BookStack {
private static class Node {
private Book book;
private Node next;
public Node(Book book) {
this.book = book;
}
}
private Node top;
private int size;
public BookStack() {
this.top = null;
this.size = 0;
}
public void push(Book book) {
Node newNode = new Node(book);
newNode.next = top;
top = newNode;
size++;
}
public Book pop() {
if (isEmpty()) return null;
Book poppedBook = top.book;
top = top.next;
size--;
return poppedBook;
}
public Book peek() {
if (isEmpty()) return null;
return top.book;
}
public boolean isEmpty() {
return top == null;
}
public int getSize() {
return size;
}
// Helper method to convert stack contents to an array for GUI display
public String[] toArrayStrings() {
String[] arr = new String[size];
Node current = top;
int i = 0;
while (current != null) {
arr[i++] = current.book.toString();
current = current.next;
}
return arr;
}
}