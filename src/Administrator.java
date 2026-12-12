public class Administrator extends User {
    public Administrator(String name, String email, String password) {
        super(name, email, password);
    }

    Administrator(int id, String name, String email, String passwordHash) {
        super(id, name, email, passwordHash);
    }
    public int getAdminId() { return getUserId(); }
    @Override public String getRole() { return "Administrator"; }

    // Remove a user account. Returns false if it is this admin.
    public boolean manageUsers(User target) {
        if (target == this) return false;
        if (!Database.deleteUser(target)) return false;
        for (User u : DataStore.users) {
            if (u.getAuthorizedAdvisor() == target) u.setAuthorizedAdvisorLocal(null);
        }
        return DataStore.users.remove(target);
    }

    // target == null -> add newName | newName == null -> delete target | otherwise rename target
    public boolean manageCategories(Category target, String newName) {
        if (target == null) {
            if (newName == null || newName.isBlank() || exists(newName)) return false;
            Category c = new Category(newName.trim(), false);
            if (!Database.insertCategory(c)) return false;
            DataStore.categories.add(c);
            return true;
        }
        if (newName == null) {
            if (target.isDefault()) return false;
            if (!Database.deleteCategory(target)) return false;
            return DataStore.categories.remove(target);
        }
        if (newName.isBlank() || exists(newName)) return false;
        target.updateCategory(newName.trim());
        return true;
    }

    private boolean exists(String name) {
        for (Category c : DataStore.categories) {
            if (c.getName().equalsIgnoreCase(name.trim())) return true;
        }
        return false;
    }
}