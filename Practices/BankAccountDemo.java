
abstract class BankAccount {

    private double balance;
    private double maxBalance;

    // Constructor
    public BankAccount(double initialBalance, double maxBalance) {
        this.balance = initialBalance;
        this.maxBalance = maxBalance;
    }

    // Transformer: Deposit
    public void Deposit(double amount) {
        if (amount > 0 && balance + amount <= maxBalance) {
            balance += amount;
            System.out.println("Deposit successful: " + amount);
        } else {
            System.out.println("Invalid deposit or account limit exceeded.");
        }
    }

    // Transformer: Withdrawal
    public void Withdrawal(double amount) {
        if (amount > 0 && amount <= balance) {
            balance -= amount;
            System.out.println("Withdrawal successful: " + amount);
        } else {
            System.out.println("Insufficient balance or invalid amount.");
        }
    }

    // Observer: Account Balance
    public double ACCOUNT_BALANCE() {
        return balance;
    }

    // Observer: Check if account is empty
    public boolean isAccountEmpty() {
        return balance == 0;
    }

    // Observer: Check if account is full
    public boolean isAccountFull() {
        return balance >= maxBalance;
    }
}

// Child class
class SavingsAccount extends BankAccount {

    public SavingsAccount(double initialBalance, double maxBalance) {
        super(initialBalance, maxBalance);
    }
}

// Main class
public class BankAccountDemo {

    public static void main(String[] args) {

        SavingsAccount account = new SavingsAccount(1000, 5000);

        System.out.println("===== BANK ACCOUNT SYSTEM =====");

        System.out.println("Initial Balance: " + account.ACCOUNT_BALANCE());

        // Deposit
        account.Deposit(2000);
        System.out.println("Balance after deposit: " + account.ACCOUNT_BALANCE());

        // Withdrawal
        account.Withdrawal(500);
        System.out.println("Balance after withdrawal: " + account.ACCOUNT_BALANCE());

        // Observers
        System.out.println("Account Balance: " + account.ACCOUNT_BALANCE());
        System.out.println("Is Account Empty? " + account.isAccountEmpty());
        System.out.println("Is Account Full? " + account.isAccountFull());

        // Withdraw remaining balance
        account.Withdrawal(2500);

        System.out.println("Final Balance: " + account.ACCOUNT_BALANCE());
        System.out.println("Is Account Empty? " + account.isAccountEmpty());
    }
}
