/** A registered student. IDs start from 1. */
public class Student extends User {

    public Student(int id, String name) {
        super(id, name);
        if (id < 1) {
            throw new IllegalArgumentException("Student ID must be 1 or more");
        }
    }

    @Override
    public void showProfile() {
        System.out.println("Student | ID " + getId() + " | " + getName());
    }
}
