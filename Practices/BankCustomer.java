import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.LinkedList;
import java.util.Queue;
// Bank Customer Class
class BankCustomer {
private int ticketNumber;
private String transactionType;
public BankCustomer(int ticketNumber, String transactionType) {
this.ticketNumber = ticketNumber;
this.transactionType = transactionType;
}
public int getTicketNumber() { return ticketNumber; }
public String getTransactionType() { return transactionType; }
@Override
public String toString() {
return "[Ticket #" + ticketNumber + " (" + transactionType + ")]";
}
}