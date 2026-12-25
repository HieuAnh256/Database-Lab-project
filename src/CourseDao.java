import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CourseDao {

    public static final int DEMO_LECTURER_ID = 2;

    private final Connection connection;
    private final String username;

    public CourseDao(Connection connection, String username) {
        this.connection = connection;
        this.username = username;
    }

    // Check account permissions.
    private void requireRole(String... allowed) {

        for (String role : allowed) {
            if (role.equals(username)) return;
        }

        throw new IllegalArgumentException(
                "That operation is not allowed for your account.");
    }

    // User and lecturer search for published courses.
    public void searchCourses(String keyword) throws SQLException {

        requireRole("user1", "user2");

        String sql = """
                SELECT course_id, title, price
                FROM course
                WHERE title ILIKE ? AND status = 'Published'
                ORDER BY course_id
                LIMIT 10
                """;

        System.out.println("\nSearch results (up to 10):");

        if (!printResults(sql, "%" + keyword + "%")) {
            System.out.println("No matching published courses.");
        }
    }

    // Display sections assigned to lecturer ID 2.
    public boolean listLecturerSections() throws SQLException {

        requireRole("user2");

        String sql = """
                SELECT c.course_id, c.title AS course,
                       s.section_id, s.title AS section
                FROM course_lecturer cl
                JOIN course c ON c.course_id = cl.course_id
                JOIN section s ON s.course_id = c.course_id
                WHERE cl.lecturer_id = ?
                ORDER BY c.course_id, s.order_number
                """;

        return printResults(sql, DEMO_LECTURER_ID);
    }

    // Lecturer adds a video to an assigned course.
    public void insertLecture(int sectionId, String title,
                              String url, int duration) throws SQLException {

        requireRole("user2");

        String sql = """
                INSERT INTO lecture
                    (section_id, title, video_url, duration, order_number)
                SELECT s.section_id, ?, ?, ?,
                       COALESCE(
                           (SELECT MAX(l.order_number)
                            FROM lecture l
                            WHERE l.section_id = s.section_id), 0
                       ) + 1
                FROM section s
                JOIN course_lecturer cl ON cl.course_id = s.course_id
                WHERE s.section_id = ? AND cl.lecturer_id = ?
                RETURNING lecture_id, section_id, title,
                          duration, order_number
                """;

        if (printResults(sql, title, url, duration,
                         sectionId, DEMO_LECTURER_ID)) {

            System.out.println("Video added successfully.");

        } else {
            System.out.println(
                    "Video not added: section is not assigned to this lecturer or does not exist.");
        }
    }

    // Admin views course details.
    public boolean viewCourse(int courseId) throws SQLException {

        requireRole("postgres");

        String sql = """
                SELECT course_id, title, price, status
                FROM course
                WHERE course_id = ?
                """;

        return printResults(sql, courseId);
    }

    // Admin approves a pending course.
    public void approveCourse(int courseId) throws SQLException {

        requireRole("postgres");

        String sql = """
                UPDATE course
                SET status = 'Published',
                    last_modified = CURRENT_TIMESTAMP
                WHERE course_id = ? AND status = 'Pending'
                RETURNING course_id, title, status
                """;

        if (printResults(sql, courseId)) {
            System.out.println("Course approved and published successfully.");
        } else {
            System.out.println(
                    "No change: only pending courses can be approved.");
        }
    }

    // Admin suspends a published course.
    public void suspendCourse(int courseId) throws SQLException {

        requireRole("postgres");

        String sql = """
                UPDATE course
                SET status = 'Suspended',
                    last_modified = CURRENT_TIMESTAMP
                WHERE course_id = ? AND status = 'Published'
                RETURNING course_id, title, status
                """;

        if (printResults(sql, courseId)) {
            System.out.println("Course suspended successfully.");
        } else {
            System.out.println(
                    "No change: only published courses can be suspended.");
        }
    }

    // Execute SQL and display the results.
    private boolean printResults(
            String sql, Object... parameters) throws SQLException {

        try (PreparedStatement ps = connection.prepareStatement(sql)) {

            for (int i = 0; i < parameters.length; i++) {
                ps.setObject(i + 1, parameters[i]);
            }

            try (ResultSet rs = ps.executeQuery()) {

                ResultSetMetaData meta = rs.getMetaData();

                int columns = meta.getColumnCount();

                String[] headers = new String[columns];
                int[] widths = new int[columns];

                for (int i = 0; i < columns; i++) {

                    headers[i] = meta.getColumnLabel(i + 1);
                    widths[i] = headers[i].length();
                }

                List<String[]> rows = new ArrayList<>();

                while (rs.next()) {

                    String[] row = new String[columns];

                    for (int i = 0; i < columns; i++) {

                        String value = rs.getString(i + 1);

                        row[i] = value == null
                                ? "NULL"
                                : value.replaceAll("[\\p{Cntrl}]", " ");

                        widths[i] = Math.max(widths[i], row[i].length());
                    }

                    rows.add(row);
                }

                if (rows.isEmpty()) return false;

                printRow(headers, widths);

                int lineLength = 3 * (columns - 1);

                for (int width : widths)
                    lineLength += width;

                System.out.println("-".repeat(lineLength));

                for (String[] row : rows)
                    printRow(row, widths);

                System.out.println("Rows returned: " + rows.size());

                return true;
            }
        }
    }

    // Format the output table.
    private void printRow(String[] row, int[] widths) {

        for (int i = 0; i < row.length; i++) {

            if (i > 0) System.out.print(" | ");

            System.out.printf("%-" + widths[i] + "s", row[i]);
        }

        System.out.println();
    }
}