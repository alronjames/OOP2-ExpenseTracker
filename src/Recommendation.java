import java.time.LocalDate;

public class Recommendation {
    private int recommendationId;
    private final String message;
    private final LocalDate dateGiven;
    private final FinancialAdvisor advisor;
    private final User recipient;

    public Recommendation(FinancialAdvisor advisor, User recipient, String message) {
        this(0, advisor, recipient, message, LocalDate.now());
    }

    Recommendation(int id, FinancialAdvisor advisor, User recipient, String message, LocalDate date) {
        this.recommendationId = id;
        this.advisor = advisor;
        this.recipient = recipient;
        this.message = message;
        this.dateGiven = date;
    }

    public boolean send() {
        if (!Database.insertRecommendation(this)) return false;
        recipient.getRecommendations().add(this);
        return true;
    }
    public int getRecommendationId() { return recommendationId; }
    void setId(int id) { this.recommendationId = id; }
    public String getMessage() { return message; }
    public LocalDate getDateGiven() { return dateGiven; }
    public FinancialAdvisor getAdvisor() { return advisor; }
    public User getRecipient() { return recipient; }
    public String getAdvisorName() { return advisor.getName(); }

    @Override public String toString() {
        return "[" + dateGiven + "] " + advisor.getName() + ": " + message;
    }
}