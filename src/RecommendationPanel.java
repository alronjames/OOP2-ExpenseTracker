import javax.swing.*;
import java.awt.*;

public class RecommendationPanel extends JPanel {
    private final User user;
    private final JPanel cards = new JPanel();

    public RecommendationPanel(User user) {
        this.user = user;
        setLayout(new BorderLayout());
        setBackground(AppStyle.BACKGROUND);
        JPanel page = AppStyle.page();

        JButton refreshButton = new JButton("Refresh");
        AppStyle.secondary(refreshButton);
        refreshButton.addActionListener(e -> refresh());
        JPanel heading = new JPanel(new BorderLayout(10, 0));
        heading.setOpaque(false);
        heading.add(AppStyle.pageTitle("Recommendations", "Personal guidance shared by your financial advisor."), BorderLayout.CENTER);
        heading.add(refreshButton, BorderLayout.EAST);
        page.add(heading, BorderLayout.NORTH);

        cards.setLayout(new BoxLayout(cards, BoxLayout.Y_AXIS));
        cards.setBackground(AppStyle.BACKGROUND);
        JScrollPane scroll = new JScrollPane(cards);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(AppStyle.BACKGROUND);
        page.add(scroll, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
        refresh();
    }

    private void refresh() {
        if (!Database.refreshRecommendations(user)) return;
        cards.removeAll();
        if (user.getRecommendations().isEmpty()) {
            JPanel empty = new JPanel(new GridBagLayout());
            empty.setBackground(AppStyle.SURFACE);
            empty.setBorder(Theme.roundedBorder(AppStyle.BORDER, 10));
            JLabel message = new JLabel("No recommendations yet. Advice from your advisor will appear here.");
            message.setForeground(AppStyle.MUTED);
            empty.add(message);
            cards.add(empty);
        } else {
            for (Recommendation recommendation : user.getRecommendations()) {
                JPanel card = new JPanel(new BorderLayout(0, 12));
                card.setBackground(AppStyle.SURFACE);
                card.setBorder(BorderFactory.createCompoundBorder(Theme.roundedBorder(AppStyle.BORDER, 10),
                        BorderFactory.createEmptyBorder(16, 18, 16, 18)));
                JPanel metadata = new JPanel(new BorderLayout(8, 4));
                metadata.setOpaque(false);
                JLabel date = new JLabel("SHARED " + AppStyle.date(recommendation.getDateGiven()));
                date.setForeground(AppStyle.TEAL);
                date.setFont(date.getFont().deriveFont(Font.BOLD, 11f));
                JLabel advisor = new JLabel("From " + recommendation.getAdvisorName());
                advisor.setForeground(AppStyle.MUTED);
                advisor.setFont(Theme.font(Font.PLAIN, 12));
                metadata.add(date, BorderLayout.NORTH);
                metadata.add(advisor, BorderLayout.SOUTH);
                JTextArea message = new JTextArea(recommendation.getMessage());
                message.setEditable(false);
                message.setLineWrap(true);
                message.setWrapStyleWord(true);
                message.setOpaque(false);
                message.setFont(message.getFont().deriveFont(14f));
                card.add(metadata, BorderLayout.NORTH);
                card.add(message, BorderLayout.CENTER);
                card.setAlignmentX(Component.LEFT_ALIGNMENT);
                cards.add(card);
                cards.add(Box.createVerticalStrut(12));
            }
        }
        cards.revalidate();
        cards.repaint();
    }
}