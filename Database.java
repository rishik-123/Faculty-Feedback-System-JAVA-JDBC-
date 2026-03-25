/*compile command javac -cp ".;mysql-connector-java-5.1.48.jar;jfreechart-1.0.19.jar;jcommon-1.0.23.jar" FacultyFeedbackSystemManager.java
Run command java -cp ".;mysql-connector-java-5.1.48.jar;jfreechart-1.0.19.jar;jcommon-1.0.23.jar" FacultyFeedbackSystemManager */
import java.sql.*;
import java.util.Scanner;
import javax.swing.*;
import org.jfree.chart.*;
import org.jfree.chart.plot.*;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.chart.renderer.category.BarRenderer;
import java.awt.Color;

// Custom exception for invalid username
class InvalidUsernameException extends Exception {
    public String toString() {
        return "Invalid Username! Must include at least one special symbol ($, _, @).";
    }
}

// Abstract base class
abstract class User {
    String username;
    String password;

    public User(String username, String password) {
        this.username = username;
        this.password = password;
    }

    abstract void login();
}

// Student Module
class Student extends User {
    Scanner sc = new Scanner(System.in);
    Connection con;
    static String teacherId;
    static double avg = 0.0;
    int rollNo;
    String name, department;

    Student(String username, String password) {
        super(username, password);
        try {
            con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/feedback_system?useSSL=false&allowPublicKeyRetrieval=true",
                    "root", "rishik@12345"
            );
        } catch (Exception e) {
            System.out.println("Database connection failed: " + e);
        }
    }

    public void signUp() {
        try {
            System.out.print("Enter name: ");
            name = sc.nextLine();
            System.out.print("Enter department: ");
            department = sc.nextLine();
            System.out.print("Enter roll number: ");
            rollNo = sc.nextInt();
            sc.nextLine();

            System.out.print("Enter username: ");
            username = sc.nextLine();

            if (!username.contains("$") && !username.contains("_") && !username.contains("@")) {
                throw new InvalidUsernameException();
            }

            System.out.print("Enter password: ");
            password = sc.nextLine();

            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO students_data(name, department, roll_no, username, password) VALUES (?,?,?,?,?)"
            );
            ps.setString(1, name);
            ps.setString(2, department);
            ps.setInt(3, rollNo);
            ps.setString(4, username);
            ps.setString(5, password);
            ps.executeUpdate();
            System.out.println("Sign-up successful! You can now login.");
            login();
        } catch (InvalidUsernameException e) {
            System.out.println("Exception: " + e);
        } catch (SQLIntegrityConstraintViolationException e) {
            System.out.println("Roll number or username already exists!");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void login() {
        try {
            System.out.print("Enter username: ");
            username = sc.nextLine();
            System.out.print("Enter password: ");
            password = sc.nextLine();

            PreparedStatement ps = con.prepareStatement(
                    "SELECT * FROM students_data WHERE username=? AND password=?"
            );
            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                rollNo = rs.getInt("roll_no");
                name = rs.getString("name");
                department = rs.getString("department");
                System.out.println("Login successful! Welcome " + name);
                studentPortal();
            } else {
                System.out.println("Invalid username or password.");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    void studentPortal() {
        int choice;
        do {
            System.out.println("1. Rate a Teacher");
            System.out.println("2. Logout");
            System.out.print("Enter choice: ");
            choice = sc.nextInt();
            sc.nextLine();

            switch (choice) {
                case 1:
                    rateTeacher();
                    break;
                case 2:
                    System.out.println("Logging out...");
                    break;
                default:
                    System.out.println("Invalid choice!");
            }
        } while (choice != 2);
    }

    void rateTeacher() {
        try {
            PreparedStatement match_check = con.prepareStatement(
                    "SELECT teacher_id, name FROM teachers_data WHERE department=?"
            );
            match_check.setString(1, department);
            ResultSet match = match_check.executeQuery();

            System.out.println("Teachers available in your department:");
            boolean hasTeachers = false;
            while (match.next()) {
                hasTeachers = true;
                String tId = match.getString("teacher_id");
                String tName = match.getString("name");
                System.out.println("Teacher Name: " + tName + ", ID: " + tId);
            }

            if (!hasTeachers) {
                System.out.println("No teachers found in your department!");
                return;
            }

            System.out.print("Enter Teacher ID to rate: ");
            teacherId = sc.nextLine();

            System.out.print("Enter rating (1-5): ");
            int rating = sc.nextInt();
            sc.nextLine();
            if (rating < 1 || rating > 5) {
                System.out.println("Rating must be between 1 and 5.");
                return;
            }

            PreparedStatement psCheck = con.prepareStatement(
                    "SELECT * FROM ratings WHERE student_roll_no=? AND teacher_id=?"
            );
            psCheck.setInt(1, rollNo);
            psCheck.setString(2, teacherId);
            ResultSet rsCheck = psCheck.executeQuery();

            if (rsCheck.next()) {
                PreparedStatement psUpdate = con.prepareStatement(
                        "UPDATE ratings SET rating=? WHERE student_roll_no=? AND teacher_id=?"
                );
                psUpdate.setInt(1, rating);
                psUpdate.setInt(2, rollNo);
                psUpdate.setString(3, teacherId);
                psUpdate.executeUpdate();
                System.out.println("Rating updated successfully!");
            } else {
                PreparedStatement psInsert = con.prepareStatement(
                        "INSERT INTO ratings(student_roll_no, teacher_id, rating) VALUES (?,?,?)");
                psInsert.setInt(1, rollNo);
                psInsert.setString(2, teacherId);
                psInsert.setInt(3, rating);
                psInsert.executeUpdate();
                System.out.println("Rating submitted successfully!");
            }

            PreparedStatement psAvg = con.prepareStatement(
                    "SELECT AVG(rating) AS avg_rating FROM ratings WHERE teacher_id=?");
            psAvg.setString(1, teacherId);
            ResultSet rsAvg = psAvg.executeQuery();
            if (rsAvg.next()) {
                avg = rsAvg.getDouble("avg_rating");
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

// HOD module
class HOD extends User {
    Scanner sc = new Scanner(System.in);
    Connection con;
    String dept;

    HOD(String username, String password) {
        super(username, password);
        try {
            con = DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/feedback_system?useSSL=false&allowPublicKeyRetrieval=true",
                    "root", "rishik@12345"
            );
        } catch (Exception e) {
            System.out.println("Database connection failed: " + e);
        }
    }

    public void login() {
        System.out.print("Enter username: ");
        username = sc.nextLine();
        System.out.print("Enter password: ");
        password = sc.nextLine();

        if (username.equals("HOD@SBMPIT") && password.equals("HOD$8794")) {
            dept = "Information Technology";
        } else if (username.equals("HOD@SBMPME") && password.equals("HOD$8795")) {
            dept = "Mechanical";
        } else if (username.equals("HOD@SBMPCSE") && password.equals("HOD$8796")) {
            dept = "Computer Engineering";
        } else if (username.equals("HOD@SBMPEC") && password.equals("HOD$8797")) {
            dept = "Electronics";
        } else {
            System.out.println("Invalid credentials!");
            return;
        }

        System.out.println("HOD Login Successful for " + dept + " department!");
        showRatingsChart();
    }

    void showRatingsChart() {
        try {
            String query =
                    "SELECT t.name, COALESCE(AVG(r.rating),0) AS avg_rating " +
                            "FROM teachers_data t LEFT JOIN ratings r ON t.teacher_id = r.teacher_id " +
                            "WHERE t.department=? " +
                            "GROUP BY t.name ORDER BY avg_rating DESC";

            PreparedStatement ps = con.prepareStatement(query);
            ps.setString(1, dept);
            ResultSet rs = ps.executeQuery();

            DefaultCategoryDataset dataset = new DefaultCategoryDataset();
            while (rs.next()) {
                dataset.addValue(rs.getDouble("avg_rating"), "Rating", rs.getString("name"));
            }

            JFreeChart chart = ChartFactory.createBarChart(
                    "Faculty Feedback Ratings - " + dept,
                    "Teacher Name",
                    "Average Rating (out of 5)",
                    dataset,
                    PlotOrientation.VERTICAL,
                    false, true, false
            );

            // Make bars blue
            CategoryPlot plot = chart.getCategoryPlot();
            BarRenderer renderer = (BarRenderer) plot.getRenderer();
            renderer.setSeriesPaint(0, Color.BLUE);

            // Show chart in Swing JFrame
            ChartPanel chartPanel = new ChartPanel(chart);
            JFrame frame = new JFrame("Faculty Ratings Dashboard - " + dept);
            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
            frame.setContentPane(chartPanel);
            frame.setSize(800, 600);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}

// Main class
public class FacultyFeedbackSystemManager {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        int ch;

        do {
            System.out.println("\n====== FACULTY FEEDBACK SYSTEM ======");
            System.out.println("1. Student Portal");
            System.out.println("2. HOD Login");
            System.out.println("3. Exit");
            System.out.print("Enter your choice: ");
            ch = sc.nextInt();
            sc.nextLine();

            switch (ch) {
                case 1:
                    Student s = new Student("", "");
                    System.out.println("\n1. Sign Up");
                    System.out.println("2. Login");
                    System.out.print("Enter choice: ");
                    int choice = sc.nextInt();
                    sc.nextLine();

                    if (choice == 1) {
                        s.signUp();
                    } else if (choice == 2) {
                        s.login();
                    } else {
                        System.out.println("Invalid choice!");
                    }
                    break;

                case 2:
                    HOD h = new HOD("", "");
                    h.login();
                    break;

                case 3:
                    System.out.println("Exiting system...");
                    break;

                default:
                    System.out.println("Invalid choice! Try again.");
            }
        } while (ch != 3);
    }
}
