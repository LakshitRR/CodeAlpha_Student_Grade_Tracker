import java.util.*;

/**
 * GradeBookApp - Console-based student grade manager.
 * Features:
 *  - Add/remove students
 *  - Add/edit/remove scores per student
 *  - Summary report with per-student avg and class-level stats
 *  - Uses ArrayList for dynamic storage
 */
public class GradeBookApp {

    // ---- Domain Model ----
    static class Student {
        private final String id;      // unique id
        private String name;
        private final List<Double> scores = new ArrayList<>();

        Student(String id, String name) {
            this.id = id;
            this.name = name;
        }
        public String getId() { return id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public List<Double> getScores() { return scores; }

        public OptionalDouble average() {
            return scores.stream().mapToDouble(Double::doubleValue).average();
        }
        public OptionalDouble highest() {
            return scores.stream().mapToDouble(Double::doubleValue).max();
        }
        public OptionalDouble lowest() {
            return scores.stream().mapToDouble(Double::doubleValue).min();
        }
    }

    // ---- Storage / Service ----
    static class Gradebook {
        private final Map<String, Student> byId = new LinkedHashMap<>();

        public Student addStudent(String name) {
            String id = UUID.randomUUID().toString().substring(0, 8);
            Student s = new Student(id, name.trim());
            byId.put(id, s);
            return s;
        }
        public boolean removeStudent(String id) { return byId.remove(id) != null; }
        public Collection<Student> allStudents() { return byId.values(); }
        public Student findById(String id) { return byId.get(id); }
        public List<Student> sortedByName() {
            List<Student> list = new ArrayList<>(byId.values());
            list.sort(Comparator.comparing(Student::getName, String.CASE_INSENSITIVE_ORDER));
            return list;
        }

        public OptionalDouble classAverage() {
            return byId.values().stream()
                    .flatMap(s -> s.getScores().stream())
                    .mapToDouble(Double::doubleValue)
                    .average();
        }
        public OptionalDouble classHighest() {
            return byId.values().stream()
                    .flatMap(s -> s.getScores().stream())
                    .mapToDouble(Double::doubleValue)
                    .max();
        }
        public OptionalDouble classLowest() {
            return byId.values().stream()
                    .flatMap(s -> s.getScores().stream())
                    .mapToDouble(Double::doubleValue)
                    .min();
        }
        public Optional<Student> classTopperByAverage() {
            return byId.values().stream()
                    .filter(s -> !s.getScores().isEmpty())
                    .max(Comparator.comparingDouble(s -> s.average().orElse(Double.NaN)));
        }
    }

    // ---- UI / Controller ----
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Gradebook gb = new Gradebook();

        while (true) {
            printMenu();
            int choice = readInt(sc, "Choose an option: ", 0, 9);
            switch (choice) {
                case 1 -> addStudent(sc, gb);
                case 2 -> listStudents(gb);
                case 3 -> addScore(sc, gb);
                case 4 -> editScore(sc, gb);
                case 5 -> removeScore(sc, gb);
                case 6 -> renameOrDeleteStudent(sc, gb);
                case 7 -> printStudentSummary(sc, gb);
                case 8 -> printClassSummary(gb);
                case 9 -> printFullReport(gb);
                case 0 -> { System.out.println("Bye!"); return; }
            }
            System.out.println();
        }
    }

    // ---- Menu Handlers ----
    private static void addStudent(Scanner sc, Gradebook gb) {
        String name = readNonEmpty(sc, "Enter student name: ");
        Student s = gb.addStudent(name);
        System.out.println("Added: " + s.getName() + " (ID: " + s.getId() + ")");
    }

    private static void listStudents(Gradebook gb) {
        List<Student> list = gb.sortedByName();
        if (list.isEmpty()) {
            System.out.println("No students yet.");
            return;
        }
        System.out.println("Students:");
        for (Student s : list) {
            System.out.printf("  %s  |  %s  | scores: %d%n", s.getId(), s.getName(), s.getScores().size());
        }
    }

    private static void addScore(Scanner sc, Gradebook gb) {
        Student s = requireStudent(sc, gb);
        if (s == null) return;
        double score = readDouble(sc, "Enter score (0–100): ", 0, 100);
        s.getScores().add(score);
        System.out.println("Score added.");
    }

    private static void editScore(Scanner sc, Gradebook gb) {
        Student s = requireStudent(sc, gb);
        if (s == null) return;
        if (s.getScores().isEmpty()) { System.out.println("No scores to edit."); return; }
        printScores(s);
        int idx = readInt(sc, "Pick score index to edit (1-" + s.getScores().size() + "): ", 1, s.getScores().size()) - 1;
        double newScore = readDouble(sc, "Enter new score (0–100): ", 0, 100);
        s.getScores().set(idx, newScore);
        System.out.println("Score updated.");
    }

    private static void removeScore(Scanner sc, Gradebook gb) {
        Student s = requireStudent(sc, gb);
        if (s == null) return;
        if (s.getScores().isEmpty()) { System.out.println("No scores to remove."); return; }
        printScores(s);
        int idx = readInt(sc, "Pick score index to remove (1-" + s.getScores().size() + "): ", 1, s.getScores().size()) - 1;
        s.getScores().remove(idx);
        System.out.println("Score removed.");
    }

