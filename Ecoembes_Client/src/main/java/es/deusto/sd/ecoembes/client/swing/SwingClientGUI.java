package es.deusto.sd.ecoembes.client.swing;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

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
import javax.swing.SwingWorker;

import es.deusto.sd.ecoembes.client.data.DumpsterCreationDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterUsageDTO;
import es.deusto.sd.ecoembes.client.data.FillLevel;
import es.deusto.sd.ecoembes.client.data.RecyclingPlantDTO;

/**
 * IAG - CLAUDE SUPPORT: This class is the Swing GUI of the Ecoembes staff desktop application.
 * Swing GUI of the Ecoembes staff desktop application.
 * The calls to the server run in a background thread (SwingWorker) so the window never freezes.
 */
public final class SwingClientGUI extends JFrame {

    private static final long serialVersionUID = 1L;

    private static final String AUTOMATIC = "Automatic";

    private final transient SwingClientController controller;
    private final JTextArea outputArea = new JTextArea(10, 50);

    public SwingClientGUI(SwingClientController controller) {
        this.controller = controller;
        setTitle("Ecoembes Client");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(760, 560);
        setLocationRelativeTo(null);
        outputArea.setEditable(false);
        outputArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        showLoginPanel();
    }

    // ---------------------------------------------------------------- LOGIN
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

