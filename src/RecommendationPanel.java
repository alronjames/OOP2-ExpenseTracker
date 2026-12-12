import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class RecommendationPanel extends JPanel {
    private final User user;
    private final JPanel cards = new JPanel();

    public RecommendationPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout());
        setBackground(AppStyle.BACKGROUND);
        JPanel page = AppStyle.page();

        page.add(AppStyle.pageTitle("Recommendations", "Personal guidance shared by your financial advisor."), BorderLayout.NORTH);

        cards.setLayout(new BoxLayout(cards, BoxLayout.Y_AXIS));
        cards.setOpaque(false);
        JScrollPane scroll = new JScrollPane(cards);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(AppStyle.BACKGROUND);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        page.add(scroll, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
        refresh(false);
    }

    public void refreshOnOpen() {
        refresh(false);
    }

    public int getRecommendationCount() {
        return user.getRecommendations().size();
    }

    private void refresh(boolean notify) {
        if (!Database.refreshRecommendations(user)) {
            if (notify) Toast.showError(this, "Could not refresh recommendations. Please try again.");
            return;
        }
        cards.removeAll();
        if (user.getRecommendations().isEmpty()) {
            EmptyState empty = new EmptyState("No recommendations yet",
                    "Advice from your financial advisor will appear here.");
            empty.setPreferredSize(new Dimension(560, 300));
            empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, 340));
            cards.add(empty);
        } else {
            List<Recommendation> recommendations = new ArrayList<>(user.getRecommendations());
            recommendations.sort(Comparator.comparing(Recommendation::getDateGiven)
                    .thenComparingInt(Recommendation::getRecommendationId).reversed());
            for (Recommendation recommendation : recommendations) {
                ModernCard card = new ModernCard(new BorderLayout(0, 12));
                card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
                card.setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
                JPanel metadata = new JPanel(new BorderLayout(10, 0));
                metadata.setOpaque(false);
                String advisorName = recommendation.getAdvisorName();
                metadata.add(new UITheme.AvatarBadge(advisorName, 38), BorderLayout.WEST);
                JPanel details = new JPanel();
                details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));
                details.setOpaque(false);
                JLabel advisor = new JLabel(advisorName);
                advisor.setForeground(Theme.NAVY);
                advisor.setFont(Theme.font(Font.BOLD, UITheme.BODY_SIZE));
                JLabel date = new JLabel("Shared " + AppStyle.date(recommendation.getDateGiven()));
                date.setForeground(UITheme.MUTED_TEXT);
                date.setFont(Theme.font(Font.PLAIN, UITheme.HELPER_SIZE));
                details.add(advisor);
                details.add(Box.createVerticalStrut(3));
                details.add(date);
                metadata.add(details, BorderLayout.CENTER);
                String messageText = recommendation.getMessage();
                String category = null;
                String categoryPrefix = "Category: ";
                int separator = messageText.indexOf("\n\n");
                if (messageText.startsWith(categoryPrefix) && separator > categoryPrefix.length()) {
                    category = messageText.substring(categoryPrefix.length(), separator).trim();
                    messageText = messageText.substring(separator + 2).trim();
                }
                JPanel messageContent = new JPanel();
                messageContent.setLayout(new BoxLayout(messageContent, BoxLayout.Y_AXIS));
                messageContent.setOpaque(false);
                if (category != null) {
                    JLabel categoryLabel = new JLabel("Category: " + category);
                    categoryLabel.setFont(Theme.font(Font.BOLD, UITheme.HELPER_SIZE));
                    categoryLabel.setForeground(UITheme.TEAL);
                    categoryLabel.setBackground(UITheme.MINT);
                    categoryLabel.setOpaque(true);
                    categoryLabel.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(UITheme.MINT, 10),
                            BorderFactory.createEmptyBorder(5, 9, 5, 9)));
                    categoryLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
                    messageContent.add(categoryLabel);
                    messageContent.add(Box.createVerticalStrut(8));
                }
                JTextArea message = new JTextArea(messageText);
                message.setEditable(false);
                message.setFocusable(false);
                message.setLineWrap(true);
                message.setWrapStyleWord(true);
                message.setOpaque(false);
                message.setBorder(BorderFactory.createEmptyBorder());
                message.setForeground(UITheme.BODY_TEXT);
                message.setFont(Theme.font(Font.PLAIN, UITheme.BODY_SIZE));
                message.setColumns(54);
                message.setRows(Math.max(2, Math.min(10, (message.getText().length() / 54) + 1)));
                message.setAlignmentX(Component.LEFT_ALIGNMENT);
                messageContent.add(message);
                card.add(metadata, BorderLayout.NORTH);
                card.add(messageContent, BorderLayout.CENTER);
                card.setAlignmentX(Component.LEFT_ALIGNMENT);
                cards.add(card);
                cards.add(Box.createVerticalStrut(12));
            }
        }
        cards.revalidate();
        cards.repaint();
        if (notify) Toast.showSuccess(this, "Recommendations refreshed");
    }
}