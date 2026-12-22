package edu.yu.team22;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.Arrays;

public class Main {

    private final DatabaseManager db;
    private final AuthService auth;
    private final EnrollmentService enrollment;
    private final JFrame window;

    private Main(DatabaseManager db, AuthService auth,
                 EnrollmentService enrollment) {

        this.db = db;
        this.auth = auth;
        this.enrollment = enrollment;

        window = new JFrame("Course Management System");

        window.setDefaultCloseOperation(
                JFrame.DO_NOTHING_ON_CLOSE);

        window.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                closeApplication();
            }
        });

        window.setMinimumSize(new Dimension(640, 450));
        window.setSize(780, 510);
        window.setLocationRelativeTo(null);
    }

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            DatabaseManager db = null;

            try {
                String file = "database/CourseManagement.db";

                if (!Files.isRegularFile(Path.of(file))) {
                    throw new SQLException(
                            "Cannot find " + file
                                    + ". Run from the project folder.");
                }

                db = new DatabaseManager("jdbc:sqlite:" + file);
                db.initialize();

                AuthService auth = new AuthService(db);

                EnrollmentService enrollment =
                        new EnrollmentService(db, auth);

                Main app = new Main(db, auth, enrollment);

                app.showSignIn();
                app.window.setVisible(true);

            } catch (SQLException | RuntimeException ex) {

                if (db != null) {
                    try {
                        db.close();
                    } catch (SQLException closeError) {
                        ex.addSuppressed(closeError);
                    }
                }

                JOptionPane.showMessageDialog(
                        null,
                        ex.getMessage(),
                        "Could not start",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    // Sign-in screen
    private void showSignIn() {
        showAccountForm(false, false);
    }

    // Sign-in and registration form
    private void showAccountForm(boolean create, boolean admin) {

        if (admin) {
            auth.requireRole("ADMIN");
        }

        String title = admin ? "Create account"
                : create ? "Student sign-up" : "Sign in";

        JTextField name = new JTextField(24);
        JTextField username = new JTextField(24);
        JPasswordField password = new JPasswordField(24);

        JComboBox<String> role = new JComboBox<>(
                new String[]{"STUDENT", "INSTRUCTOR", "ADMIN"});

        JPanel form = new JPanel(
                new GridLayout(0, 1, 0, 5));

        if (create) {
            form.add(new JLabel("Full name"));
            form.add(name);
        }

        form.add(new JLabel("Username"));
        form.add(username);

        form.add(new JLabel("Password"));
        form.add(password);

        if (admin) {
            form.add(new JLabel("Role"));
            form.add(role);
        }

        JButton submit = new JButton(
                create ? "Create account" : "Sign in");

        JButton back = new JButton(
                create ? "Back" : "Register as a student");

        JPanel actions = new JPanel(
                new FlowLayout(FlowLayout.CENTER));

        actions.add(back);
        actions.add(submit);

        back.addActionListener(event -> {

            password.setText("");

            if (admin) {
                showAdmin();
            } else if (create) {
                showSignIn();
            } else {
                showAccountForm(true, false);
            }
        });

        submit.addActionListener(event -> {

            char[] secret = password.getPassword();
            password.setText("");

            try {

                if (!create) {

                    User user = auth.signIn(
                            username.getText(), secret);

                    switch (user.getRole()) {

                        case "STUDENT" -> showStudent();

                        case "INSTRUCTOR" -> showInstructor();

                        case "ADMIN" -> showAdmin();

                        default -> {
                            auth.signOut();
                            throw new SecurityException(
                                    "Unknown account role");
                        }
                    }

                } else if (admin) {

                    auth.requireRole("ADMIN");

                    db.createUser(
                            (String) role.getSelectedItem(),
                            name.getText(),
                            username.getText(),
                            secret);

                    showAdmin();

                } else {

                    auth.signUpStudent(
                            name.getText(),
                            username.getText(),
                            secret);

                    showSignIn();

                    JOptionPane.showMessageDialog(
                            window,
                            "Account created. You can sign in now.");
                }

            } catch (SQLException
                     | IllegalArgumentException
                     | SecurityException ex) {

                showError(ex);

            } finally {
                Arrays.fill(secret, (char) 0);
            }
        });

        JPanel center = new JPanel(new GridBagLayout());
        center.add(form);

        showPage(title, center, actions, admin);

        window.getRootPane().setDefaultButton(submit);

        (create ? name : username).requestFocusInWindow();
    }

    // Admin screen
    private void showAdmin() {

        auth.requireRole("ADMIN");

        DefaultTableModel model = new DefaultTableModel(
                new String[]{
                        "ID", "Full name", "Username", "Role"
                }, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(model);

        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        table.setRowHeight(26);

        table.getColumnModel()
                .getColumn(0).setMaxWidth(70);

        JButton add = new JButton("Create account");
        JButton rename = new JButton("Rename");
        JButton delete = new JButton("Delete");
        JButton refresh = new JButton("Refresh");

        JPanel actions = new JPanel();

        actions.add(add);
        actions.add(rename);
        actions.add(delete);
        actions.add(refresh);

        add.addActionListener(
                event -> showAccountForm(true, true));

        rename.addActionListener(
                event -> editAccount(table, false));

        delete.addActionListener(
                event -> editAccount(table, true));

        refresh.addActionListener(
                event -> showAdmin());

        JTabbedPane tabs = new JTabbedPane();

        JPanel accounts = new JPanel(new BorderLayout());

        accounts.add(
                new JScrollPane(table),
                BorderLayout.CENTER);

        accounts.add(actions, BorderLayout.SOUTH);

        tabs.addTab("Accounts", accounts);

        // Member 3 adds department, course and section tabs here.

        showPage("Administration", tabs, null, true);

        try {

            auth.requireRole("ADMIN");

            for (User user : db.listUsers()) {

                model.addRow(new Object[]{
                        user.getUserId(),
                        user.getFullName(),
                        user.getUsername(),
                        user.getRole()
                });
            }

        } catch (SQLException | SecurityException ex) {
            showError(ex);
        }
    }

    // Rename or delete an account
    private void editAccount(JTable table, boolean delete) {

        try {

            User admin = auth.requireRole("ADMIN");

            int row = table.getSelectedRow();

            if (row < 0) {
                throw new IllegalArgumentException(
                        "Select an account first.");
            }

            int id = (int) table.getValueAt(row, 0);

            if (delete) {

                if (id == admin.getUserId()) {
                    throw new IllegalArgumentException(
                            "You cannot delete your active account.");
                }

                String message = "Delete account "
                        + table.getValueAt(row, 2) + "?";

                if (JOptionPane.showConfirmDialog(
                        window,
                        message,
                        "Confirm deletion",
                        JOptionPane.YES_NO_OPTION)
                        != JOptionPane.YES_OPTION) {
                    return;
                }

                auth.requireRole("ADMIN");
                db.deleteUser(id);

            } else {

                String name = JOptionPane.showInputDialog(
                        window,
                        "Full name",
                        table.getValueAt(row, 1));

                if (name == null) {
                    return;
                }

                auth.requireRole("ADMIN");
                db.renameUser(id, name);

                if (id == admin.getUserId()) {
                    admin.setFullName(name.strip());
                }
            }

            showAdmin();

        } catch (SQLException
                 | IllegalArgumentException
                 | SecurityException ex) {

            showError(ex);
        }
    }

    // Student enrollment and timetable screen
    private void showStudent() {
        User student = auth.requireRole("STUDENT");

        // Tab 1: Available Sections
        String[] offeringCols = {"Section ID", "Course", "Section", "Instructor", "Available Seats", "Schedule"};
        DefaultTableModel offeringsModel = new DefaultTableModel(offeringCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable offeringsTable = new JTable(offeringsModel);
        offeringsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        offeringsTable.setRowHeight(25);

        JButton registerBtn = new JButton("Register");
        JButton refreshBtn1 = new JButton("Refresh");

        JPanel offeringsBottom = new JPanel();
        offeringsBottom.add(registerBtn);
        offeringsBottom.add(refreshBtn1);

        registerBtn.addActionListener(e -> {
            int row = offeringsTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(window, "Please select a section first.");
                return;
            }
            try {
                int sectionId = (int) offeringsTable.getValueAt(row, 0);
                enrollment.register(sectionId);
                JOptionPane.showMessageDialog(window, "Registered successfully!");
                showStudent();
            } catch (Exception ex) {
                showError(ex);
            }
        });

        refreshBtn1.addActionListener(e -> showStudent());

        JPanel offeringsPanel = new JPanel(new BorderLayout());
        offeringsPanel.add(new JScrollPane(offeringsTable), BorderLayout.CENTER);
        offeringsPanel.add(offeringsBottom, BorderLayout.SOUTH);

        // Tab 2: My Timetable
        String[] timetableCols = {"Section ID", "Course", "Section", "Instructor", "Schedule"};
        DefaultTableModel timetableModel = new DefaultTableModel(timetableCols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable timetableTable = new JTable(timetableModel);
        timetableTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        timetableTable.setRowHeight(25);

        JButton withdrawBtn = new JButton("Withdraw");
        JButton refreshBtn2 = new JButton("Refresh");

        JPanel timetableBottom = new JPanel();
        timetableBottom.add(withdrawBtn);
        timetableBottom.add(refreshBtn2);

        withdrawBtn.addActionListener(e -> {
            int row = timetableTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(window, "Please select a section to withdraw.");
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(window, "Are you sure you want to withdraw?", "Withdraw", JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }
            try {
                int sectionId = (int) timetableTable.getValueAt(row, 0);
                enrollment.withdraw(sectionId);
                JOptionPane.showMessageDialog(window, "Withdrawn successfully!");
                showStudent();
            } catch (Exception ex) {
                showError(ex);
            }
        });

        refreshBtn2.addActionListener(e -> showStudent());

        JPanel timetablePanel = new JPanel(new BorderLayout());
        timetablePanel.add(new JScrollPane(timetableTable), BorderLayout.CENTER);
        timetablePanel.add(timetableBottom, BorderLayout.SOUTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Available Sections", offeringsPanel);
        tabs.addTab("My Timetable", timetablePanel);

        showPage("Student - " + student.getFullName(), tabs, null, true);

        // Fill tables using simple loops
        try {
            for (Section s : enrollment.listOfferings()) {
                int freeSeats = enrollment.availableSeats(s.getSectionId());
                String schedule = formatSchedule(s);
                offeringsModel.addRow(new Object[]{
                    s.getSectionId(),
                    s.getCourse().toString(),
                    s.getSectionNumber(),
                    s.getInstructor().getFullName(),
                    freeSeats + " / " + s.getCapacity(),
                    schedule
                });
            }

            for (Section s : enrollment.myTimetable()) {
                String schedule = formatSchedule(s);
                timetableModel.addRow(new Object[]{
                    s.getSectionId(),
                    s.getCourse().toString(),
                    s.getSectionNumber(),
                    s.getInstructor().getFullName(),
                    schedule
                });
            }
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private String formatSchedule(Section s) {
        String text = "";
        for (int i = 0; i < s.getMeetings().size(); i++) {
            text += s.getMeetings().get(i).toString();
            if (i < s.getMeetings().size() - 1) {
                text += ", ";
            }
        }
        return text;
    }

    // Member 3 will add assigned sections and roster controls.
    private void showInstructor() {

        User instructor = auth.requireRole("INSTRUCTOR");

        JLabel welcome = new JLabel(
                "Welcome, " + instructor.getFullName(),
                SwingConstants.CENTER);

        showPage("Instructor", welcome, null, true);
    }

    // Display the selected screen
    private void showPage(String title,
                          JComponent content,
                          JPanel actions,
                          boolean signedIn) {

        JPanel page = new JPanel(
                new BorderLayout(12, 16));

        page.setBorder(
                BorderFactory.createEmptyBorder(
                        20, 24, 20, 24));

        JPanel header = new JPanel(new BorderLayout());

        JLabel heading = new JLabel(title);

        heading.setFont(
                heading.getFont().deriveFont(
                        Font.BOLD, 22f));

        header.add(heading, BorderLayout.WEST);

        if (signedIn) {

            JButton logout = new JButton("Sign out");

            logout.addActionListener(
                    event -> signOut());

            header.add(logout, BorderLayout.EAST);
        }

        page.add(header, BorderLayout.NORTH);
        page.add(content, BorderLayout.CENTER);

        if (actions != null) {
            page.add(actions, BorderLayout.SOUTH);
        }

        window.getRootPane().setDefaultButton(null);

        window.setContentPane(page);
        window.revalidate();
        window.repaint();
    }

    // Display error messages
    private void showError(Exception ex) {

        JOptionPane.showMessageDialog(
                window,
                ex.getMessage(),
                "Account error",
                JOptionPane.ERROR_MESSAGE);
    }

    // Sign out
    private void signOut() {

        auth.signOut();
        showSignIn();
    }

    // Close the application
    private void closeApplication() {

        auth.signOut();

        try {
            db.close();

        } catch (SQLException ex) {
            showError(ex);

        } finally {
            window.dispose();
        }
    }
}