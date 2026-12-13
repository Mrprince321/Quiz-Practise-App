/** One completed quiz attempt: five question IDs, five answers and the score. */
public class QuizAttempt {
    public static final int QUIZ_LENGTH = 5;

    private final int id;
    private final int studentId;
    private final int[] questionIds;
    private final int[] answers;
    private final int score;

    public QuizAttempt(int id, int studentId, int[] questionIds, int[] answers, int score) {
        if (id < 1 || studentId < 1) {
            throw new IllegalArgumentException("Attempt ID and student ID must be 1 or more");
        }
        if (questionIds == null || questionIds.length != QUIZ_LENGTH) {
            throw new IllegalArgumentException("An attempt needs " + QUIZ_LENGTH + " question IDs");
        }
        if (answers == null || answers.length != QUIZ_LENGTH) {
            throw new IllegalArgumentException("An attempt needs " + QUIZ_LENGTH + " answers");
        }
        for (int i = 0; i < QUIZ_LENGTH; i++) {
            if (questionIds[i] < 1) {
                throw new IllegalArgumentException("Question IDs must be 1 or more");
            }
            for (int j = i + 1; j < QUIZ_LENGTH; j++) {
                if (questionIds[i] == questionIds[j]) {
                    throw new IllegalArgumentException("Question IDs must be distinct");
                }
            }
            if (answers[i] < 1 || answers[i] > 4) {
                throw new IllegalArgumentException("Answers must be from 1 to 4");
            }
        }
        if (score < 0 || score > QUIZ_LENGTH) {
            throw new IllegalArgumentException("Score must be from 0 to " + QUIZ_LENGTH);
        }
        this.id = id;
        this.studentId = studentId;
        this.questionIds = questionIds.clone();
        this.answers = answers.clone();
        this.score = score;
    }

    public int getId() {
        return id;
    }

    public int getStudentId() {
        return studentId;
    }

    public int[] getQuestionIds() {
        return questionIds.clone();
    }

    public int[] getAnswers() {
        return answers.clone();
    }

    public int getScore() {
        return score;
    }

    public void showResult() {
        System.out.println("Attempt " + id + " | Score " + score + " / " + QUIZ_LENGTH);
    }
}
