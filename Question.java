import java.util.Locale;

/** One multiple-choice question with exactly four options. Saved questions are never changed. */
public class Question {
    private final int id;
    private final String text;
    private final String[] options;      // always length 4
    private final int correctOption;     // 1 to 4

    public Question(int id, String text, String[] options, int correctOption) {
        if (id < 1) {
            throw new IllegalArgumentException("Question ID must be 1 or more");
        }
        checkText(text, "Question text");
        if (options == null || options.length != 4) {
            throw new IllegalArgumentException("A question needs exactly four options");
        }
        if (correctOption < 1 || correctOption > 4) {
            throw new IllegalArgumentException("Correct option must be from 1 to 4");
        }
        this.options = options.clone();            // copy so outside code cannot change our array
        for (int i = 0; i < this.options.length; i++) {
            checkText(this.options[i], "Option " + (i + 1));
            this.options[i] = this.options[i].trim();
        }
        this.id = id;
        this.text = text.trim();
        this.correctOption = correctOption;
    }

    private static void checkText(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(label + " cannot be blank");
        }
        if (value.contains("|") || value.contains("\n") || value.contains("\r")) {
            throw new IllegalArgumentException(label + " cannot contain | or line breaks");
        }
    }

    /** Duplicate-comparison key: trimmed and lower-cased with Locale.ROOT. */
    public static String makeKey(String text) {
        return text.trim().toLowerCase(Locale.ROOT);
    }

    public int getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public String[] getOptions() {
        return options.clone();
    }

    public int getCorrectOption() {
        return correctOption;
    }

    public String getKey() {
        return makeKey(text);
    }

    /** Prints the question and its four numbered options. */
    public void showQuestion(int number) {
        System.out.println("Question " + number + ": " + text);
        for (int i = 0; i < options.length; i++) {
            System.out.println((i + 1) + ". " + options[i]);
        }
    }
}