        loginButton.addActionListener(e -> {
            String email = emailField.getText().trim();
            String password = new String(passwordField.getPassword());
            if (email.isEmpty() || password.isEmpty()) {
                showError("Enter both email and password.");
                return;
            }
            runAsync(() -> controller.login(email, password), ok -> {
                if (ok) {
                    showWorkspace();
                } else {
                    showError("Login failed. Check your email and password.");
                }
            });
        });

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBorder(BorderFactory.createEmptyBorder(130, 150, 0, 150));
        wrapper.add(form, BorderLayout.NORTH);
        showPanel(wrapper);
        getRootPane().setDefaultButton(loginButton); // Enter key = log in
    }

    // ---------------------------------------------------------------- WORKSPACE
    private void showWorkspace() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Dumpsters", createDumpstersPanel());
        tabs.addTab("Status", createStatusPanel());
        tabs.addTab("Recycling Plants", createPlantsPanel());

        JButton logoutButton = new JButton("Log out");
        logoutButton.addActionListener(e -> runAsync(
                () -> {
                    controller.logout();
                    return null;
                },
                result -> showLoginPanel(),
                ex -> {
                    // The local session is already closed even if the server could not be reached
                    showLoginPanel();
                    showError("Logged out locally, but the server request failed: " + messageOf(ex));
                }));

        JPanel header = new JPanel(new BorderLayout());
        header.add(new JLabel("Ecoembes Management  -  " + controller.getEmail()), BorderLayout.WEST);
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

        usageButton.addActionListener(e -> showUsage(idField.getText(), startField.getText(), endField.getText()));
        listButton.addActionListener(e -> listDumpsters());
        createButton.addActionListener(e -> createDumpster());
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

        checkButton.addActionListener(e -> checkStatus(postalCodeField.getText(), dateField.getText()));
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

        listButton.addActionListener(e -> listPlants());
        capacityButton.addActionListener(e -> checkCapacity(plantIdField.getText(), dateField.getText()));
        assignButton.addActionListener(e -> assignDumpsters(plantIdField.getText(), dumpsterIdsField.getText()));
        return wrapTop(form);
    }

    // ---------------------------------------------------------------- ACTIONS
    private void listDumpsters() {
        runAsync(controller::getDumpsters, dumpsters -> {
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
        });
    }

    private void createDumpster() {
        JTextField location = new JTextField();
        JTextField postalCode = new JTextField();
        JTextField capacity = new JTextField();
        JTextField containers = new JTextField("0");
        JComboBox<String> fillLevel = new JComboBox<>(
                new String[] { AUTOMATIC, FillLevel.GREEN.name(), FillLevel.ORANGE.name(), FillLevel.RED.name() });

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Location:"));
        form.add(location);
        form.add(new JLabel("Postal code:"));
        form.add(postalCode);
        form.add(new JLabel("Capacity (containers):"));
        form.add(capacity);
        form.add(new JLabel("Containers now:"));
        form.add(containers);
        form.add(new JLabel("Fill level:"));
        form.add(fillLevel);

        int choice = JOptionPane.showConfirmDialog(this, form, "Create Dumpster",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        DumpsterCreationDTO dto;
        try {
            if (location.getText().isBlank() || postalCode.getText().isBlank()) {
                throw new IllegalArgumentException("Location and postal code are required.");
            }
            int capacityValue = Integer.parseInt(capacity.getText().trim());
            int containerCount = Integer.parseInt(containers.getText().trim());
            if (capacityValue <= 0 || containerCount < 0 || containerCount > capacityValue) {
                throw new IllegalArgumentException("Capacity must be > 0 and containers must be between 0 and the capacity.");
            }
            String selected = (String) fillLevel.getSelectedItem();
            FillLevel level = AUTOMATIC.equals(selected) ? null : FillLevel.valueOf(selected); // null: the server derives it

            dto = new DumpsterCreationDTO(location.getText().trim(), postalCode.getText().trim(),
                    capacityValue, containerCount, level);
        } catch (NumberFormatException ex) {
            showError("Capacity and containers must be whole numbers.");
            return;
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
            return;
        }

        runAsync(() -> controller.createDumpster(dto), created -> outputArea.setText(created == null
                ? "Dumpster created."
                : "Created dumpster #" + created.getId() + " (" + created.getLocation() + ") with fill level "
                        + created.getFillLevel() + "."));
    }

    private void showUsage(String idText, String startText, String endText) {
        long id;
        LocalDate start;
        LocalDate end;
        try {
            id = parsePositiveId(idText, "Dumpster ID");
            start = parseDate(startText);
            end = parseDate(endText);
            if (start.isAfter(end)) {
                throw new IllegalArgumentException("Start date must not be after end date.");
            }
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
            return;
        }

        runAsync(() -> controller.getUsage(id, start, end), usage -> {
            if (usage == null) {
                outputArea.setText("Dumpster #" + id + " does not exist.");
                return;
            }
            if (usage.isEmpty()) {
                outputArea.setText("No usage records for dumpster #" + id + " between " + start + " and " + end + ".");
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
        });
    }

    private void checkStatus(String postalCodeText, String dateText) {
        String postalCode = postalCodeText.trim();
        LocalDate date;
        try {
            if (postalCode.isEmpty()) {
                throw new IllegalArgumentException("Enter a postal code.");
            }
            date = parseDate(dateText);
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
            return;
        }

        runAsync(() -> controller.getStatus(postalCode, date), status -> outputArea.setText(status == null
                ? "No data for postal code " + postalCode + " on " + date + "."
                : "Status of postal code " + postalCode + " on " + date + ": " + status));
    }

    private void listPlants() {
        runAsync(controller::getPlants, plants -> {
            if (plants == null || plants.isEmpty()) {
                outputArea.setText("No recycling plants found.");
                return;
            }
            StringBuilder sb = new StringBuilder("Recycling plants (capacity today):\n");
            for (RecyclingPlantDTO p : plants) {
                sb.append("ID ").append(p.getId())
                  .append(" | ").append(p.getName())
                  .append(" | ").append(p.getLocation())
                  .append(" | ").append(String.format(Locale.ROOT, "%.2f", p.getCapacity())).append(" tons")
                  .append("\n");
            }
            outputArea.setText(sb.toString());
        });
    }

    private void checkCapacity(String plantIdText, String dateText) {
        long plantId;
        LocalDate date;
        try {
            plantId = parsePositiveId(plantIdText, "Plant ID");
            date = parseDate(dateText);
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
            return;
        }

        runAsync(() -> controller.getCapacity(plantId, date), capacity -> outputArea.setText(capacity == null
                ? "Recycling plant #" + plantId + " does not exist."
                : "Plant #" + plantId + " capacity on " + date + ": " + String.format(Locale.ROOT, "%.2f", capacity) + " tons."));
    }

    private void assignDumpsters(String plantIdText, String idsText) {
        long plantId;
        List<Long> ids;
        try {
            plantId = parsePositiveId(plantIdText, "Plant ID");
            ids = parseIds(idsText);
        } catch (IllegalArgumentException ex) {
            showError(ex.getMessage());
            return;
        }

        runAsync(() -> controller.assign(plantId, ids), ok -> outputArea.setText(ok
                ? "Assigned dumpsters " + ids + " to plant #" + plantId + ". The plant has been notified."
                : "The assignment was not accepted."));
    }

    // ---------------------------------------------------------------- HELPERS
    /** Runs a server call in a background thread; the result is processed in the Swing thread. */
    private <T> void runAsync(Callable<T> task, Consumer<T> onSuccess) {
        runAsync(task, onSuccess, this::showError);
    }

    private <T> void runAsync(Callable<T> task, Consumer<T> onSuccess, Consumer<Throwable> onError) {
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                setCursor(Cursor.getDefaultCursor());
                try {
                    onSuccess.accept(get());
                } catch (ExecutionException ex) {
                    onError.accept(ex.getCause() != null ? ex.getCause() : ex);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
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

    private String messageOf(Throwable ex) {
        String message = ex.getMessage();
        return message == null || message.isBlank() ? "The server request failed." : message;
    }

    private void showError(Throwable ex) {
        showError(messageOf(ex));
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Ecoembes Client", JOptionPane.ERROR_MESSAGE);
    }
}
