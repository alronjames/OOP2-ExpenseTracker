import javax.swing.JOptionPane;
import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// All MySQL reads and writes live here.
public final class Database {
    private Database() {}

    // ---------- errors ----------
    static void fatal(SQLException e) {
        e.printStackTrace();
        JOptionPane.showMessageDialog(null,
                "Cannot connect to the database.\n\n1. Start MySQL in the XAMPP Control Panel.\n"
                        + "2. Make sure the 'expense_tracker' database exists.\n\nDetails: " + e.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
        System.exit(1);
    }

    private static boolean fail(SQLException e) {
        e.printStackTrace();
        JOptionPane.showMessageDialog(null, "Database error: " + e.getMessage(),
                "Database Error", JOptionPane.ERROR_MESSAGE);
        return false;
    }

    private static int generatedId(PreparedStatement ps) throws SQLException {
        try (ResultSet rs = ps.getGeneratedKeys()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private static Integer nullableId(int id) { return id == 0 ? null : id; }

    private static void setNullableInt(PreparedStatement ps, int index, Integer v) throws SQLException {
        if (v == null) ps.setNull(index, Types.INTEGER); else ps.setInt(index, v);
    }

    // ---------- load everything at startup ----------
    static void loadAll(List<User> users, List<Category> categories) throws SQLException {
        try (Connection c = DBConnection.get()) {
            seedIfEmpty(c);

            Map<Integer, Category> catById = new HashMap<>();
            try (Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery("SELECT category_id, name, is_default FROM categories ORDER BY category_id")) {
                while (rs.next()) {
                    Category cat = new Category(rs.getInt(1), rs.getString(2), rs.getBoolean(3));
                    categories.add(cat);
                    catById.put(cat.getCategoryId(), cat);
                }
            }

            Map<Integer, User> userById = new HashMap<>();
            Map<Integer, Integer> advisorOf = new HashMap<>();
            try (Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery("SELECT user_id, name, email, password_hash, role, specialization, "
                         + "authorized_advisor_id FROM users ORDER BY user_id")) {
                while (rs.next()) {
                    int id = rs.getInt(1);
                    String name = rs.getString(2), email = rs.getString(3), hash = rs.getString(4);
                    String role = rs.getString(5), spec = rs.getString(6);
                    User u = switch (role) {
                        case "ADMIN" -> new Administrator(id, name, email, hash);
                        case "ADVISOR" -> new FinancialAdvisor(id, name, email, hash, spec == null ? "General" : spec);
                        default -> new User(id, name, email, hash);
                    };
                    users.add(u);
                    userById.put(id, u);
                    int adv = rs.getInt(7);
                    if (!rs.wasNull()) advisorOf.put(id, adv);
                }
            }
            for (Map.Entry<Integer, Integer> e : advisorOf.entrySet()) {
                User client = userById.get(e.getKey());
                User adv = userById.get(e.getValue());
                if (client != null && adv instanceof FinancialAdvisor fa) client.setAuthorizedAdvisorLocal(fa);
            }

            try (Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery("SELECT transaction_id, user_id, type, name, amount, trans_date, category_id "
                         + "FROM transactions ORDER BY transaction_id")) {
                while (rs.next()) {
                    User owner = userById.get(rs.getInt(2));
                    if (owner == null) continue;
                    String name = rs.getString(4);
                    double amount = rs.getDouble(5);
                    LocalDate date = rs.getDate(6).toLocalDate();
                    Transaction t;
                    if ("INCOME".equals(rs.getString(3))) {
                        t = new Income(name, amount, date);
                    } else {
                        int catId = rs.getInt(7);
                        Category cat = rs.wasNull() ? Category.UNCATEGORIZED
                                : catById.getOrDefault(catId, Category.UNCATEGORIZED);
                        t = new Expense(name, amount, cat, date);
                    }
                    t.setId(rs.getInt(1));
                    owner.addLoadedTransaction(t);
                }
            }

            try (Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery("SELECT budget_id, user_id, month, limit_amount FROM budgets")) {
                while (rs.next()) {
                    User owner = userById.get(rs.getInt(2));
                    if (owner != null) owner.addLoadedBudget(new Budget(rs.getInt(1), owner, rs.getString(3), rs.getDouble(4)));
                }
            }

            try (Statement s = c.createStatement();
                 ResultSet rs = s.executeQuery("SELECT recommendation_id, advisor_id, user_id, message, date_given "
                         + "FROM recommendations ORDER BY recommendation_id")) {
                while (rs.next()) {
                    User adv = userById.get(rs.getInt(2));
                    User client = userById.get(rs.getInt(3));
                    if (adv instanceof FinancialAdvisor fa && client != null) {
                        client.getRecommendations().add(new Recommendation(rs.getInt(1), fa, client,
                                rs.getString(4), rs.getDate(5).toLocalDate()));
                    }
                }
            }
        }
    }

    // First run: add the default categories and the three test accounts
    private static void seedIfEmpty(Connection c) throws SQLException {
        if (count(c, "categories") == 0) {
            try (PreparedStatement ps = c.prepareStatement("INSERT INTO categories (name, is_default) VALUES (?, 1)")) {
                for (String n : new String[]{"Food", "Transport", "Bills", "Shopping", "Health", "Other"}) {
                    ps.setString(1, n);
                    ps.executeUpdate();
                }
            }
        }
        if (count(c, "users") == 0) {
            String sql = "INSERT INTO users (name, email, password_hash, role, specialization) VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                Object[][] rows = {
                        {"admin", "admin@tracker.com", "admin123", "ADMIN", null},
                        {"advisor", "advisor@tracker.com", "advisor123", "ADVISOR", "Budget Planning"},
                        {"user", "user@tracker.com", "user123", "USER", null}};
                for (Object[] r : rows) {
                    ps.setString(1, (String) r[0]);
                    ps.setString(2, (String) r[1]);
                    ps.setString(3, User.hash((String) r[2]));
                    ps.setString(4, (String) r[3]);
                    ps.setString(5, (String) r[4]);
                    ps.executeUpdate();
                }
            }
        }
    }

    private static int count(Connection c, String table) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM " + table)) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    // ---------- users ----------
    static boolean insertUser(User u) {
        String role = u instanceof Administrator ? "ADMIN" : u instanceof FinancialAdvisor ? "ADVISOR" : "USER";
        String spec = u instanceof FinancialAdvisor fa ? fa.getSpecialization() : null;
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO users (name, email, password_hash, role, specialization) VALUES (?, ?, ?, ?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getName());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPasswordHash());
            ps.setString(4, role);
            ps.setString(5, spec);
            ps.executeUpdate();
            u.setId(generatedId(ps));
            return true;
        } catch (SQLException e) {
            return fail(e);
        }
    }

    static boolean deleteUser(User u) {
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
            ps.setInt(1, u.getUserId());
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            return fail(e);
        }
    }

    static boolean updateAuthorizedAdvisor(User u) {
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement("UPDATE users SET authorized_advisor_id = ? WHERE user_id = ?")) {
            FinancialAdvisor a = u.getAuthorizedAdvisor();
            setNullableInt(ps, 1, a == null ? null : a.getUserId());
            ps.setInt(2, u.getUserId());
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            return fail(e);
        }
    }

    // ---------- categories ----------
    static boolean insertCategory(Category cat) {
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement("INSERT INTO categories (name, is_default) VALUES (?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cat.getName());
            ps.setBoolean(2, cat.isDefault());
            ps.executeUpdate();
            cat.setId(generatedId(ps));
            return true;
        } catch (SQLException e) {
            return fail(e);
        }
    }

    static boolean updateCategory(Category cat) {
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement("UPDATE categories SET name = ? WHERE category_id = ?")) {
            ps.setString(1, cat.getName());
            ps.setInt(2, cat.getCategoryId());
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            return fail(e);
        }
    }

    static boolean deleteCategory(Category cat) {
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement("DELETE FROM categories WHERE category_id = ?")) {
            ps.setInt(1, cat.getCategoryId());
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            return fail(e);
        }
    }

    // ---------- transactions ----------
    static boolean insertTransaction(User owner, Transaction t) {
        String sql = "INSERT INTO transactions (user_id, type, name, amount, trans_date, category_id) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, owner.getUserId());
            ps.setString(2, t instanceof Expense ? "EXPENSE" : "INCOME");
            ps.setString(3, t.getDescription());
            ps.setBigDecimal(4, java.math.BigDecimal.valueOf(t.getAmount()));
            ps.setDate(5, Date.valueOf(t.getDate()));
            setNullableInt(ps, 6, t instanceof Expense e ? nullableId(e.getCategory().getCategoryId()) : null);
            ps.executeUpdate();
            t.setId(generatedId(ps));
            return true;
        } catch (SQLException e) {
            return fail(e);
        }
    }

    static boolean updateTransaction(Transaction t) {
        String sql = "UPDATE transactions SET name = ?, amount = ?, trans_date = ?, category_id = ? WHERE transaction_id = ?";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, t.getDescription());
            ps.setBigDecimal(2, java.math.BigDecimal.valueOf(t.getAmount()));
            ps.setDate(3, Date.valueOf(t.getDate()));
            setNullableInt(ps, 4, t instanceof Expense e ? nullableId(e.getCategory().getCategoryId()) : null);
            ps.setInt(5, t.getId());
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            return fail(e);
        }
    }

    static boolean deleteTransaction(Transaction t) {
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement("DELETE FROM transactions WHERE transaction_id = ?")) {
            ps.setInt(1, t.getId());
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            return fail(e);
        }
    }

    // ---------- budgets ----------
    static boolean saveBudget(Budget b) {
        try (Connection c = DBConnection.get()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE budgets SET limit_amount = ? WHERE user_id = ? AND month = ?")) {
                ps.setBigDecimal(1, java.math.BigDecimal.valueOf(b.getLimitAmount()));
                ps.setInt(2, b.getOwner().getUserId());
                ps.setString(3, b.getMonth());
                if (ps.executeUpdate() > 0) return true;
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO budgets (user_id, month, limit_amount) VALUES (?, ?, ?)",
                    Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, b.getOwner().getUserId());
                ps.setString(2, b.getMonth());
                ps.setBigDecimal(3, java.math.BigDecimal.valueOf(b.getLimitAmount()));
                ps.executeUpdate();
                b.setId(generatedId(ps));
            }
            return true;
        } catch (SQLException e) {
            return fail(e);
        }
    }

    // ---------- recommendations ----------
    static boolean insertRecommendation(Recommendation r) {
        String sql = "INSERT INTO recommendations (advisor_id, user_id, message, date_given) VALUES (?, ?, ?, ?)";
        try (Connection c = DBConnection.get();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, r.getAdvisor().getUserId());
            ps.setInt(2, r.getRecipient().getUserId());
            ps.setString(3, r.getMessage());
            ps.setDate(4, Date.valueOf(r.getDateGiven()));
            ps.executeUpdate();
            r.setId(generatedId(ps));
            return true;
        } catch (SQLException e) {
            return fail(e);
        }
    }

    static boolean refreshRecommendations(User recipient) {
        Map<Integer, FinancialAdvisor> advisors = new HashMap<>();
        for (User user : DataStore.users) {
            if (user instanceof FinancialAdvisor advisor) advisors.put(user.getUserId(), advisor);
        }

        List<Recommendation> recommendations = new ArrayList<>();
        String sql = "SELECT recommendation_id, advisor_id, message, date_given FROM recommendations "
                + "WHERE user_id = ? ORDER BY recommendation_id DESC";
        try (Connection c = DBConnection.get(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, recipient.getUserId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    FinancialAdvisor advisor = advisors.get(rs.getInt("advisor_id"));
                    if (advisor == null) continue;
                    recommendations.add(new Recommendation(rs.getInt("recommendation_id"), advisor, recipient,
                            rs.getString("message"), rs.getDate("date_given").toLocalDate()));
                }
            }
        } catch (SQLException e) {
            return fail(e);
        }

        recipient.getRecommendations().clear();
        recipient.getRecommendations().addAll(recommendations);
        return true;
    }
}