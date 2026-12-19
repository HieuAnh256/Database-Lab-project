# Udemy Course Management – Database Lab Project

A Java console application that connects to PostgreSQL using JDBC and demonstrates three database operations for users, lecturers and administrators.

## 1. Requirements

- Java Development Kit (JDK) 17 or newer.
- PostgreSQL installed and running locally.
- The project's database initialized using `table_and_data.sql` (obtain this script from the project group if it is not included in the repository).
- The PostgreSQL JDBC driver in the `lib` folder (already included).

## 2. How to Run

Open PowerShell or the VS Code terminal in the project folder. Make sure the `src` and `lib` folders are present.

Compile the Java files:

```powershell
javac -cp "lib/*" -d bin src/*.java
```

Run the application:

```powershell
java -cp "bin;lib/*" App
```

Enter your PostgreSQL connection information when prompted:

```text
Database name: <your database name>
PostgreSQL port [5432]: 5432
Database username: postgres
Database password: <your PostgreSQL password>
```

Press Enter to use the default port, 5432. Your password will not appear while typing. For the demonstration, use your local database account with the necessary permissions.

## 3. How to Use the Queries

After connecting successfully, the following menu appears:

```text
=== MAIN MENU ===
1. User - Search for a course
2. Lecturer - Add a video to a course
3. Admin - View, approve or suspend a course
0. Exit
```

### Query 1 – User: Search for a Course

1. Enter `1` in the main menu.
2. Enter a keyword, such as `MySQL`.
3. The application displays up to 10 published courses whose titles contain the keyword, including their IDs, titles and prices.

The search is case-insensitive.

### Query 2 – Lecturer: Add a Video to a Course

1. Enter `2` in the main menu.
2. Enter a lecturer ID, such as `1`.
3. The application displays the sections of courses assigned to that lecturer.
4. Enter a section ID from the displayed list.
5. Enter the video title, URL, duration in seconds and an unused video order number within that section.
6. Enter `y` to confirm the insertion.

Example inputs (adjust the section ID and order number to match your database):

```text
Lecturer ID: 1
Choose a section ID: 616
Video title: Introduction to MySQL
Video URL: https://example.com/mysql-intro.mp4
Duration (seconds): 300
Video order number (must be unused): 99
Save this video to the database? (y/N): y
```

The application inserts the video record into the `lecture` table and displays the result. It does not upload an actual video file. The selected section must belong to a course assigned to the entered lecturer.

### Query 3 – Admin: View, Approve or Suspend a Course

1. Enter `3` in the main menu.
2. Enter a course ID, such as `67`.
3. The application displays the course's current details and status.
4. Select one of the following actions:

| Option | Action |
| --- | --- |
| `1` | View the course details already displayed |
| `2` | Approve a `Pending` course, changing its status to `Published` |
| `3` | Suspend a `Published` course, changing its status to `Suspended` |
| `0` | Return to the main menu |

Enter `y` to confirm an approval or suspension. The application updates the course status and its last-modified timestamp. If the course does not have the required starting status, no update is made.

### Exit

Enter `0` in the main menu to close the application.

## 4. Notes

- Example IDs depend on the data in your database. Use the actual IDs shown in your results.
- Adding a video, approving a course and suspending a course modify the database. Use a test database for demonstrations.
- The three menu options demonstrate business operations; they do not provide separate application logins or enforce role-based access control. Actual database permissions depend on the PostgreSQL account used to connect.
- Run the program from a terminal rather than an IDE Run button if the Java console is unavailable.
