import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// In-memory copy of the database tables. It is loaded from MySQL once when the app starts;
// every change is saved to MySQL by the model classes.
public class DataStore {
    public static final List<User> users = new ArrayList<>();
    public static final List<Category> categories = new ArrayList<>();

    static {
        try {
            Database.loadAll(users, categories);
        } catch (SQLException e) {
            Database.fatal(e);
        }
    }

    public static User findByName(String name) {
        for (User u : users) {
            if (u.getName().equalsIgnoreCase(name)) return u;
        }
        return null;
    }
}