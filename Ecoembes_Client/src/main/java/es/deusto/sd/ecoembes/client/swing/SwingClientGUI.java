package es.deusto.sd.ecoembes.client.swing;

import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;

import es.deusto.sd.ecoembes.client.data.DumpsterCreationDTO;
import es.deusto.sd.ecoembes.client.data.DumpsterDTO;
import es.deusto.sd.ecoembes.client.data.FillLevel;
import es.deusto.sd.ecoembes.client.data.PlantCapacityDTO;
import es.deusto.sd.ecoembes.client.data.RecyclingPlantDTO;

public class SwingClientGUI extends JFrame {

	private static final long serialVersionUID = 1L;

	private final SwingClientController controller;
	private final JPanel content = new JPanel(new BorderLayout(10, 10));
	private final JPanel loginPanel = new JPanel(new GridLayout(0, 2, 8, 8));
	private final JTextField emailField = new JTextField();
	private final JTextField postalCodeField = new JTextField();
	private final JTextField statusDateField = new JTextField(LocalDate.now().toString());
	private final JTextField usageStartField = new JTextField(LocalDate.now().minusDays(7).toString());
	private final JTextField usageEndField = new JTextField(LocalDate.now().toString());
	private final JTextField capacityDateField = new JTextField(LocalDate.now().toString());
	private final JTextField dumpsterIdsField = new JTextField();
	private final DefaultTableModel dumpsterTableModel = new DefaultTableModel(
			new Object[] { "ID", "Location", "Postal code", "Capacity", "Containers", "Fill level" }, 0) {
			private static final long serialVersionUID = 1L;
			@Override
			public boolean isCellEditable(int row, int column) {
				return false;
			}
		};
	private final JTable dumpsterTable = new JTable(dumpsterTableModel);
	private final JComboBox<RecyclingPlantDTO> plantCombo = new JComboBox<>();
	private final JTextArea outputArea = new JTextArea(8, 50);

	public SwingClientGUI(SwingClientController controller) {
		this.controller = controller;
		initialize();
	}

	private void initialize() {
		setTitle("Ecoembes Client");
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setSize(900, 650);
		setLocationRelativeTo(null);
		content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
		setContentPane(content);
		showLoginPanel();
	}

	private void showLoginPanel() {
		loginPanel.removeAll();
		JPasswordField passwordField = new JPasswordField();
		JButton loginButton = new JButton("Log in");

		loginPanel.setBorder(BorderFactory.createEmptyBorder(140, 180, 140, 180));
		loginPanel.add(new JLabel("Email"));
		loginPanel.add(emailField);
		loginPanel.add(new JLabel("Password"));
		loginPanel.add(passwordField);
		loginPanel.add(new JLabel());
		loginPanel.add(loginButton);
		loginButton.addActionListener(event -> {
			String email = emailField.getText().trim();
			String password = new String(passwordField.getPassword());
			if (email.isEmpty() || password.isEmpty()) {
				showError("Enter both email and password.");
				return;
			}
			runAsync(() -> controller.login(email, password), loggedIn -> {
				if (loggedIn) {
					showWorkspace();
				} else {
					showError("Login failed. Check your credentials.");
				}
			});
		});

		content.removeAll();
		content.add(loginPanel, BorderLayout.CENTER);
		content.revalidate();
		content.repaint();
	}

	private void showWorkspace() {
		JTabbedPane tabs = new JTabbedPane();
		tabs.addTab("Dumpsters", createDumpstersPanel());
		tabs.addTab("Status", createStatusPanel());
		tabs.addTab("Recycling plants", createPlantsPanel());

		JButton logoutButton = new JButton("Log out");
		logoutButton.addActionListener(event -> runAsync(() -> {
			controller.logout();
			return null;
		}, ignored -> showLoginPanel()));

		JPanel header = new JPanel(new BorderLayout());
		header.add(new JLabel("Ecoembes management"), BorderLayout.WEST);
		header.add(logoutButton, BorderLayout.EAST);
		content.removeAll();
		content.add(header, BorderLayout.NORTH);
		content.add(tabs, BorderLayout.CENTER);
		content.add(new JScrollPane(outputArea), BorderLayout.SOUTH);
		outputArea.setEditable(false);
		content.revalidate();
		content.repaint();
		loadDumpsters();
		loadPlants();
	}

	private JPanel createDumpstersPanel() {
		JPanel panel = new JPanel(new BorderLayout(8, 8));
		dumpsterTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		panel.add(new JScrollPane(dumpsterTable), BorderLayout.CENTER);

		JButton refreshButton = new JButton("Refresh list");
		JButton createButton = new JButton("Create dumpster");
		JButton usageButton = new JButton("View usage");
		JPanel actions = new JPanel();
		actions.add(refreshButton);
		actions.add(createButton);
		actions.add(new JLabel("From (YYYY-MM-DD)"));
		usageStartField.setColumns(10);
		usageEndField.setColumns(10);
		actions.add(usageStartField);
		actions.add(new JLabel("To"));
		actions.add(usageEndField);
		actions.add(usageButton);
		panel.add(actions, BorderLayout.NORTH);

		refreshButton.addActionListener(event -> loadDumpsters());
		createButton.addActionListener(event -> createDumpster());
		usageButton.addActionListener(event -> showSelectedDumpsterUsage());
		return panel;
	}

