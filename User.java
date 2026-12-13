/**
 * Abstract base class for everyone who uses the application.
 * Demonstrates encapsulation (private fields) and abstraction (abstract method).
 */
public abstract class User {
    private final int id;
    private String name;

    protected User(int id, String name) {
        this.id = id;
        setName(name);
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    // Validate before changing the field: required, and no '|' because it is the file separator.
    private void setName(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Name is required");
        }
        if (name.contains("|") || name.contains("\n") || name.contains("\r")) {
            throw new IllegalArgumentException("Name cannot contain | or line breaks");
        }
        this.name = name.trim();
    }

    public abstract void showProfile();
}
