import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

/** Console menus. This is the only class that reads from the keyboard. */
public class Main {
    private static final Scanner SCANNER = new Scanner(System.in);
    private static final QuizService SERVICE = new QuizService(new FileManager("data"));
    private static final Admin ADMIN = new Admin();

    public static void main(String[] args) {
        try {
            SERVICE.loadData();
        } catch (IOException e) {
            System.out.println("Data error: " + e.getMessage());
            System.out.println("Fix the file in the data folder and start again.");
            return;
        }

        boolean running = true;
        while (running) {
            System.out.println();
            System.out.println("MAIN MENU");
            System.out.println("1. Register student");
            System.out.println("2. Admin menu");
            System.out.println("3. Student menu");
            System.out.println("0. Exit");
            switch (readChoice(0, 3)) {
                case 1:
                    registerStudent();
                    break;
                case 2:
                    showAdminMenu();
                    break;
                case 3:
                    showStudentMenu();
                    break;
                default:
                    running = false;
            }
        }
        System.out.println("Goodbye.");
    }

    // ------------------------------------------------------------------ menus

    private static void registerStudent() {
        String name = readRequired("Student name: ");
        try {
            Student s = SERVICE.registerStudent(name);
            System.out.println("Student registered. Your ID is " + s.getId() + ".");
        } catch (IOException e) {
            System.out.println("Could not save: " + e.getMessage());
        }
    }

    public static void showAdminMenu() {
        User user = ADMIN;          // polymorphism: the Admin version of showProfile() runs
        user.showProfile();
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("ADMIN MENU");
            System.out.println("1. Add question");
            System.out.println("2. View question bank");
            System.out.println("3. View attempts");
            System.out.println("4. View reports");
            System.out.println("0. Back");
            switch (readChoice(0, 4)) {
                case 1:
                    addQuestion();
                    break;
                case 2:
                    viewQuestionBank();
                    break;
                case 3:
                    SERVICE.showAllAttempts();
                    break;
                case 4:
                    viewReports();
                    break;
                default:
                    back = true;
            }
        }
    }

    public static void showStudentMenu() {
        Student student = askStudent();
        if (student == null) {
            return;
        }
        User user = student;        // polymorphism again
        user.showProfile();
        boolean back = false;
        while (!back) {
            System.out.println();
            System.out.println("STUDENT MENU");
            System.out.println("1. Take quiz");
            System.out.println("2. View my attempts");
            System.out.println("0. Back");
            switch (readChoice(0, 2)) {
                case 1:
                    takeQuiz(student);
                    break;
                case 2:
                    SERVICE.showStudentAttempts(student.getId());
                    break;
                default:
                    back = true;
            }
        }
    }

    // ------------------------------------------------------------------ actions

    private static Student askStudent() {
        while (true) {
            String text = readLine("Enter student ID (or b to go back): ").trim();
            if (text.equalsIgnoreCase("b")) {
                return null;
            }
            try {
                int id = Integer.parseInt(text);
                Student s = SERVICE.findStudent(id);
                if (s != null) {
                    return s;
                }
                System.out.println("Student ID " + id + " not found.");
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
            }
        }
    }

    private static void addQuestion() {
        String text;
        while (true) {
            text = readRequired("Question text: ");
            if (SERVICE.isDuplicateQuestion(text)) {
                System.out.println("Question already exists");
            } else {
                break;
            }
        }
        String[] options = new String[4];
        for (int i = 0; i < options.length; i++) {
            options[i] = readRequired("Option " + (i + 1) + ": ");
        }
        int correct = readInt("Correct option number 1 to 4: ", 1, 4);
        try {
            Question q = SERVICE.addQuestion(text, options, correct);
            System.out.println("Question saved with ID " + q.getId() + ".");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        } catch (IOException e) {
            System.out.println("Could not save: " + e.getMessage());
        }
    }

    private static void viewQuestionBank() {
        List<Question> list = SERVICE.getQuestions();
        if (list.isEmpty()) {
            System.out.println("No records found");
            return;
        }
        for (Question q : list) {
            String[] o = q.getOptions();
            System.out.println("ID " + q.getId() + " | " + q.getText());
            for (int i = 0; i < o.length; i++) {
                System.out.println("   " + (i + 1) + ". " + o[i]);
            }
            System.out.println("   Correct option: " + q.getCorrectOption());
        }
    }

    private static void viewReports() {
        SERVICE.showReport();
        if (readYesNo("Save report? (y/n): ")) {
            try {
                SERVICE.saveReport();
                System.out.println("Report saved to data/report.txt");
            } catch (IOException e) {
                System.out.println("Could not save: " + e.getMessage());
            }
        }
    }

    private static void takeQuiz(Student student) {
        if (!SERVICE.canStartQuiz()) {
            System.out.println("Add at least five questions first.");
            return;
        }
        List<Question> quiz = SERVICE.startQuiz();
        int[] questionIds = new int[QuizAttempt.QUIZ_LENGTH];
        int[] answers = new int[QuizAttempt.QUIZ_LENGTH];

        for (int i = 0; i < quiz.size(); i++) {
            System.out.println();
            quiz.get(i).showQuestion(i + 1);
            questionIds[i] = quiz.get(i).getId();
            answers[i] = readInt("Your answer: ", 1, 4);
        }

        try {
            QuizAttempt attempt = SERVICE.saveAttempt(student.getId(), questionIds, answers);
            System.out.println();
            System.out.println("Selected answers: " + Arrays.toString(attempt.getAnswers()));
            System.out.println("Score: " + attempt.getScore() + " / " + QuizAttempt.QUIZ_LENGTH);
            System.out.println("Attempt " + attempt.getId() + " saved.");
            System.out.println("Correct options:");
            for (int i = 0; i < quiz.size(); i++) {
                Question q = quiz.get(i);
                String mark = (answers[i] == q.getCorrectOption()) ? "correct" : "wrong";
                System.out.println("Question " + (i + 1) + ": option " + q.getCorrectOption()
                        + " (" + q.getOptions()[q.getCorrectOption() - 1] + ") - your answer was "
                        + mark);
            }
        } catch (IOException e) {
            System.out.println("Could not save the attempt: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ input helpers

    /** Reads a line. If the input has ended, the program stops cleanly. */
    private static String readLine(String prompt) {
        System.out.print(prompt);
        if (!SCANNER.hasNextLine()) {
            System.out.println();
            System.out.println("Input ended. Goodbye.");
            System.exit(0);
        }
        return SCANNER.nextLine();
    }

    private static int readInt(String prompt, int min, int max) {
        while (true) {
            String text = readLine(prompt).trim();
            try {
                int value = Integer.parseInt(text);
                if (value >= min && value <= max) {
                    return value;
                }
            } catch (NumberFormatException e) {
                // fall through to the error message
            }
            System.out.println("Please enter a number from " + min + " to " + max + ".");
        }
    }

    private static int readChoice(int min, int max) {
        return readInt("Enter choice: ", min, max);
    }

    private static String readRequired(String prompt) {
        while (true) {
            String text = readLine(prompt).trim();
            if (text.isEmpty()) {
                System.out.println("This field is required.");
            } else if (text.contains("|")) {
                System.out.println("The | character is not allowed.");
            } else {
                return text;
            }
        }
    }

    private static boolean readYesNo(String prompt) {
        while (true) {
            String text = readLine(prompt).trim();
            if (text.equalsIgnoreCase("y")) {
                return true;
            }
            if (text.equalsIgnoreCase("n")) {
                return false;
            }
            System.out.println("Please enter y or n.");
        }
    }
}
