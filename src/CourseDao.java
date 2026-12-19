import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CourseDao {
    private final Connection connection;

    public CourseDao(Connection connection) {
        this.connection = connection;
    }

    // Scenario 1: User searches for published courses by keyboard keyword.
    public void searchCourses(String keyword) throws SQLException {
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

    // Show only sections in courses assigned to the selected lecturer.
    public boolean listLecturerSections(int lecturerId) throws SQLException {
        String sql = """
                SELECT c.course_id, c.title AS course, s.section_id, s.title AS section
                FROM course_lecturer cl
                JOIN course c ON c.course_id = cl.course_id
                JOIN section s ON s.course_id = c.course_id
                WHERE cl.lecturer_id = ?
                ORDER BY c.course_id, s.order_number
                """;
        return printResults(sql, lecturerId);
    }

    // Scenario 2: Add a video only to a course assigned to this lecturer.
    public void insertLecture(int lecturerId, int sectionId, String title,
                              String url, int duration, int orderNumber)
            throws SQLException {
        String sql = """
                INSERT INTO lecture
                (section_id, title, video_url, duration, order_number)
                SELECT s.section_id, ?, ?, ?, ?
                FROM section s
                JOIN course_lecturer cl ON s.course_id = cl.course_id
                WHERE s.section_id = ? AND cl.lecturer_id = ?
                RETURNING lecture_id, section_id, title, duration, order_number
                """;

        if (printResults(sql, title, url, duration, orderNumber,
                         sectionId, lecturerId)) {
            System.out.println("Video added successfully.");
        } else {
            System.out.println("Video not added: section is not assigned to this lecturer or does not exist.");
        }
    }

    // Scenario 3a: View one course, including its current status.
    public boolean viewCourse(int courseId) throws SQLException {
        String sql = """
                SELECT course_id, title, price, status
                FROM course
                WHERE course_id = ?
                """;
        return printResults(sql, courseId);
    }

    // Scenario 3b: Approve or suspend a course with one UPDATE.
    public void changeCourseStatus(int courseId, boolean approve)
            throws SQLException {
        String newStatus = approve ? "Published" : "Suspended";
        String oldStatus = approve ? "Pending" : "Published";

        String sql = """
                UPDATE course
                SET status = ?, last_modified = CURRENT_TIMESTAMP
                WHERE course_id = ? AND status = ?
                RETURNING course_id, title, status
                """;

        if (printResults(sql, newStatus, courseId, oldStatus)) {
            System.out.println("Status updated successfully.");
        } else {
            System.out.println("No change: the course does not have the required status.");
        }
    }

    // Shared helper: bind keyboard inputs, execute SQL, and print an aligned table.
    // SELECT and PostgreSQL's INSERT/UPDATE ... RETURNING all return a ResultSet.
    private boolean printResults(String sql, Object... parameters) throws SQLException {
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
                        row[i] = value == null ? "NULL" : value.replaceAll("[\\p{Cntrl}]", " ");
                        widths[i] = Math.max(widths[i], row[i].length());
                    }
                    rows.add(row);
                }

                if (rows.isEmpty()) return false;

                printRow(headers, widths);
                int lineLength = 3 * (columns - 1);
                for (int width : widths) lineLength += width;
                System.out.println("-".repeat(lineLength));

                for (String[] row : rows) printRow(row, widths);
                System.out.println("Rows returned: " + rows.size());
                return true;
            }
        }
    }

    private void printRow(String[] row, int[] widths) {
        for (int i = 0; i < row.length; i++) {
            if (i > 0) System.out.print(" | ");
            System.out.printf("%-" + widths[i] + "s", row[i]);
        }
        System.out.println();
    }
}
