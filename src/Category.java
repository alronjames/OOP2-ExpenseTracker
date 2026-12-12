public class Category {
    // Used for expenses whose category was deleted
    public static final Category UNCATEGORIZED = new Category(0, "Uncategorized", true);

    private int categoryId;
    private String name;
    private final boolean isDefault;

    public Category(String name, boolean isDefault) { this(0, name, isDefault); }

    Category(int id, String name, boolean isDefault) {
        this.categoryId = id;
        this.name = name;
        this.isDefault = isDefault;
    }
    public int getCategoryId() { return categoryId; }
    void setId(int id) { this.categoryId = id; }
    public String getName() { return name; }
    public boolean isDefault() { return isDefault; }
    public void updateCategory(String newName) {
        this.name = newName;
        Database.updateCategory(this);
    }
    @Override public String toString() { return name; }
}