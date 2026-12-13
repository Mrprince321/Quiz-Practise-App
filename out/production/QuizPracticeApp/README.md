# Quiz Practice Application (Java console project)

Admins add multiple-choice questions; students take a five-question practice quiz, see the score and
correct answers, and keep an attempt history in text files.

## Run it (JDK 21)

```
javac -d out *.java
java -cp out Main
```

The `data/` folder is created automatically on first run. The zip includes `data/questions.txt` with 20 ready-made questions. The quiz uses the first five in file
order; delete the file to demo adding questions through the Admin menu.

## Files

| File | Role |
|---|---|
| `Main.java` | Scanner, menus, input validation (the only class that reads the keyboard) |
| `QuizService.java` | Student/question/attempt `ArrayList`s, `HashSet` of question keys, scoring, reports |
| `FileManager.java` | Load/save `students.txt`, `questions.txt`, `attempts.txt`; write `report.txt` |
| `User.java` | Abstract base class: private `id`, `name`, abstract `showProfile()` |
| `Admin.java`, `Student.java` | Extend `User`, override `showProfile()` |
| `Question.java` | Text, `String[4]` options, correct option; arrays copied with `clone()` |
| `QuizAttempt.java` | `int[5]` question IDs, `int[5]` answers, score; arrays copied with `clone()` |

## Where each required skill appears

- **OOP**: `Admin`/`Student` extend abstract `User` (inheritance, abstraction); private fields with validation
  (encapsulation); `User user = student; user.showProfile();` in `Main` (polymorphism); `Question` contains its
  option array and `QuizService` contains the lists (composition).
- **Arrays**: `String[4]` options, `int[5]` question IDs and `int[5]` answers; scoring loop in
  `QuizService.calculateScore()`.
- **Collections**: `ArrayList` for students, questions, attempts; `HashSet<String>` of
  `text.trim().toLowerCase(Locale.ROOT)` to refuse duplicate questions (rebuilt at startup, never saved).
- **File handling**: `Files.newBufferedReader`/`newBufferedWriter` with try-with-resources, UTF-8, `|`-separated
  lines, `split("\\|", -1)`. Saves go to a `.tmp` file first, then `Files.move(..., REPLACE_EXISTING)`.
  If a save fails the change is rolled back in memory.

## Rules implemented

- Admin ID is 0; student IDs start at 1; next ID = largest saved ID + 1.
- Quiz needs at least five questions and uses the first five in saved order.
- Answers must be 1 to 4; an unfinished attempt is never saved; repeat attempts get new IDs.
- Loading validates field counts, IDs, duplicates, references, answer ranges and recalculates each saved score.
  On any problem the program shows the file name and line number and stops without changing the file.
- `|` and line breaks are rejected in all text fields.

## Test checklist (all verified)

Wrong/non-numeric menu input; fewer than five questions; answer 0 or 5; all correct (5/5); all wrong (0/5);
duplicate question (case/space-insensitive); two attempts; restart keeps records and continues IDs;
empty report shows zero counts; corrupt file shows a clear error.

## 5-minute demo outline

1. Register a student, add or load five questions.
2. Try a duplicate question and an invalid answer (0 or 5).
3. Take the quiz; explain the `int[5]` question-ID and answer arrays.
4. Take it again, view the report and save it, then restart to show history.
5. Explain inheritance, `clone()` copying, `ArrayList` and the question-text `HashSet`.
