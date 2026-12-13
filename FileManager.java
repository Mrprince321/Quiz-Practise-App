import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads and writes the project text files in the data folder (UTF-8, one record per line). */
public class FileManager {
    private static final String STUDENTS = "students.txt";
    private static final String QUESTIONS = "questions.txt";
    private static final String ATTEMPTS = "attempts.txt";
    private static final String REPORT = "report.txt";

    private final Path dir;

    public FileManager(String folder) {
        this.dir = Paths.get(folder);
    }

    public void createFolder() throws IOException {
        Files.createDirectories(dir);
    }

    public String getFolder() {
        return dir.toString();
    }

    // ------------------------------------------------------------------ loading

    public List<Student> loadStudents() throws IOException {
        List<String> lines = readAll(STUDENTS);
        List<Student> result = new ArrayList<>();
        Set<Integer> ids = new HashSet<>();
        for (int i = 0; i < lines.size(); i++) {
            int n = i + 1;
            String line = lines.get(i);
            if (line.trim().isEmpty()) {
                continue;
            }
            String[] f = line.split("\\|", -1);
            if (f.length != 2) {
                throw bad(STUDENTS, n, "expected 2 fields but found " + f.length);
            }
            int id = parseInt(f[0], STUDENTS, n, "ID");
            if (!ids.add(id)) {
                throw bad(STUDENTS, n, "duplicate ID " + id);
            }
            try {
                result.add(new Student(id, f[1]));
            } catch (IllegalArgumentException e) {
                throw bad(STUDENTS, n, e.getMessage());
            }
        }
        return result;
    }

    public List<Question> loadQuestions() throws IOException {
        List<String> lines = readAll(QUESTIONS);
        List<Question> result = new ArrayList<>();
        Set<Integer> ids = new HashSet<>();
        Set<String> keys = new HashSet<>();
        for (int i = 0; i < lines.size(); i++) {
            int n = i + 1;
            String line = lines.get(i);
            if (line.trim().isEmpty()) {
                continue;
            }
            String[] f = line.split("\\|", -1);
            if (f.length != 7) {
                throw bad(QUESTIONS, n, "expected 7 fields but found " + f.length);
            }
            int id = parseInt(f[0], QUESTIONS, n, "ID");
            int correct = parseInt(f[6], QUESTIONS, n, "correct option");
            String[] options = {f[2], f[3], f[4], f[5]};
            Question q;
            try {
                q = new Question(id, f[1], options, correct);
            } catch (IllegalArgumentException e) {
                throw bad(QUESTIONS, n, e.getMessage());
            }
            if (!ids.add(id)) {
                throw bad(QUESTIONS, n, "duplicate ID " + id);
            }
            if (!keys.add(q.getKey())) {
                throw bad(QUESTIONS, n, "duplicate question text");
            }
            result.add(q);   // file order is preserved
        }
        return result;
    }

    public List<QuizAttempt> loadAttempts(List<Student> students, List<Question> questions)
            throws IOException {
        Set<Integer> studentIds = new HashSet<>();
        for (Student s : students) {
            studentIds.add(s.getId());
        }
        Map<Integer, Question> byId = new HashMap<>();
        for (Question q : questions) {
            byId.put(q.getId(), q);
        }

        List<String> lines = readAll(ATTEMPTS);
        List<QuizAttempt> result = new ArrayList<>();
        Set<Integer> ids = new HashSet<>();
        for (int i = 0; i < lines.size(); i++) {
            int n = i + 1;
            String line = lines.get(i);
            if (line.trim().isEmpty()) {
                continue;
            }
            String[] f = line.split("\\|", -1);
            if (f.length != 5) {
                throw bad(ATTEMPTS, n, "expected 5 fields but found " + f.length);
            }
            int id = parseInt(f[0], ATTEMPTS, n, "ID");
            int studentId = parseInt(f[1], ATTEMPTS, n, "student ID");
            int[] qids = parseIntList(f[2], ATTEMPTS, n, "question IDs");
            int[] answers = parseIntList(f[3], ATTEMPTS, n, "answers");
            int savedScore = parseInt(f[4], ATTEMPTS, n, "score");

            if (!ids.add(id)) {
                throw bad(ATTEMPTS, n, "duplicate ID " + id);
            }
            if (!studentIds.contains(studentId)) {
                throw bad(ATTEMPTS, n, "unknown student ID " + studentId);
            }
            for (int qid : qids) {
                if (!byId.containsKey(qid)) {
                    throw bad(ATTEMPTS, n, "unknown question ID " + qid);
                }
            }
            QuizAttempt attempt;
            try {
                attempt = new QuizAttempt(id, studentId, qids, answers, savedScore);
            } catch (IllegalArgumentException e) {
                throw bad(ATTEMPTS, n, e.getMessage());
            }
            // Recalculate the score and compare with the saved one.
            int calculated = 0;
            for (int k = 0; k < qids.length; k++) {
                if (answers[k] == byId.get(qids[k]).getCorrectOption()) {
                    calculated++;
                }
            }
            if (calculated != savedScore) {
                throw bad(ATTEMPTS, n, "saved score " + savedScore
                        + " does not match calculated score " + calculated);
            }
            result.add(attempt);
        }
        return result;
    }

