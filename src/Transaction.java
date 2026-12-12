import java.time.LocalDate;

public abstract class Transaction {
    private int transactionId; // assigned by the database
    private double amount;
    private LocalDate date;
    private String description;

    Transaction(double amount, LocalDate date, String description) {
        this.amount = amount;
        this.date = date;
        this.description = description;
    }
    public int getId() { return transactionId; }
    void setId(int id) { this.transactionId = id; }
    public double getAmount() { return amount; }
    public LocalDate getDate() { return date; }
    public String getDescription() { return description; }
    public void setAmount(double a) { this.amount = a; }
    public void setDate(LocalDate d) { this.date = d; }
    public void setDescription(String d) { this.description = d; }
    public abstract String getDetails();
}