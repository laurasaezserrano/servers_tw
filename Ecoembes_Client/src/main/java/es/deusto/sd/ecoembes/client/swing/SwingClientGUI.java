package es.deusto.sd.ecoembes.client.swing;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import es.deusto.sd.ecoembes.client.data.DumpsterCreationDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterUsageDTO;
import es.deusto.sd.ecoembes.client.data.FillLevel;
import es.deusto.sd.ecoembes.client.data.PlantCapacityDTO;
import es.deusto.sd.ecoembes.client.data.RecyclingPlantDTO;

public class SwingClientGUI extends JFrame {

    private static final long serialVersionUID = 1L;

    private final SwingClientController controller;
    private final JTextArea outputArea = new JTextArea(10, 50);

    public SwingClientGUI(SwingClientController controller) {
        this.controller = controller;
        setTitle("Ecoembes Client");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(700, 500);
        setLocationRelativeTo(null);
        outputArea.setEditable(false);
        showLoginPanel();
    }

    private void showLoginPanel() {
        JTextField emailField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        JButton loginButton = new JButton("Log in");

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("Email:"));
        form.add(emailField);
        form.add(new JLabel("Password:"));
        form.add(passwordField);
        form.add(new JLabel());
        form.add(loginButton);

        loginButton.addActionListener(_ -> {
            String email = emailField.getText().trim();
            String password = new String(passwordField.getPassword());
            if (email.isEmpty() || password.isEmpty()) {
                showError("Enter both email and password.");
                return;
            }
            try {
                if (controller.login(email, password)) {
                    showWorkspace();
                } else {
                    showError("Login failed. Check your credentials.");
                }
            } catch (Exception ex) {
                showError(ex);
            }
        });

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createEmptyBorder(130, 150, 0, 150));
        wrapper.add(form, BorderLayout.NORTH);
        showPanel(wrapper);
    }

    private void showWorkspace() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dumpsters", createDumpstersPanel());
        tabs.addTab("Status", createStatusPanel());
        tabs.addTab("Recycling Plants", createPlantsPanel());

        JButton logoutButton = new JButton("Log out");
        logoutButton.addActionListener(_ -> {
            try {
                controller.logout();
            } catch (Exception ex) {
                String detail = ex.getMessage() == null ? "server error" : ex.getMessage();
                showError("Logged out locally, but the server request failed: " + detail);
            }
            showLoginPanel();
        });

        JPanel header = new JPanel(new BorderLayout());
        header.add(new JLabel("Ecoembes Management"), BorderLayout.WEST);
        header.add(logoutButton, BorderLayout.EAST);

        outputArea.setText("Logged in. Use the tabs above to manage dumpsters and recycling plants.");

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(header, BorderLayout.NORTH);
        panel.add(tabs, BorderLayout.CENTER);
        panel.add(new JScrollPane(outputArea), BorderLayout.SOUTH);
        showPanel(panel);
    }

    private JPanel createDumpstersPanel() {
        JTextField idField = new JTextField();
        JTextField startField = new JTextField(LocalDate.now().minusDays(7).toString());
        JTextField endField = new JTextField(LocalDate.now().toString());
        JButton usageButton = new JButton("View Usage");
        JButton listButton = new JButton("List Dumpsters");
        JButton createButton = new JButton("Create Dumpster");

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Dumpster ID (for usage):"));
        form.add(idField);
        form.add(new JLabel("From (YYYY-MM-DD):"));
        form.add(startField);
        form.add(new JLabel("To (YYYY-MM-DD):"));
        form.add(endField);
        form.add(usageButton);
        form.add(listButton);
        form.add(new JLabel());
        form.add(createButton);

        usageButton.addActionListener(_ -> showUsage(idField.getText(), startField.getText(), endField.getText()));
        listButton.addActionListener(_ -> listDumpsters());
        createButton.addActionListener(_ -> createDumpster());
        return wrapTop(form);
    }

    private JPanel createStatusPanel() {
        JTextField postalCodeField = new JTextField();
        JTextField dateField = new JTextField(LocalDate.now().toString());
        JButton checkButton = new JButton("Check Status");

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Postal code:"));
        form.add(postalCodeField);
        form.add(new JLabel("Date (YYYY-MM-DD):"));
        form.add(dateField);
        form.add(new JLabel());
        form.add(checkButton);

        checkButton.addActionListener(_ -> checkStatus(postalCodeField.getText(), dateField.getText()));
        return wrapTop(form);
    }

    private JPanel createPlantsPanel() {
        JTextField plantIdField = new JTextField();
        JTextField dateField = new JTextField(LocalDate.now().toString());
        JTextField dumpsterIdsField = new JTextField();
        JButton listButton = new JButton("List Plants");
        JButton capacityButton = new JButton("Check Capacity");
        JButton assignButton = new JButton("Assign Dumpsters");

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Plant ID:"));
        form.add(plantIdField);
        form.add(new JLabel("Date (YYYY-MM-DD):"));
        form.add(dateField);
        form.add(new JLabel("Dumpster IDs (comma-separated):"));
        form.add(dumpsterIdsField);
        form.add(listButton);
        form.add(capacityButton);
        form.add(new JLabel());
        form.add(assignButton);

        listButton.addActionListener(_ -> listPlants());
        capacityButton.addActionListener(_ -> checkCapacity(plantIdField.getText(), dateField.getText()));
        assignButton.addActionListener(_ -> assignDumpsters(plantIdField.getText(), dumpsterIdsField.getText()));
        return wrapTop(form);
    }

    private void listDumpsters() {
        try {
            List<DumpsterDTO> dumpsters = controller.getDumpsters();
            if (dumpsters == null || dumpsters.isEmpty()) {
                outputArea.setText("No dumpsters found.");
                return;
            }
            StringBuilder sb = new StringBuilder("Dumpsters:\n");
            for (DumpsterDTO d : dumpsters) {
                sb.append("ID ").append(d.getId())
                  .append(" | ").append(d.getLocation())
                  .append(" (").append(d.getPostalCode()).append(")")
                  .append(" | capacity: ").append(d.getCapacity())
                  .append(" | containers: ").append(d.getNumContainers())
                  .append(" | fill: ").append(d.getFillLevel())
                  .append("\n");
            }
            outputArea.setText(sb.toString());
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void createDumpster() {
        JTextField location = new JTextField();
        JTextField postalCode = new JTextField();
        JTextField capacity = new JTextField();
        JTextField containers = new JTextField();
        JComboBox<FillLevel> fillLevel = new JComboBox<>(FillLevel.values());

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Location:"));
        form.add(location);
        form.add(new JLabel("Postal code:"));
        form.add(postalCode);
        form.add(new JLabel("Capacity:"));
        form.add(capacity);
        form.add(new JLabel("Containers:"));
        form.add(containers);
        form.add(new JLabel("Fill level:"));
        form.add(fillLevel);

        int choice = JOptionPane.showConfirmDialog(this, form, "Create Dumpster",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            if (location.getText().isBlank() || postalCode.getText().isBlank()) {
                throw new IllegalArgumentException("Location and postal code are required.");
            }
            int capacityValue = Integer.parseInt(capacity.getText().trim());
            int containerCount = Integer.parseInt(containers.getText().trim());
            if (capacityValue <= 0 || containerCount < 0) {
                throw new IllegalArgumentException("Capacity must be > 0 and containers cannot be negative.");
            }

            DumpsterCreationDTO dto = new DumpsterCreationDTO(
                    location.getText().trim(),
                    postalCode.getText().trim(),
                    capacityValue,
                    containerCount,
                    (FillLevel) fillLevel.getSelectedItem());

            DumpsterDTO created = controller.createDumpster(dto);
            outputArea.setText(created == null
                    ? "Dumpster created."
                    : "Created dumpster #" + created.getId() + " (" + created.getLocation() + ").");
        } catch (NumberFormatException ex) {
            showError("Capacity and containers must be whole numbers.");
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void showUsage(String idText, String startText, String endText) {
        try {
            long id = parsePositiveId(idText, "Dumpster ID");
            LocalDate start = parseDate(startText);
            LocalDate end = parseDate(endText);
            if (start.isAfter(end)) {
                throw new IllegalArgumentException("Start date must not be after end date.");
            }

            List<DumpsterUsageDTO> usage = controller.getUsage(id, start, end);
            if (usage == null || usage.isEmpty()) {
                outputArea.setText("No usage records found for dumpster #" + id + ".");
                return;
            }
            StringBuilder sb = new StringBuilder("Usage for dumpster #").append(id).append(":\n");
            for (DumpsterUsageDTO u : usage) {
                sb.append(u.getDate())
                  .append(" | containers: ").append(u.getContainers())
                  .append(" | fill: ").append(u.getFillLevel())
                  .append("\n");
            }
            outputArea.setText(sb.toString());
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void checkStatus(String postalCodeText, String dateText) {
        try {
            String postalCode = postalCodeText.trim();
            if (postalCode.isEmpty()) {
                throw new IllegalArgumentException("Enter a postal code.");
            }
            LocalDate date = parseDate(dateText);
            FillLevel status = controller.getStatus(postalCode, date);
            outputArea.setText(status == null
                    ? "No status found for " + postalCode + " on " + date + "."
                    : "Status for " + postalCode + " on " + date + ": " + status);
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void listPlants() {
        try {
            List<RecyclingPlantDTO> plants = controller.getPlants();
            if (plants == null || plants.isEmpty()) {
                outputArea.setText("No recycling plants found.");
                return;
            }
            StringBuilder sb = new StringBuilder("Recycling plants:\n");
            for (RecyclingPlantDTO p : plants) {
                sb.append("ID ").append(p.getId()).append(" | ").append(p.getName()).append("\n");
            }
            outputArea.setText(sb.toString());
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void checkCapacity(String plantIdText, String dateText) {
        try {
            long plantId = parsePositiveId(plantIdText, "Plant ID");
            LocalDate date = parseDate(dateText);
            PlantCapacityDTO capacity = controller.getCapacity(plantId, date);
            outputArea.setText(capacity == null
                    ? "No capacity data found for plant #" + plantId + " on " + date + "."
                    : "Plant #" + capacity.getPlantId() + " capacity on " + capacity.getDate()
                            + ": " + capacity.getCapacityTons() + " tons.");
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private void assignDumpsters(String plantIdText, String idsText) {
        try {
            long plantId = parsePositiveId(plantIdText, "Plant ID");
            List<Long> ids = parseIds(idsText);
            boolean ok = controller.assign(plantId, ids);
            outputArea.setText(ok
                    ? "Assigned dumpsters " + ids + " to plant #" + plantId + "."
                    : "Assignment rejected.");
        } catch (Exception ex) {
            showError(ex);
        }
    }

    private JPanel wrapTop(JPanel form) {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        wrapper.add(form, BorderLayout.NORTH);
        return wrapper;
    }

    private long parsePositiveId(String text, String label) {
        try {
            long id = Long.parseLong(text.trim());
            if (id <= 0) {
                throw new IllegalArgumentException(label + " must be positive.");
            }
            return id;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " must be a whole number.", ex);
        }
    }

    private List<Long> parseIds(String text) {
        if (text.trim().isEmpty()) {
            throw new IllegalArgumentException("Enter one or more dumpster IDs separated by commas.");
        }
        List<Long> ids = new ArrayList<>();
        for (String part : text.split(",")) {
            long id = parsePositiveId(part, "Dumpster ID");
            if (!ids.contains(id)) {
                ids.add(id);
            }
        }
        return ids;
    }

    private LocalDate parseDate(String text) {
        try {
            return LocalDate.parse(text.trim());
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Enter a valid date in YYYY-MM-DD format.", ex);
        }
    }

    private void showPanel(JPanel panel) {
        setContentPane(panel);
        revalidate();
        repaint();
    }

    private void showError(Exception ex) {
        String message = ex.getMessage();
        showError(message == null || message.isBlank() ? "The server request failed." : message);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Ecoembes Client", JOptionPane.ERROR_MESSAGE);
    }
}