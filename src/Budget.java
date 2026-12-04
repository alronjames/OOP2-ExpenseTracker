public class Budget {
    private int budgetId; // assigned by the database
    private final User owner;
    private final String month; // format YYYY-MM
    private double limitAmount;

    public Budget(User owner, String month) {
        this.owner = owner;
        this.month = month;
    }

    Budget(int id, User owner, String month, double limit) {
        this(owner, month);
        this.budgetId = id;
        this.limitAmount = limit;
    }
    public int getBudgetId() { return budgetId; }
    void setId(int id) { this.budgetId = id; }
    public User getOwner() { return owner; }
    public String getMonth() { return month; }
    public void setBudget(double limit) {
        this.limitAmount = limit;
        Database.saveBudget(this);
    }
    public double getLimitAmount() { return limitAmount; }
    public double getRemainingBalance(double totalExpenses) { return limitAmount - totalExpenses; }

    // True when a budget is set and the month's expenses have reached or passed it (Use Case 6 warning)
    public boolean isLimitReached(double totalExpenses) {
        return limitAmount > 0 && totalExpenses >= limitAmount - 0.005;
    }
}