	private JPanel createStatusPanel() {
		JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
		panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
		JButton checkButton = new JButton("Check status");
		panel.add(new JLabel("Postal code"));
		panel.add(postalCodeField);
		panel.add(new JLabel("Date (YYYY-MM-DD)"));
		panel.add(statusDateField);
		panel.add(new JLabel());
		panel.add(checkButton);
		checkButton.addActionListener(event -> {
			String postalCode = postalCodeField.getText().trim();
			if (postalCode.isEmpty()) {
				showError("Enter a postal code.");
				return;
			}
			try {
				LocalDate date = parseDate(statusDateField.getText());
				runAsync(() -> controller.getStatus(postalCode, date),
						status -> showOutput("Dumpster status for " + postalCode + " on " + date + ": " + status));
			} catch (IllegalArgumentException exception) {
				showError(exception.getMessage());
			}
		});
		return panel;
	}

	private JPanel createPlantsPanel() {
		JPanel panel = new JPanel(new GridLayout(0, 2, 8, 8));
		panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
		plantCombo.setRenderer((list, plant, index, isSelected, cellHasFocus) -> {
			JLabel label = new JLabel(plant == null ? "Select a plant" : plant.getName() + " (ID " + plant.getId() + ")");
			if (isSelected) {
				label.setOpaque(true);
				label.setBackground(list.getSelectionBackground());
				label.setForeground(list.getSelectionForeground());
			}
			return label;
		});
		JButton refreshButton = new JButton("Refresh plants");
		JButton capacityButton = new JButton("Check capacity");
		JButton assignButton = new JButton("Assign dumpsters");
		panel.add(new JLabel("Plant"));
		panel.add(plantCombo);
		panel.add(new JLabel("Date (YYYY-MM-DD)"));
		panel.add(capacityDateField);
		panel.add(new JLabel("Dumpster IDs (comma-separated)"));
		panel.add(dumpsterIdsField);
		panel.add(refreshButton);
		panel.add(capacityButton);
		panel.add(new JLabel());
		panel.add(assignButton);
		refreshButton.addActionListener(event -> loadPlants());
		capacityButton.addActionListener(event -> checkPlantCapacity());
		assignButton.addActionListener(event -> assignDumpsters());
		return panel;
	}

	private void loadDumpsters() {
		runAsync(controller::getDumpsters, dumpsters -> {
			dumpsterTableModel.setRowCount(0);
			if (dumpsters == null) {
				showOutput("No dumpster data was returned.");
				return;
			}
			for (DumpsterDTO dumpster : dumpsters) {
				dumpsterTableModel.addRow(new Object[] { dumpster.getId(), dumpster.getLocation(),
						dumpster.getPostalCode(), dumpster.getCapacity(), dumpster.getNumContainers(), dumpster.getFillLevel() });
			}
			showOutput("Loaded " + dumpsters.size() + " dumpster(s).");
		});
	}

	private void loadPlants() {
		runAsync(controller::getPlants, plants -> {
			DefaultComboBoxModel<RecyclingPlantDTO> model = new DefaultComboBoxModel<>();
			if (plants != null) {
				plants.forEach(model::addElement);
			}
			plantCombo.setModel(model);
			showOutput("Loaded " + model.getSize() + " recycling plant(s).");
		});
	}

