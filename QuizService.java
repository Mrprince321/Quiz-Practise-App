import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

/** Holds the record lists and performs the project actions. No console input happens here. */
public class QuizService {
    private final ArrayList<Student> students = new ArrayList<>();
    private final ArrayList<Question> questions = new ArrayList<>();
    private final ArrayList<QuizAttempt> attempts = new ArrayList<>();
    private final HashSet<String> questionKeys = new HashSet<>();

    private int nextStudentId = 1;
    private int nextQuestionId = 1;
    private int nextAttemptId = 1;

    private final FileManager files;

    public QuizService(FileManager files) {
        this.files = files;
    }

    // ------------------------------------------------------------------ startup

    /** Loads all files into temporary lists first; the data is accepted only if every record is valid. */
    public void loadData() throws IOException {
        files.createFolder();
        List<Student> loadedStudents = files.loadStudents();
        List<Question> loadedQuestions = files.loadQuestions();
        List<QuizAttempt> loadedAttempts = files.loadAttempts(loadedStudents, loadedQuestions);

        students.clear();
        questions.clear();
        attempts.clear();
        questionKeys.clear();
        students.addAll(loadedStudents);
        questions.addAll(loadedQuestions);
        attempts.addAll(loadedAttempts);

        for (Question q : questions) {          // the set is rebuilt, never saved
            questionKeys.add(q.getKey());
        }
        nextStudentId = 1;
        for (Student s : students) {
            nextStudentId = Math.max(nextStudentId, s.getId() + 1);
        }
        nextQuestionId = 1;
        for (Question q : questions) {
            nextQuestionId = Math.max(nextQuestionId, q.getId() + 1);
        }
        nextAttemptId = 1;
        for (QuizAttempt a : attempts) {
            nextAttemptId = Math.max(nextAttemptId, a.getId() + 1);
        }
    }

    // ------------------------------------------------------------------ students

    public Student registerStudent(String name) throws IOException {
        Student student = new Student(nextStudentId, name);   // validates the name
        students.add(student);
        try {
            files.saveStudents(students);
        } catch (IOException e) {
            students.remove(student);                          // cancel the change in memory
            throw e;
        }
        nextStudentId++;
        return student;
    }

    public Student findStudent(int id) {
        for (Student s : students) {
            if (s.getId() == id) {
                return s;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ questions

    public boolean isDuplicateQuestion(String text) {
        return questionKeys.contains(text.trim().toLowerCase(Locale.ROOT));
    }

    public Question addQuestion(String text, String[] options, int correctOption) throws IOException {
        if (isDuplicateQuestion(text)) {
            throw new IllegalArgumentException("Question already exists");
        }
        Question question = new Question(nextQuestionId, text, options, correctOption);
        questions.add(question);
        try {
            files.saveQuestions(questions);
        } catch (IOException e) {
            questions.remove(question);
            throw e;
        }
        questionKeys.add(question.getKey());       // add the key after saving
        nextQuestionId++;
        return question;
    }

    public List<Question> getQuestions() {
        return new ArrayList<>(questions);
    }

    public Question findQuestion(int id) {
        for (Question q : questions) {
            if (q.getId() == id) {
                return q;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ quiz

    public boolean canStartQuiz() {
        return questions.size() >= QuizAttempt.QUIZ_LENGTH;
    }

    /** The first five questions in saved list order. */
    public List<Question> startQuiz() {
        return new ArrayList<>(questions.subList(0, QuizAttempt.QUIZ_LENGTH));
    }

    /** One point per answer that matches the correct option of the question with that ID. */
    public int calculateScore(int[] questionIds, int[] selectedAnswers) {
        int score = 0;
        for (int i = 0; i < selectedAnswers.length; i++) {
            Question q = findQuestion(questionIds[i]);
            if (q != null && selectedAnswers[i] == q.getCorrectOption()) {
                score++;
            }
        }
        return score;
    }

    public QuizAttempt saveAttempt(int studentId, int[] questionIds, int[] answers)
            throws IOException {
        int score = calculateScore(questionIds, answers);
        QuizAttempt attempt = new QuizAttempt(nextAttemptId, studentId, questionIds, answers, score);
        attempts.add(attempt);
        try {
            files.saveAttempts(attempts);
        } catch (IOException e) {
            attempts.remove(attempt);
            throw e;
        }
        nextAttemptId++;
        return attempt;
    }

    // ------------------------------------------------------------------ attempts and reports

    public void showStudentAttempts(int studentId) {
        boolean found = false;
        for (QuizAttempt a : attempts) {
            if (a.getStudentId() == studentId) {
                a.showResult();
                found = true;
            }
        }
        if (!found) {
            System.out.println("No attempts yet");
        }
    }

    public void showAllAttempts() {
        if (attempts.isEmpty()) {
            System.out.println("No attempts yet");
            return;
        }
        for (QuizAttempt a : attempts) {
            Student s = findStudent(a.getStudentId());
            String who = (s == null) ? "Student " + a.getStudentId()
                    : "Student " + s.getId() + " (" + s.getName() + ")";
            System.out.print(who + " | ");
            a.showResult();
        }
    }

    public List<String> buildReportLines() {
        List<String> lines = new ArrayList<>();
        lines.add("Quiz Practice Report");
        lines.add("Students: " + students.size());
        lines.add("Questions: " + questions.size());
        lines.add("Completed attempts: " + attempts.size());
        if (attempts.isEmpty()) {
            lines.add("No attempts yet");
        } else {
            int highest = 0;
            int total = 0;
            for (QuizAttempt a : attempts) {
                highest = Math.max(highest, a.getScore());
                total += a.getScore();
            }
            double average = (double) total / attempts.size();   // decimal division
            lines.add("Highest score: " + highest + " / " + QuizAttempt.QUIZ_LENGTH);
            lines.add(String.format(Locale.ROOT, "Average score: %.2f / %d",
                    average, QuizAttempt.QUIZ_LENGTH));
        }
        lines.add("Best score per student:");
        if (students.isEmpty()) {
            lines.add("No records found");
        }
        for (Student s : students) {
            int best = -1;
            for (QuizAttempt a : attempts) {
                if (a.getStudentId() == s.getId()) {
                    best = Math.max(best, a.getScore());
                }
            }
            String result = (best < 0) ? "No attempts yet" : best + " / " + QuizAttempt.QUIZ_LENGTH;
            lines.add("Student " + s.getId() + " " + s.getName() + ": " + result);
        }
        return lines;
    }

    public void showReport() {
        for (String line : buildReportLines()) {
            System.out.println(line);
        }
    }

    public void saveReport() throws IOException {
        files.saveReport(buildReportLines());
    }
}