    // ------------------------------------------------------------------ saving

    public void saveStudents(List<Student> students) throws IOException {
        List<String> lines = new ArrayList<>();
        for (Student s : students) {
            lines.add(s.getId() + "|" + s.getName());
        }
        writeAtomic(STUDENTS, lines);
    }

    public void saveQuestions(List<Question> questions) throws IOException {
        List<String> lines = new ArrayList<>();
        for (Question q : questions) {
            String[] o = q.getOptions();
            lines.add(q.getId() + "|" + q.getText() + "|" + o[0] + "|" + o[1] + "|" + o[2] + "|"
                    + o[3] + "|" + q.getCorrectOption());
        }
        writeAtomic(QUESTIONS, lines);
    }

    public void saveAttempts(List<QuizAttempt> attempts) throws IOException {
        List<String> lines = new ArrayList<>();
        for (QuizAttempt a : attempts) {
            lines.add(a.getId() + "|" + a.getStudentId() + "|" + join(a.getQuestionIds()) + "|"
                    + join(a.getAnswers()) + "|" + a.getScore());
        }
        writeAtomic(ATTEMPTS, lines);
    }

    public void saveReport(List<String> reportLines) throws IOException {
        writeAtomic(REPORT, reportLines);
    }

    // ------------------------------------------------------------------ helpers

    /** Reads every line. A missing file is an empty list (first run). */
    private List<String> readAll(String fileName) throws IOException {
        Path path = dir.resolve(fileName);
        List<String> lines = new ArrayList<>();
        if (!Files.exists(path)) {
            return lines;
        }
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        } catch (IOException e) {
            throw new IOException("Cannot read " + fileName + ": " + e.getMessage(), e);
        }
        return lines;
    }

    /** Writes to a temporary file first, then replaces the original. */
    private void writeAtomic(String fileName, List<String> lines) throws IOException {
        Path target = dir.resolve(fileName);
        Path temp = dir.resolve(fileName + ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                for (String line : lines) {
                    writer.write(line);
                    writer.newLine();
                }
            }
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(temp);
            } catch (IOException ignored) {
                // nothing more we can do
            }
            throw new IOException("Cannot save " + fileName + ": " + e.getMessage(), e);
        }
    }

    private static String join(int[] values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(values[i]);
        }
        return sb.toString();
    }

    private static int parseInt(String text, String file, int lineNo, String label)
            throws IOException {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw bad(file, lineNo, label + " is not a number: '" + text + "'");
        }
    }

    private static int[] parseIntList(String text, String file, int lineNo, String label)
            throws IOException {
        String[] parts = text.split(",", -1);
        if (parts.length != QuizAttempt.QUIZ_LENGTH) {
            throw bad(file, lineNo, label + " must have " + QuizAttempt.QUIZ_LENGTH + " values");
        }
        int[] values = new int[parts.length];
        for (int i = 0; i < parts.length; i++) {
            values[i] = parseInt(parts[i], file, lineNo, label);
        }
        return values;
    }

    private static IOException bad(String file, int lineNo, String message) {
        return new IOException(file + " line " + lineNo + ": " + message);
    }
}
