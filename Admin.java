/** The built-in administrator (ID 0). */
public class Admin extends User {

    public Admin() {
        super(0, "Admin");
    }

    @Override
    public void showProfile() {
        System.out.println("Admin | ID " + getId() + " | " + getName());
    }
}
