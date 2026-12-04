import java.time.YearMonth;

public class FinancialAdvisor extends User {
    private final String specialization;

    public FinancialAdvisor(String name, String email, String password, String specialization) {
        super(name, email, password);
        this.specialization = specialization;
    }

    FinancialAdvisor(int id, String name, String email, String passwordHash, String specialization) {
        super(id, name, email, passwordHash);
        this.specialization = specialization;
    }
    public int getAdvisorId() { return getUserId(); }
    public String getSpecialization() { return specialization; }
    @Override public String getRole() { return "Financial Advisor"; }

    public boolean hasAccessTo(User client) { return client.getAuthorizedAdvisor() == this; }

    public String reviewSpending(User client) {
        if (!hasAccessTo(client)) return "Access denied: this user has not authorized you.";
        Report report = new Report();
        report.generateReport(client, YearMonth.now());
        return report.viewSummary();
    }

    public boolean giveRecommendation(User client, String message) {
        if (!hasAccessTo(client)) return false; // the user has not authorized this advisor
        return new Recommendation(this, client, message).send();
    }
}