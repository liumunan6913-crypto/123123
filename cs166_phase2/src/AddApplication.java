import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.*;

public class AddApplication {
    private static Connection connect() throws SQLException {
        return DriverManager.getConnection("jdbc:postgresql://127.0.0.1:31810/phase2_db", "mliu241", "");
    }

    private static final class Choice {
        final int id;
        final String label;

        Choice(int id, String label) {
            this.id = id;
            this.label = label;
        }

        public String toString() {
            return label + " (ID " + id + ")";
        }
    }

    private static List<Choice> choices(Connection db, String sql) throws SQLException {
        List<Choice> result = new ArrayList<>();
        try (Statement stmt = db.createStatement(); ResultSet rows = stmt.executeQuery(sql)) {
            while (rows.next()) {
                result.add(new Choice(rows.getInt(1), rows.getString(2)));
            }
        }
        return result;
    }

    private static String apply(int userId, int jobId) throws SQLException {
        String sql = "INSERT INTO applications (user_id, job_id) "
                + "SELECT ?, job_id FROM jobs WHERE job_id = ? AND status = 'open' "
                + "RETURNING app_id, app_status";
        try (Connection db = connect(); PreparedStatement stmt = db.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, jobId);
            try (ResultSet rows = stmt.executeQuery()) {
                if (!rows.next()) {
                    throw new SQLException("This job is no longer available.");
                }
                return "Application ID: " + rows.getInt(1) + "\nStatus: " + rows.getString(2);
            }
        }
    }

    private static void show(List<Choice> applicants, List<Choice> openings) {
        if (applicants.isEmpty() || openings.isEmpty()) {
            JOptionPane.showMessageDialog(null, "Add at least one user and one open job first.");
            return;
        }
        JFrame frame = new JFrame("Submit Application");
        JComboBox<Choice> users = new JComboBox<>(applicants.toArray(new Choice[0]));
        JComboBox<Choice> jobs = new JComboBox<>(openings.toArray(new Choice[0]));
        users.setSelectedIndex(-1);
        jobs.setSelectedIndex(-1);
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 4));
        fields.add(new JLabel("Applicant"));
        fields.add(users);
        fields.add(new JLabel("Open job"));
        fields.add(jobs);
        JButton submit = new JButton("Submit Application");
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(fields, BorderLayout.CENTER);
        panel.add(submit, BorderLayout.SOUTH);
        submit.addActionListener(event -> {
            Choice user = (Choice) users.getSelectedItem();
            Choice job = (Choice) jobs.getSelectedItem();
            if (user == null || job == null) {
                JOptionPane.showMessageDialog(frame, "Select an applicant and an open job.");
                return;
            }
            submit.setEnabled(false);
            new SwingWorker<String, Void>() {
                protected String doInBackground() throws SQLException {
                    return apply(user.id, job.id);
                }
                protected void done() {
                    try {
                        String receipt = get();
                        JOptionPane.showMessageDialog(frame, receipt);
                        frame.dispose();
                    } catch (ExecutionException ex) {
                        JOptionPane.showMessageDialog(frame, "Could not submit: " + ex.getCause().getMessage());
                        submit.setEnabled(true);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        JOptionPane.showMessageDialog(frame, "Interrupted. Check the application before retrying.");
                    }
                }
            }.execute();
        });
        frame.setContentPane(panel);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    public static void main(String[] args) {
        try (Connection db = connect()) {
            List<Choice> users = choices(db, "SELECT user_id, name FROM users ORDER BY name, user_id");
            List<Choice> jobs = choices(db, "SELECT j.job_id, j.title || ' - ' || c.name "
                    + "FROM jobs j JOIN companies c ON c.company_id = j.company_id "
                    + "WHERE j.status = 'open' ORDER BY j.title, c.name, j.job_id");
            SwingUtilities.invokeLater(() -> show(users, jobs));
        } catch (SQLException ex) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, "Could not load applicants or jobs: " + ex.getMessage()));
        }
    }
}
