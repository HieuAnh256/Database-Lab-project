import java.io.Console;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.NoSuchElementException;

public class App {
    public static void main(String[] args) {
        Console console = System.console();
        if (console == null) {
            System.out.println("Open a terminal and run: java -cp \"bin;lib/*\" App");
            return;
        }

        System.out.println("=== UDEMY COURSE MANAGEMENT ===");
        String database = console.readLine("Database name: ");
        if (database == null || database.isBlank()) {
            System.out.println("A database name is required.");
            return;
        }

        String portInput = console.readLine("PostgreSQL port [5432]: ");
        if (portInput == null) return;

        int port;
        try {
            port = portInput.isBlank() ? 5432 : Integer.parseInt(portInput.trim());
            if (port < 1 || port > 65535) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            System.out.println("Enter a valid port number.");
            return;
        }

        String username = console.readLine("Database username: ");
        if (username == null || username.isBlank()) return;
        char[] password = console.readPassword("Database password: ");
        if (password == null) return;

        try (Connection connection = Db.connect(
                database.trim(), port, username.trim(), new String(password))) {
            Arrays.fill(password, '\0');
            System.out.println("Connected to PostgreSQL as " + username.trim() + ".");
            CourseDao dao = new CourseDao(connection);

            // Three business scenarios; role choices are a demonstration,
            // not an application login or a replacement for database permissions.
            while (true) {
                System.out.println("\n=== MAIN MENU ===");
                System.out.println("1. User - Search for a course");
                System.out.println("2. Lecturer - Add a video to a course");
                System.out.println("3. Admin - View, approve or suspend a course");
                System.out.println("0. Exit");

                String choice = console.readLine("Choose an option: ");
                if (choice == null) break;

                try {
                    switch (choice.trim()) {
                        case "1" -> {
                            String keyword = readText(console, "Enter a keyword: ");
                            dao.searchCourses(keyword);
                        }
                        case "2" -> addVideo(console, dao);
                        case "3" -> manageCourse(console, dao);
                        case "0" -> {
                            System.out.println("Goodbye.");
                            return;
                        }
                        default -> System.out.println("Choose 0, 1, 2 or 3.");
                    }
                } catch (IllegalArgumentException e) {
                    System.out.println(e.getMessage());
                } catch (SQLException e) {
                    System.out.println("Database operation failed: " + e.getMessage());
                    System.out.println("SQLState: " + e.getSQLState());
                } catch (NoSuchElementException e) {
                    return;
                }
            }
        } catch (SQLException e) {
            System.out.println("Database connection failed: " + e.getMessage());
            System.out.println("SQLState: " + e.getSQLState());
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private static void addVideo(Console console, CourseDao dao) throws SQLException {
        int lecturerId = readPositiveInt(console, "Lecturer ID: ");
        System.out.println("\nSections of your assigned courses:");
        if (!dao.listLecturerSections(lecturerId)) {
            System.out.println("No sections found for this lecturer.");
            return;
        }

        int sectionId = readPositiveInt(console, "Choose a section ID: ");
        String title = readText(console, "Video title: ");
        if (title.length() > 255) {
            throw new IllegalArgumentException("Title must be at most 255 characters.");
        }
        String url = readText(console, "Video URL: ");
        int duration = readPositiveInt(console, "Duration (seconds): ");
        int orderNumber = readPositiveInt(console, "Video order number (must be unused): ");

        String confirm = console.readLine("Save this video to the database? (y/N): ");
        if (!"y".equalsIgnoreCase(confirm == null ? "" : confirm.trim())) {
            System.out.println("Cancelled.");
            return;
        }
        dao.insertLecture(lecturerId, sectionId, title, url, duration, orderNumber);
    }

    private static void manageCourse(Console console, CourseDao dao) throws SQLException {
        int courseId = readPositiveInt(console, "Course ID: ");
        System.out.println("\nCurrent course details:");
        if (!dao.viewCourse(courseId)) {
            System.out.println("Course not found.");
            return;
        }

        System.out.println("\n1. View course (shown above)");
        System.out.println("2. Approve pending course");
        System.out.println("3. Suspend published course");
        System.out.println("0. Back");
        String choice = readText(console, "Choose an action: ");

        switch (choice) {
            case "0", "1" -> { }
            case "2", "3" -> {
                boolean approve = choice.equals("2");
                String action = approve ? "Approve" : "Suspend";
                String confirm = console.readLine(action + " course " + courseId + "? (y/N): ");
                if (!"y".equalsIgnoreCase(confirm == null ? "" : confirm.trim())) {
                    System.out.println("Cancelled.");
                    return;
                }
                dao.changeCourseStatus(courseId, approve);
            }
            default -> System.out.println("Choose 0, 1, 2 or 3.");
        }
    }

    private static String readText(Console console, String prompt) {
        String value = console.readLine(prompt);
        if (value == null) throw new NoSuchElementException();
        if (value.isBlank()) throw new IllegalArgumentException("Input cannot be empty.");
        return value.trim();
    }

    private static int readPositiveInt(Console console, String prompt) {
        String value = readText(console, prompt);
        try {
            int number = Integer.parseInt(value);
            if (number > 0) return number;
        } catch (NumberFormatException e) {
            // Report the same validation message for all invalid integers.
        }
        throw new IllegalArgumentException("Enter a positive whole number.");
    }
}
