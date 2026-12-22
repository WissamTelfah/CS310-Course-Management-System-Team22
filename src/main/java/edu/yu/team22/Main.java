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
        showAdmin(0);
    }

    private void showAdmin(int selectedTab) {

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

        tabs.addTab("Departments", departmentPanel());
        tabs.addTab("Courses", coursePanel());
        tabs.addTab("Sections", sectionPanel());
        tabs.setSelectedIndex(selectedTab);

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

    // Admin catalog panels. Read-only tables; changes use the existing database API.
    private DefaultTableModel readOnlyModel(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JTable makeTable(DefaultTableModel model) {
        JTable table = new JTable(model) {
            @Override
            public String getToolTipText(java.awt.event.MouseEvent event) {
                int row = rowAtPoint(event.getPoint());
                int column = columnAtPoint(event.getPoint());
                if (row < 0 || column < 0) return null;
                return String.valueOf(getValueAt(row, column));
            }
        };
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(26);
        if (table.getColumnCount() > 0) {
            table.getColumnModel().getColumn(0).setMaxWidth(90);
        }
        return table;
    }

    private int selectedId(JTable table) {
        int row = table.getSelectedRow();
        if (row < 0) throw new IllegalArgumentException("Select a row first.");
        return ((Number) table.getValueAt(row, 0)).intValue();
    }

    private JPanel tablePanel(JTable table, JButton... buttons) {
        JPanel panel = new JPanel(new BorderLayout());
        JPanel actions = new JPanel();
        for (JButton button : buttons) actions.add(button);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    @FunctionalInterface
    private interface CatalogAction {
        void run() throws SQLException;
    }

    private void catalogAction(CatalogAction action) {
        try {
            auth.requireRole("ADMIN");
            action.run();
        } catch (SQLException | RuntimeException ex) {
            showError(ex);
        }
    }

    private boolean confirmDelete(String description) {
        return JOptionPane.showConfirmDialog(window,
                "Delete " + description + "?", "Confirm deletion",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE)
                == JOptionPane.YES_OPTION;
    }

    private JPanel departmentPanel() {
        DefaultTableModel model = readOnlyModel("ID", "Department");
        JTable table = makeTable(model);
        JButton add = new JButton("Add department");
        JButton rename = new JButton("Rename");
        JButton delete = new JButton("Delete");
        JButton refresh = new JButton("Refresh");

        add.addActionListener(event -> catalogAction(() -> {
            String name = JOptionPane.showInputDialog(window, "Department name");
            if (name == null) return;
            auth.requireRole("ADMIN");
            db.createDepartment(name);
            showAdmin(1);
        }));
        rename.addActionListener(event -> catalogAction(() -> {
            int id = selectedId(table);
            String name = JOptionPane.showInputDialog(window, "Department name",
                    table.getValueAt(table.getSelectedRow(), 1));
            if (name == null) return;
            auth.requireRole("ADMIN");
            db.renameDepartment(id, name);
            showAdmin(1);
        }));
        delete.addActionListener(event -> catalogAction(() -> {
            int id = selectedId(table);
            if (db.listCourses().stream().anyMatch(c -> c.getDepartment().getDepartmentId() == id)) {
                throw new IllegalStateException("Move or remove this department's courses first.");
            }
            if (!confirmDelete("the selected department")) return;
            auth.requireRole("ADMIN");
            db.deleteDepartment(id);
            showAdmin(1);
        }));
        refresh.addActionListener(event -> showAdmin(1));

        catalogAction(() -> {
            for (Department department : db.listDepartments()) {
                model.addRow(new Object[]{department.getDepartmentId(), department.getName()});
            }
        });
        return tablePanel(table, add, rename, delete, refresh);
    }

    private JPanel coursePanel() {
        DefaultTableModel model = readOnlyModel("ID", "Code", "Course name", "Department");
        JTable table = makeTable(model);
        JButton add = new JButton("Add course");
        JButton edit = new JButton("Edit");
        JButton delete = new JButton("Delete");
        JButton refresh = new JButton("Refresh");

        add.addActionListener(event -> catalogAction(() -> editCourseForm(null)));
        edit.addActionListener(event -> catalogAction(() -> {
            int id = selectedId(table);
            Course course = db.listCourses().stream()
                    .filter(c -> c.getCourseId() == id).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Course not found."));
            editCourseForm(course);
        }));
        delete.addActionListener(event -> catalogAction(() -> {
            int id = selectedId(table);
            if (db.listSections().stream().anyMatch(s -> s.getCourse().getCourseId() == id)) {
                throw new IllegalStateException("Remove this course's sections first.");
            }
            if (!confirmDelete("the selected course")) return;
            auth.requireRole("ADMIN");
            db.deleteCourse(id);
            showAdmin(2);
        }));
        refresh.addActionListener(event -> showAdmin(2));

        catalogAction(() -> {
            for (Course course : db.listCourses()) {
                model.addRow(new Object[]{course.getCourseId(), course.getCode(),
                        course.getTitle(), course.getDepartment().getName()});
            }
        });
        return tablePanel(table, add, edit, delete, refresh);
    }

    private void editCourseForm(Course existing) throws SQLException {
        auth.requireRole("ADMIN");
        java.util.List<Department> departments = db.listDepartments();
        if (departments.isEmpty()) throw new IllegalStateException("Add a department first.");

        JTextField code = new JTextField(existing == null ? "" : existing.getCode(), 24);
        JTextField title = new JTextField(existing == null ? "" : existing.getTitle(), 24);
        JComboBox<Department> department = new JComboBox<>(departments.toArray(new Department[0]));
        if (existing != null) {
            for (int i = 0; i < departments.size(); i++) {
                if (departments.get(i).getDepartmentId() == existing.getDepartment().getDepartmentId()) {
                    department.setSelectedIndex(i);
                    break;
                }
            }
        }
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 5));
        form.add(new JLabel("Course code"));
        form.add(code);
        form.add(new JLabel("Course name"));
        form.add(title);
        form.add(new JLabel("Department"));
        form.add(department);
        if (JOptionPane.showConfirmDialog(window, form,
                existing == null ? "Add course" : "Edit course",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;

        auth.requireRole("ADMIN");
        Department selected = (Department) department.getSelectedItem();
        if (existing == null) db.createCourse(code.getText(), title.getText(), selected);
        else db.updateCourse(existing.getCourseId(), code.getText(), title.getText(), selected);
        showAdmin(2);
    }

    private JPanel sectionPanel() {
        DefaultTableModel model = readOnlyModel("ID", "Course", "Section",
                "Instructor", "Seats used / Capacity", "Meetings");
        JTable table = makeTable(model);
        table.getColumnModel().getColumn(5).setPreferredWidth(300);
        JButton add = new JButton("Add section");
        JButton edit = new JButton("Edit");
        JButton delete = new JButton("Delete");
        JButton refresh = new JButton("Refresh");

        add.addActionListener(event -> catalogAction(() -> editSectionForm(null)));
        edit.addActionListener(event -> catalogAction(() -> {
            Section section = db.findSection(selectedId(table))
                    .orElseThrow(() -> new IllegalArgumentException("Section not found."));
            editSectionForm(section);
        }));
        delete.addActionListener(event -> catalogAction(() -> {
            int id = selectedId(table);
            if (!confirmDelete("the selected section and its meetings")) return;
            auth.requireRole("ADMIN");
            db.deleteSection(id);
            showAdmin(3);
        }));
        refresh.addActionListener(event -> showAdmin(3));

        catalogAction(() -> {
            for (Section section : db.listSections()) {
                int enrolled = section.getCapacity() - db.availableSeats(section.getSectionId());
                model.addRow(new Object[]{section.getSectionId(), section.getCourse().toString(),
                        section.getNumber(), section.getInstructor().getFullName(),
                        enrolled + " / " + section.getCapacity(), formatSchedule(section)});
            }
        });
        return tablePanel(table, add, edit, delete, refresh);
    }

    // A section owns one or more weekly meetings. Preserve its course and number on edit.
    private void editSectionForm(Section existing) throws SQLException {
        auth.requireRole("ADMIN");
        java.util.List<Course> courses = db.listCourses();
        java.util.List<Instructor> instructors = db.listUsers().stream()
                .filter(user -> user instanceof Instructor)
                .map(user -> (Instructor) user).toList();
        if (courses.isEmpty() || instructors.isEmpty()) {
            throw new IllegalStateException("Create a course and an instructor account first.");
        }

        JComboBox<Course> courseBox = new JComboBox<>(courses.toArray(new Course[0]));
        JComboBox<Instructor> instructorBox = new JComboBox<>(instructors.toArray(new Instructor[0]));
        instructorBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean selected, boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                if (value instanceof Instructor instructor) {
                    setText(instructor.getFullName() + " (" + instructor.getUsername() + ")");
                }
                return this;
            }
        });
        JTextField number = new JTextField(existing == null ? "" : existing.getNumber(), 12);
        JTextField capacity = new JTextField(existing == null ? "30" : String.valueOf(existing.getCapacity()), 12);

        DefaultListModel<Schedule> meetings = new DefaultListModel<>();
        if (existing != null) {
            for (int i = 0; i < courses.size(); i++) {
                if (courses.get(i).getCourseId() == existing.getCourse().getCourseId()) courseBox.setSelectedIndex(i);
            }
            for (int i = 0; i < instructors.size(); i++) {
                if (instructors.get(i).getUserId() == existing.getInstructor().getUserId()) instructorBox.setSelectedIndex(i);
            }
            for (Schedule meeting : existing.getMeetings()) meetings.addElement(meeting);
            courseBox.setEnabled(false);
            number.setEditable(false);
        }

        JPanel fields = new JPanel(new GridLayout(0, 2, 8, 5));
        fields.add(new JLabel("Course")); fields.add(courseBox);
        fields.add(new JLabel("Section number")); fields.add(number);
        fields.add(new JLabel("Instructor")); fields.add(instructorBox);
        fields.add(new JLabel("Capacity")); fields.add(capacity);

        JList<Schedule> meetingList = new JList<>(meetings);
        meetingList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        meetingList.setVisibleRowCount(5);
        JButton addMeeting = new JButton("Add meeting");
        JButton editMeeting = new JButton("Edit meeting");
        JButton removeMeeting = new JButton("Remove meeting");
        addMeeting.addActionListener(event -> catalogAction(() -> {
            Schedule meeting = meetingForm(null);
            if (meeting != null) meetings.addElement(meeting);
        }));
        editMeeting.addActionListener(event -> catalogAction(() -> {
            int index = meetingList.getSelectedIndex();
            if (index < 0) throw new IllegalArgumentException("Select a meeting first.");
            Schedule meeting = meetingForm(meetings.getElementAt(index));
            if (meeting != null) meetings.set(index, meeting);
        }));
        removeMeeting.addActionListener(event -> catalogAction(() -> {
            int index = meetingList.getSelectedIndex();
            if (index < 0) throw new IllegalArgumentException("Select a meeting first.");
            meetings.remove(index);
        }));
        JPanel meetingActions = new JPanel();
        meetingActions.add(addMeeting); meetingActions.add(editMeeting); meetingActions.add(removeMeeting);
        JPanel meetingPanel = new JPanel(new BorderLayout(0, 5));
        meetingPanel.setBorder(BorderFactory.createTitledBorder("Weekly meetings - at least one required"));
        meetingPanel.add(new JScrollPane(meetingList), BorderLayout.CENTER);
        meetingPanel.add(meetingActions, BorderLayout.SOUTH);
        JPanel form = new JPanel(new BorderLayout(0, 10));
        form.add(fields, BorderLayout.NORTH);
        form.add(meetingPanel, BorderLayout.CENTER);

        // Keep the form open on invalid input so that the administrator can correct it.
        while (JOptionPane.showConfirmDialog(window, form,
                existing == null ? "Add section" : "Edit section",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                auth.requireRole("ADMIN");
                int seats;
                try {
                    seats = Integer.parseInt(capacity.getText().trim());
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException("Capacity must be a positive whole number.");
                }
                java.util.List<Schedule> schedules = java.util.Collections.list(meetings.elements());
                Course course = (Course) courseBox.getSelectedItem();
                Instructor instructor = (Instructor) instructorBox.getSelectedItem();
                if (existing == null) {
                    db.createSection(course, number.getText(), instructor, seats, schedules);
                } else {
                    db.updateSection(existing.getSectionId(), instructor, seats, schedules);
                }
                showAdmin(3);
                return;
            } catch (SQLException | RuntimeException ex) {
                showError(ex);
            }
        }
    }

    private Schedule meetingForm(Schedule existing) {
        JComboBox<java.time.DayOfWeek> day = new JComboBox<>(new java.time.DayOfWeek[]{
                java.time.DayOfWeek.SUNDAY, java.time.DayOfWeek.MONDAY,
                java.time.DayOfWeek.TUESDAY, java.time.DayOfWeek.WEDNESDAY,
                java.time.DayOfWeek.THURSDAY, java.time.DayOfWeek.FRIDAY,
                java.time.DayOfWeek.SATURDAY});
        if (existing != null) day.setSelectedItem(existing.getDay());
        JTextField start = new JTextField(existing == null ? "08:00" : existing.getStartTime().toString(), 10);
        JTextField end = new JTextField(existing == null ? "09:30" : existing.getEndTime().toString(), 10);
        JTextField room = new JTextField(existing == null ? "" : existing.getClassroom(), 15);
        JPanel form = new JPanel(new GridLayout(0, 2, 8, 5));
        form.add(new JLabel("Day")); form.add(day);
        form.add(new JLabel("Start (HH:mm)")); form.add(start);
        form.add(new JLabel("End (HH:mm)")); form.add(end);
        form.add(new JLabel("Classroom")); form.add(room);

        while (JOptionPane.showConfirmDialog(window, form, "Weekly meeting",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                String from = start.getText().trim(), to = end.getText().trim();
                if (!from.matches("\\d{2}:\\d{2}") || !to.matches("\\d{2}:\\d{2}")) {
                    throw new IllegalArgumentException("Use 24-hour HH:mm format, for example 09:30.");
                }
                return new Schedule((java.time.DayOfWeek) day.getSelectedItem(),
                        java.time.LocalTime.parse(from), java.time.LocalTime.parse(to), room.getText());
            } catch (RuntimeException ex) {
                showError(ex);
            }
        }
        return null;
    }

    // Instructor sees only their own assigned sections and the selected section's roster.
    private void showInstructor() {
        User instructor = auth.requireRole("INSTRUCTOR");
        DefaultTableModel sections = readOnlyModel("ID", "Course", "Section", "Capacity", "Schedule");
        DefaultTableModel roster = readOnlyModel("Student ID", "Full name", "Username");
        JTable sectionsTable = makeTable(sections);
        JTable rosterTable = makeTable(roster);
        sectionsTable.getColumnModel().getColumn(4).setPreferredWidth(300);
        JLabel rosterTitle = new JLabel("Select a section to view its students.");
        Runnable loadRoster = () -> {
            roster.setRowCount(0);
            rosterTitle.setText("Select a section to view its students.");
            if (sectionsTable.getSelectedRow() < 0) return;
            try {
                int id = selectedId(sectionsTable);
                for (Student student : enrollment.roster(id)) {
                    roster.addRow(new Object[]{student.getUserId(), student.getFullName(), student.getUsername()});
                }
                rosterTitle.setText("Section " + id + " - " + roster.getRowCount() + " enrolled student(s)");
            } catch (SQLException | RuntimeException ex) {
                showError(ex);
            }
        };
        sectionsTable.getSelectionModel().addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) loadRoster.run();
        });

        JButton refresh = new JButton("Refresh");
        refresh.addActionListener(event -> showInstructor());
        JPanel top = new JPanel(new BorderLayout());
        top.setBorder(BorderFactory.createTitledBorder("My assigned sections"));
        top.add(new JScrollPane(sectionsTable), BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout(0, 5));
        bottom.setBorder(BorderFactory.createTitledBorder("Student roster"));
        bottom.add(rosterTitle, BorderLayout.NORTH);
        bottom.add(new JScrollPane(rosterTable), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, top, bottom);
        split.setResizeWeight(0.5);
        JPanel actions = new JPanel();
        actions.add(refresh);
        showPage("Instructor - " + instructor.getFullName(), split, actions, true);
        try {
            for (Section section : enrollment.mySections()) {
                sections.addRow(new Object[]{section.getSectionId(), section.getCourse().toString(),
                        section.getNumber(), section.getCapacity(), formatSchedule(section)});
            }
            if (sections.getRowCount() > 0) sectionsTable.setRowSelectionInterval(0, 0);
            else rosterTitle.setText("No assigned sections.");
        } catch (SQLException | RuntimeException ex) {
            showError(ex);
        }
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
                "Operation failed",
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