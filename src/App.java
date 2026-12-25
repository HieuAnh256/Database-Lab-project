import java.io.Console;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Locale;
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

            if (port < 1 || port > 65535)
                throw new NumberFormatException();

        } catch (NumberFormatException e) {
            System.out.println("Enter a valid port number.");
            return;
        }

        String username = console.readLine("Database username: ");

        if (username == null || username.isBlank()) return;

        char[] password = console.readPassword("Database password: ");

        if (password == null) return;

        database = database.trim();
        username = username.trim();

        try (Connection connection = Db.connect(
                database, port, username, new String(password))) {

            Arrays.fill(password, '\0');

            System.out.println("Connected to PostgreSQL as " + username + ".");

            loginLoop(console, connection);

        } catch (SQLException e) {

            System.out.println("Database connection failed: " + e.getMessage());
            System.out.println("SQLState: " + e.getSQLState());

        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private static void loginLoop(
            Console console, Connection connection) {

        while (true) {

            System.out.println("\n=== LOGIN ===");

            String input = console.readLine("User: ");

            if (input == null || input.trim().equals("0")) {
                System.out.println("Goodbye.");
                return;
            }

            String username = input.trim().toLowerCase(Locale.ROOT);

            if (username.equals("user 1")) username = "user1";
            if (username.equals("user 2")) username = "user2";

            char[] password = console.readPassword("Password: ");

            if (password == null) return;

            boolean passwordCorrect =
                    Arrays.equals(password, new char[]{'1', '2', '3'});

            Arrays.fill(password, '\0');

            if (!passwordCorrect ||
                    (!username.equals("user1") &&
                     !username.equals("user2") &&
                     !username.equals("postgres"))) {

                System.out.println("Invalid username or password. Try again.");
                continue;
            }

            System.out.println("Logged in as " + username + ".");

            if (!roleMenu(console, new CourseDao(connection, username), username))
                return;

            System.out.println("Logged out.");
        }
    }

    private static boolean roleMenu(
            Console console, CourseDao dao, String username) {

        while (true) {

            switch (username) {

                case "user1" -> {
                    System.out.println("\n=== USER MENU ===");
                    System.out.println("1. Search for a course");
                }

                case "user2" -> {
                    System.out.println("\n=== LECTURER MENU ===");
                    System.out.println("1. Search for a course");
                    System.out.println("2. Add a video to my course");
                }

                case "postgres" -> {
                    System.out.println("\n=== ADMIN MENU ===");
                    System.out.println("1. View, approve or suspend a course");
                }

                default ->
                    throw new IllegalArgumentException("Unknown account.");
            }

            System.out.println("0. Log out");

            String choice = console.readLine("Choose an option: ");

            if (choice == null) return false;

            choice = choice.trim();

            if (choice.equals("0")) return true;

            try {

                if (choice.equals("1")) {

                    if (username.equals("postgres")) {
                        manageCourse(console, dao);
                    } else {
                        String keyword = readText(console, "Enter a keyword: ");
                        dao.searchCourses(keyword);
                    }

                } else if (choice.equals("2") && username.equals("user2")) {

                    addVideo(console, dao);

                } else {
                    System.out.println("That option is not available for your account.");
                }

            } catch (IllegalArgumentException e) {
                System.out.println(e.getMessage());

            } catch (SQLException e) {
                System.out.println("Database operation failed: " + e.getMessage());
                System.out.println("SQLState: " + e.getSQLState());

            } catch (NoSuchElementException e) {
                return false;
            }
        }
    }

    private static void addVideo(
            Console console, CourseDao dao) throws SQLException {

        System.out.println("Lecturer ID: " + CourseDao.DEMO_LECTURER_ID);

        System.out.println("\nSections of your assigned courses:");

        if (!dao.listLecturerSections()) {
            System.out.println("No sections found for this lecturer.");
            return;
        }

        int sectionId = readPositiveInt(console, "Choose a section ID: ");

        String title = readText(console, "Video title: ");

        if (title.length() > 255) {
            throw new IllegalArgumentException(
                    "Title must be at most 255 characters.");
        }

        String url = readText(console, "Video URL: ");

        int duration = readPositiveInt(console, "Duration (seconds): ");

        String confirm = console.readLine(
                "Save this video to the database? (y/N): ");

        if (!"y".equalsIgnoreCase(confirm == null ? "" : confirm.trim())) {
            System.out.println("Cancelled.");
            return;
        }

        dao.insertLecture(sectionId, title, url, duration);
    }

    private static void manageCourse(
            Console console, CourseDao dao) throws SQLException {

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

                String confirm = console.readLine(
                        action + " course " + courseId + "? (y/N): ");

                if (!"y".equalsIgnoreCase(
                        confirm == null ? "" : confirm.trim())) {

                    System.out.println("Cancelled.");
                    return;
                }

                if (approve)
                    dao.approveCourse(courseId);
                else
                    dao.suspendCourse(courseId);
            }

            default -> System.out.println("Choose 0, 1, 2 or 3.");
        }
    }

    private static String readText(Console console, String prompt) {

        String value = console.readLine(prompt);

        if (value == null)
            throw new NoSuchElementException();

        if (value.isBlank())
            throw new IllegalArgumentException("Input cannot be empty.");

        return value.trim();
    }

    private static int readPositiveInt(Console console, String prompt) {

        String value = readText(console, prompt);

        try {

            int number = Integer.parseInt(value);

            if (number > 0) return number;

        } catch (NumberFormatException e) {
            // Invalid integer.
        }

        throw new IllegalArgumentException("Enter a positive whole number.");
    }
}