	private void createDumpster() {
		JTextField location = new JTextField();
		JTextField postalCode = new JTextField();
		JTextField capacity = new JTextField();
		JTextField containers = new JTextField();
		JComboBox<FillLevel> fillLevel = new JComboBox<>(FillLevel.values());
		JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
		form.add(new JLabel("Location"));
		form.add(location);
		form.add(new JLabel("Postal code"));
		form.add(postalCode);
		form.add(new JLabel("Capacity"));
		form.add(capacity);
		form.add(new JLabel("Number of containers"));
		form.add(containers);
		form.add(new JLabel("Fill level"));
		form.add(fillLevel);
		if (JOptionPane.showConfirmDialog(this, form, "Create dumpster", JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
			return;
		}
		try {
			if (location.getText().isBlank() || postalCode.getText().isBlank()) {
				throw new IllegalArgumentException("Location and postal code are required.");
			}
			int capacityValue = Integer.parseInt(capacity.getText().trim());
			int containerCount = Integer.parseInt(containers.getText().trim());
			if (capacityValue <= 0 || containerCount <= 0) {
				throw new IllegalArgumentException("Capacity and container count must be positive.");
			}
			DumpsterCreationDTO dto = new DumpsterCreationDTO(location.getText().trim(), postalCode.getText().trim(),
					capacityValue, containerCount, (FillLevel) fillLevel.getSelectedItem());
			runAsync(() -> controller.createDumpster(dto), created -> {
				showOutput("Created dumpster " + (created == null ? "successfully." : "#" + created.getId() + "."));
				loadDumpsters();
			});
		} catch (NumberFormatException exception) {
			showError("Capacity and container count must be valid whole numbers.");
		} catch (IllegalArgumentException exception) {
			showError(exception.getMessage());
		}
	}

	private void showSelectedDumpsterUsage() {
		int selectedRow = dumpsterTable.getSelectedRow();
		if (selectedRow < 0) {
			showError("Select a dumpster first.");
			return;
		}
		long dumpsterId = ((Number) dumpsterTableModel.getValueAt(selectedRow, 0)).longValue();
		try {
			LocalDate start = parseDate(usageStartField.getText());
			LocalDate end = parseDate(usageEndField.getText());
			if (start.isAfter(end)) {
				throw new IllegalArgumentException("The start date must not be after the end date.");
			}
			runAsync(() -> controller.getUsage(dumpsterId, start, end),
					usage -> {
						StringBuilder details = new StringBuilder("Usage for dumpster #").append(dumpsterId)
								.append(" (").append(start).append(" to ").append(end).append("):");
						if (usage != null) {
							usage.forEach(record -> details.append("\n").append(record.getDate()).append(" — ")
									.append(record.getContainers()).append(" containers, ").append(record.getFillLevel()));
						}
						showOutput(details.toString());
					});
		} catch (IllegalArgumentException exception) {
			showError(exception.getMessage());
		}
	}

	private void checkPlantCapacity() {
		RecyclingPlantDTO plant = (RecyclingPlantDTO) plantCombo.getSelectedItem();
		if (plant == null) {
			showError("Select a recycling plant first.");
			return;
		}
		try {
			LocalDate date = parseDate(capacityDateField.getText());
			runAsync(() -> controller.getCapacity(plant.getId(), date), this::showCapacity);
		} catch (IllegalArgumentException exception) {
			showError(exception.getMessage());
		}
	}

	private void showCapacity(PlantCapacityDTO capacity) {
		if (capacity == null) {
			showOutput("No capacity data was returned.");
		} else {
			showOutput("Plant #" + capacity.getPlantId() + " capacity on " + capacity.getDate() + ": "
					+ capacity.getCapacityTons() + " tons.");
		}
	}

	private void assignDumpsters() {
		RecyclingPlantDTO plant = (RecyclingPlantDTO) plantCombo.getSelectedItem();
		if (plant == null) {
			showError("Select a recycling plant first.");
			return;
		}
		try {
			String rawIds = dumpsterIdsField.getText().trim();
			if (rawIds.isEmpty()) {
				throw new IllegalArgumentException("Enter one or more dumpster IDs separated by commas.");
			}
			List<Long> ids = new ArrayList<>();
			for (String rawId : Arrays.asList(rawIds.split(","))) {
				long id = Long.parseLong(rawId.trim());
				if (id <= 0) {
					throw new IllegalArgumentException("Dumpster IDs must be positive.");
				}
				if (!ids.contains(id)) {
					ids.add(id);
				}
			}
			runAsync(() -> controller.assign(plant.getId(), ids),
					assigned -> showOutput(assigned ? "Dumpsters assigned successfully." : "The assignment was not accepted."));
		} catch (NumberFormatException exception) {
			showError("Enter valid numeric dumpster IDs separated by commas.");
		} catch (IllegalArgumentException exception) {
			showError(exception.getMessage());
		}
	}

	private LocalDate parseDate(String value) {
		try {
			return LocalDate.parse(value.trim());
		} catch (DateTimeParseException exception) {
			throw new IllegalArgumentException("Enter a valid date in YYYY-MM-DD format.", exception);
		}
	}

	private <T> void runAsync(Callable<T> operation, Consumer<T> onSuccess) {
		setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
		new SwingWorker<T, Void>() {
			@Override
			protected T doInBackground() throws Exception {
				return operation.call();
			}

			@Override
			protected void done() {
				setCursor(Cursor.getDefaultCursor());
				try {
					onSuccess.accept(get());
				} catch (InterruptedException exception) {
					Thread.currentThread().interrupt();
					showError("The request was interrupted.");
				} catch (ExecutionException exception) {
					Throwable cause = exception.getCause() == null ? exception : exception.getCause();
					showError(cause.getMessage() == null ? "The server request failed." : cause.getMessage());
				}
			}
		}.execute();
	}

	private void showOutput(String message) {
		outputArea.setText(message == null ? "No data returned." : message);
	}

	private void showError(String message) {
		JOptionPane.showMessageDialog(this, message, "Ecoembes Client", JOptionPane.ERROR_MESSAGE);
	}

}
