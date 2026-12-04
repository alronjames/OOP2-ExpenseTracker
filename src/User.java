import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

public class User {
    private int userId; // assigned by the database
    private final String name;
    private final String email;
    private final String passwordHash;
    private final TransactionList transactions = new TransactionList(this);
    private final List<Budget> budgets = new ArrayList<>();
    private final List<Recommendation> recommendations = new ArrayList<>();
    private FinancialAdvisor authorizedAdvisor; // null = no advisor has access

    public User(String name, String email, String password) {
        this(0, name, email, hash(password));
    }

    // used when loading from the database (password is already hashed)
    protected User(int id, String name, String email, String passwordHash) {
        this.userId = id;
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public int getUserId() { return userId; }
    void setId(int id) { this.userId = id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    String getPasswordHash() { return passwordHash; }
    public String getRole() { return "User"; }
    public List<Transaction> getTransactions() { return transactions; }
    public List<Recommendation> getRecommendations() { return recommendations; }

    public Budget getBudget(YearMonth month) {
        for (Budget b : budgets) {
            if (b.getMonth().equals(month.toString())) return b;
        }
        Budget b = new Budget(this, month.toString()); // saved to the database when the limit is set
        budgets.add(b);
        return b;
    }

    // loading helpers (no database writes)
    void addLoadedTransaction(Transaction t) { transactions.addLoaded(t); }
    void addLoadedBudget(Budget b) { budgets.add(b); }
    void setAuthorizedAdvisorLocal(FinancialAdvisor a) { this.authorizedAdvisor = a; }

    public boolean register() {
        if (DataStore.findByName(name) != null) return false;
        if (!Database.insertUser(this)) return false;
        DataStore.users.add(this);
        return true;
    }

    public boolean login(String password) { return passwordHash.equals(hash(password)); }

    // The user decides which Financial Advisor may view their spending summaries (read-only)
    public void authorizeAdvisor(FinancialAdvisor advisor) {
        FinancialAdvisor previous = this.authorizedAdvisor;
        this.authorizedAdvisor = advisor;
        if (!Database.updateAuthorizedAdvisor(this)) this.authorizedAdvisor = previous; // save failed: keep old state
    }
    public void revokeAdvisor() {
        FinancialAdvisor previous = this.authorizedAdvisor;
        this.authorizedAdvisor = null;
        if (!Database.updateAuthorizedAdvisor(this)) this.authorizedAdvisor = previous;
    }
    public FinancialAdvisor getAuthorizedAdvisor() { return authorizedAdvisor; }

    public void logout() { /* nothing to clear: the session ends when the window closes */ }

    public static String hash(String text) {
        try {
            byte[] bytes = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override public String toString() { return name + " (" + getRole() + ")"; }
}