    private static void renameOrDeleteStudent(Scanner sc, Gradebook gb) {
        Student s = requireStudent(sc, gb);
        if (s == null) return;
        System.out.println("1) Rename  2) Delete");
        int c = readInt(sc, "Choose: ", 1, 2);
        if (c == 1) {
            String name = readNonEmpty(sc, "New name: ");
            s.setName(name);
            System.out.println("Renamed.");
        } else {
            gb.removeStudent(s.getId());
            System.out.println("Deleted.");
        }
    }

    private static void printStudentSummary(Scanner sc, Gradebook gb) {
        Student s = requireStudent(sc, gb);
        if (s == null) return;
        System.out.println("\n--- Student Summary ---");
        System.out.println("ID: " + s.getId());
        System.out.println("Name: " + s.getName());
        if (s.getScores().isEmpty()) {
            System.out.println("No scores yet.");
            return;
        }
        printScores(s);
        System.out.printf("Average: %.2f%n", s.average().orElse(Double.NaN));
        System.out.printf("Highest: %.2f%n", s.highest().orElse(Double.NaN));
        System.out.printf("Lowest : %.2f%n", s.lowest().orElse(Double.NaN));
    }

    private static void printClassSummary(Gradebook gb) {
        System.out.println("\n=== Class Summary ===");
        int studentCount = gb.allStudents().size();
        long scoreCount = gb.allStudents().stream().mapToLong(s -> s.getScores().size()).sum();
        System.out.println("Students: " + studentCount);
        System.out.println("Total scores recorded: " + scoreCount);

        if (scoreCount == 0) {
            System.out.println("No scores in class yet.");
            return;
        }
        System.out.printf("Class Average: %.2f%n", gb.classAverage().orElse(Double.NaN));
        System.out.printf("Class Highest: %.2f%n", gb.classHighest().orElse(Double.NaN));
        System.out.printf("Class Lowest : %.2f%n", gb.classLowest().orElse(Double.NaN));

        gb.classTopperByAverage().ifPresent(top -> {
            System.out.printf("Topper (by avg): %s (avg: %.2f)%n", top.getName(), top.average().orElse(0));
        });
    }

    private static void printFullReport(Gradebook gb) {
        System.out.println("\n===== FULL REPORT =====");
        List<Student> list = gb.sortedByName();
        if (list.isEmpty()) { System.out.println("No students yet."); return; }

        for (Student s : list) {
            System.out.println("----------------------------------------");
            System.out.println("ID:   " + s.getId());
            System.out.println("Name: " + s.getName());
            if (s.getScores().isEmpty()) {
                System.out.println("Scores: (none)");
                continue;
            }
            printScores(s);
            System.out.printf("Avg: %.2f | High: %.2f | Low: %.2f%n",
                    s.average().orElse(0), s.highest().orElse(0), s.lowest().orElse(0));
        }
        printClassSummary(gb);
        System.out.println("----------------------------------------");
    }

    // ---- Helpers ----
    private static void printMenu() {
        System.out.println("""
                ================== GradeBook ==================
                1) Add student
                2) List students
                3) Add score to student
                4) Edit a student's score
                5) Remove a student's score
                6) Rename/Delete student
                7) Student summary
                8) Class summary
                9) Full report
                0) Exit
                """);
    }

    private static Student requireStudent(Scanner sc, Gradebook gb) {
        if (gb.allStudents().isEmpty()) {
            System.out.println("No students yet. Add a student first.");
            return null;
        }
        listStudents(gb);
        String id = readNonEmpty(sc, "Enter student ID: ");
        Student s = gb.findById(id);
        if (s == null) System.out.println("Student not found.");
        return s;
    }

    private static void printScores(Student s) {
        System.out.print("Scores: ");
        List<Double> scores = s.getScores();
        for (int i = 0; i < scores.size(); i++) {
            System.out.printf("[%d]=%.2f ", i + 1, scores.get(i));
        }
        System.out.println();
    }

    private static String readNonEmpty(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = sc.nextLine().trim();
            if (!line.isEmpty()) return line;
            System.out.println("Input cannot be empty.");
        }
    }

    private static int readInt(Scanner sc, String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            String s = sc.nextLine().trim();
            try {
                int v = Integer.parseInt(s);
                if (v < min || v > max) throw new NumberFormatException();
                return v;
            } catch (NumberFormatException e) {
                System.out.printf("Enter an integer between %d and %d.%n", min, max);
            }
        }
    }

    private static double readDouble(Scanner sc, String prompt, double min, double max) {
        while (true) {
            System.out.print(prompt);
            String s = sc.nextLine().trim();
            try {
                double v = Double.parseDouble(s);
                if (v < min || v > max) throw new NumberFormatException();
                return v;
            } catch (NumberFormatException e) {
                System.out.printf("Enter a number between %.2f and %.2f.%n", min, max);
            }
        }
    }
}
