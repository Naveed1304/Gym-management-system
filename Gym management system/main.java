import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.sql.*;

public class Main extends JFrame {

    // Database connection
    private final String URL = "jdbc:sqlite:gym.db";

    // GUI components
    JTextField nameField, ageField, phoneField, searchField;
    JComboBox<String> planBox;
    JTable table;
    DefaultTableModel model;

    int selectedMemberId = -1;

    // Constructor
    public Main() {

        setTitle("Gym Management System");
        setSize(950, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        createTable();
        createGUI();
        loadMembers("");

    }

    // Database connection method
    private Connection connect() throws SQLException {

        return DriverManager.getConnection(URL);

    }

    // Create database table
    private void createTable() {

        String sql = """
                CREATE TABLE IF NOT EXISTS members (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    age INTEGER NOT NULL,
                    phone TEXT NOT NULL,
                    plan TEXT NOT NULL
                )
                """;

        try (Connection con = connect();
             Statement stmt = con.createStatement()) {

            stmt.executeUpdate(sql);

        } catch (SQLException e) {

            JOptionPane.showMessageDialog(this, e.getMessage());

        }

    }

    // Create GUI
    private void createGUI() {

        setLayout(new BorderLayout(10, 10));

        JLabel heading = new JLabel(
                "GYM MANAGEMENT SYSTEM",
                JLabel.CENTER
        );

        heading.setFont(new Font("Arial", Font.BOLD, 28));

        // Member form
        JPanel form = new JPanel(new GridLayout(2, 4, 10, 10));

        form.setBorder(
                BorderFactory.createTitledBorder("Member Details")
        );

        nameField = new JTextField();
        ageField = new JTextField();
        phoneField = new JTextField();

        planBox = new JComboBox<>(
                new String[]{
                        "Monthly",
                        "Quarterly",
                        "Half-Yearly",
                        "Yearly"
                }
        );

        form.add(new JLabel("Member Name:"));
        form.add(nameField);

        form.add(new JLabel("Age:"));
        form.add(ageField);

        form.add(new JLabel("Phone Number:"));
        form.add(phoneField);

        form.add(new JLabel("Membership Plan:"));
        form.add(planBox);

        // Buttons
        JButton addButton = new JButton("Add Member");
        JButton updateButton = new JButton("Update Member");
        JButton deleteButton = new JButton("Delete Member");
        JButton clearButton = new JButton("Clear");

        JPanel buttons = new JPanel();

        buttons.add(addButton);
        buttons.add(updateButton);
        buttons.add(deleteButton);
        buttons.add(clearButton);

        // Table
        model = new DefaultTableModel(
                new String[]{"ID", "Name", "Age", "Phone", "Plan"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(model);

        table.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION
        );

        JScrollPane scrollPane = new JScrollPane(table);

        // Search
        searchField = new JTextField(20);

        JButton searchButton = new JButton("Search");
        JButton showAllButton = new JButton("Show All");

        JPanel searchPanel = new JPanel();

        searchPanel.add(new JLabel("Search Member:"));
        searchPanel.add(searchField);
        searchPanel.add(searchButton);
        searchPanel.add(showAllButton);

        // Top panel
        JPanel topPanel = new JPanel(new BorderLayout(10, 10));

        topPanel.add(heading, BorderLayout.NORTH);
        topPanel.add(form, BorderLayout.CENTER);
        topPanel.add(buttons, BorderLayout.SOUTH);

        add(topPanel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(searchPanel, BorderLayout.SOUTH);

        // Button actions
        addButton.addActionListener(e -> addMember());

        updateButton.addActionListener(e -> updateMember());

        deleteButton.addActionListener(e -> deleteMember());

        clearButton.addActionListener(e -> clearForm());

        searchButton.addActionListener(
                e -> loadMembers(searchField.getText().trim())
        );

        showAllButton.addActionListener(e -> {

            searchField.setText("");
            loadMembers("");

        });

        searchField.addActionListener(
                e -> loadMembers(searchField.getText().trim())
        );

        // Select member from table
        table.getSelectionModel().addListSelectionListener(e -> {

            if (!e.getValueIsAdjusting()
                    && table.getSelectedRow() != -1) {

                int row = table.getSelectedRow();

                selectedMemberId = Integer.parseInt(
                        model.getValueAt(row, 0).toString()
                );

                nameField.setText(
                        model.getValueAt(row, 1).toString()
                );

                ageField.setText(
                        model.getValueAt(row, 2).toString()
                );

                phoneField.setText(
                        model.getValueAt(row, 3).toString()
                );

                planBox.setSelectedItem(
                        model.getValueAt(row, 4).toString()
                );

            }

        });

    }

    // Validate member information
    private boolean validateInputs() {

        String name = nameField.getText().trim();
        String ageText = ageField.getText().trim();
        String phone = phoneField.getText().trim();

        if (name.isEmpty() || ageText.isEmpty()
                || phone.isEmpty()) {

            JOptionPane.showMessageDialog(
                    this, "Please fill all fields!"
            );

            return false;

        }

        try {

            int age = Integer.parseInt(ageText);

            if (age < 12 || age > 100) {

                JOptionPane.showMessageDialog(
                        this, "Enter a valid age between 12 and 100."
                );

                return false;

            }

        } catch (NumberFormatException e) {

            JOptionPane.showMessageDialog(
                    this, "Age must be a number."
            );

            return false;

        }

        if (!phone.matches("\\d{10}")) {

            JOptionPane.showMessageDialog(
                    this, "Phone number must contain 10 digits."
            );

            return false;

        }

        return true;

    }

    // ADD MEMBER
    private void addMember() {

        if (!validateInputs()) {
            return;
        }

        String sql = """
                INSERT INTO members(name, age, phone, plan)
                VALUES(?,?,?,?)
                """;

        try (Connection con = connect();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, nameField.getText().trim());

            pst.setInt(2, Integer.parseInt(ageField.getText().trim()));

            pst.setString(3, phoneField.getText().trim());

            pst.setString(4, planBox.getSelectedItem().toString());

            pst.executeUpdate();

            JOptionPane.showMessageDialog(
                    this, "Member Added Successfully!"
            );

            clearForm();
            loadMembers("");

        } catch (SQLException e) {

            JOptionPane.showMessageDialog(this, e.getMessage());

        }

    }

    // DISPLAY MEMBERS
    private void loadMembers(String keyword) {

        model.setRowCount(0);

        String sql = """
                SELECT * FROM members
                WHERE name LIKE ? OR phone LIKE ?
                ORDER BY id DESC
                """;

        try (Connection con = connect();
             PreparedStatement pst = con.prepareStatement(sql)) {

            String search = "%" + keyword + "%";

            pst.setString(1, search);
            pst.setString(2, search);

            ResultSet rs = pst.executeQuery();

            while (rs.next()) {

                model.addRow(new Object[]{

                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getInt("age"),
                        rs.getString("phone"),
                        rs.getString("plan")

                });

            }

        } catch (SQLException e) {

            JOptionPane.showMessageDialog(this, e.getMessage());

        }

    }

    // UPDATE MEMBER
    private void updateMember() {

        if (selectedMemberId == -1) {

            JOptionPane.showMessageDialog(
                    this, "Please select a member from the table."
            );

            return;

        }

        if (!validateInputs()) {
            return;
        }

        String sql = """
                UPDATE members
                SET name=?, age=?, phone=?, plan=?
                WHERE id=?
                """;

        try (Connection con = connect();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setString(1, nameField.getText().trim());

            pst.setInt(2, Integer.parseInt(ageField.getText().trim()));

            pst.setString(3, phoneField.getText().trim());

            pst.setString(4, planBox.getSelectedItem().toString());

            pst.setInt(5, selectedMemberId);

            pst.executeUpdate();

            JOptionPane.showMessageDialog(
                    this, "Member Updated Successfully!"
            );

            clearForm();
            loadMembers("");

        } catch (SQLException e) {

            JOptionPane.showMessageDialog(this, e.getMessage());

        }

    }

    // DELETE MEMBER
    private void deleteMember() {

        if (selectedMemberId == -1) {

            JOptionPane.showMessageDialog(
                    this, "Please select a member first."
            );

            return;

        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to delete this member?",
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION
        );

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        String sql = "DELETE FROM members WHERE id=?";

        try (Connection con = connect();
             PreparedStatement pst = con.prepareStatement(sql)) {

            pst.setInt(1, selectedMemberId);

            pst.executeUpdate();

            JOptionPane.showMessageDialog(
                    this, "Member Deleted Successfully!"
            );

            clearForm();
            loadMembers("");

        } catch (SQLException e) {

            JOptionPane.showMessageDialog(this, e.getMessage());

        }

    }

    // CLEAR FORM
    private void clearForm() {

        nameField.setText("");
        ageField.setText("");
        phoneField.setText("");

        planBox.setSelectedIndex(0);

        selectedMemberId = -1;

        table.clearSelection();

    }

    // MAIN METHOD
    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            new Main().setVisible(true);

        });

    }

}