import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.*;

public class AddJob {
    private static final String URL = "jdbc:postgresql://127.0.0.1:31810/phase2_db";

    private static final class Company {
        final int id;
        final String name;

        Company(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public String toString() {
            return name + " (ID " + id + ")";
        }
    }

    private final JFrame frame = new JFrame("Add Job");
    private final JComboBox<Company> company;
    private final JTextField title = new JTextField(28);
    private final JTextField location = new JTextField(28);
    private final JTextArea description = new JTextArea(4, 28);
    private final JButton save = new JButton("Save");

    private AddJob(List<Company> companies) {
        company = new JComboBox<>(companies.toArray(new Company[0]));
        company.setSelectedIndex(-1);
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 3));
        fields.add(new JLabel("Company"));
        fields.add(company);
        fields.add(new JLabel("Job title"));
        fields.add(title);
        fields.add(new JLabel("Location"));
        fields.add(location);
        fields.add(new JLabel("Description"));
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        fields.add(new JScrollPane(description));
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(fields, BorderLayout.CENTER);
        panel.add(save, BorderLayout.SOUTH);
        frame.setContentPane(panel);
        save.addActionListener(e -> submit());
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static Connection connect() throws SQLException {
        return DriverManager.getConnection(URL, "mliu241", "");
    }

    private void submit() {
        Company selected = (Company) company.getSelectedItem();
        String jobTitle = title.getText().trim();
        String place = location.getText().trim();
        String details = description.getText().trim();
        if (selected == null || jobTitle.isEmpty() || place.isEmpty() || details.isEmpty()) {
            JOptionPane.showMessageDialog(frame, "Select a company and fill in all job fields.");
            return;
        }
        save.setEnabled(false);
        new SwingWorker<Integer, Void>() {
            protected Integer doInBackground() throws SQLException {
                String sql = "INSERT INTO jobs (company_id, title, location, description) "
                        + "VALUES (?, ?, ?, ?) RETURNING job_id";
                try (Connection db = connect(); PreparedStatement stmt = db.prepareStatement(sql)) {
                    stmt.setInt(1, selected.id);
                    stmt.setString(2, jobTitle);
                    stmt.setString(3, place);
                    stmt.setString(4, details);
                    try (ResultSet rows = stmt.executeQuery()) {
                        rows.next();
                        return rows.getInt(1);
                    }
                }
            }

            protected void done() {
                try {
                    int id = get();
                    JOptionPane.showMessageDialog(frame, "Job saved. ID: " + id + "\nCompany: " + selected);
                    frame.dispose();
                } catch (ExecutionException ex) {
                    JOptionPane.showMessageDialog(frame, "Could not save job: " + ex.getCause().getMessage());
                    save.setEnabled(true);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    JOptionPane.showMessageDialog(frame, "Save was interrupted. Check the database before retrying.");
                }
            }
        }.execute();
    }

    public static void main(String[] args) {
        List<Company> companies = new ArrayList<>();
        try (Connection db = connect(); Statement stmt = db.createStatement();
             ResultSet rows = stmt.executeQuery("SELECT company_id, name FROM companies ORDER BY name, company_id")) {
            while (rows.next()) {
                companies.add(new Company(rows.getInt(1), rows.getString(2)));
            }
        } catch (SQLException ex) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, "Could not load companies: " + ex.getMessage()));
            return;
        }
        SwingUtilities.invokeLater(() -> {
            if (companies.isEmpty()) {
                JOptionPane.showMessageDialog(null, "Add a company before creating a job.");
            } else {
                new AddJob(companies);
            }
        });
    }
}
