import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class SearchJobs {
    private static final String SQL =
        "SELECT c.company_id, c.name, j.job_id, j.title, j.location, "
        + "(SELECT STRING_AGG(sk.name, ', ' ORDER BY sk.name) "
        + "FROM job_skills link JOIN skills sk ON sk.skill_id = link.skill_id "
        + "WHERE link.job_id = j.job_id) AS required_skills, "
        + "COALESCE(j.status, 'No jobs'), j.description "
        + "FROM companies c LEFT JOIN jobs j ON c.company_id = j.company_id "
        + "WHERE (LOWER(j.title) LIKE LOWER(?) ESCAPE '!' OR LOWER(c.name) LIKE LOWER(?) ESCAPE '!') "
        + "AND LOWER(COALESCE(j.location, '')) LIKE LOWER(?) ESCAPE '!' "
        + "AND (? = 'All' OR COALESCE(j.status, 'No jobs') = ?) "
        + "AND (? = '' OR EXISTS (SELECT 1 FROM job_skills js JOIN skills s ON s.skill_id = js.skill_id "
        + "WHERE js.job_id = j.job_id AND LOWER(s.name) LIKE LOWER(?) ESCAPE '!')) "
        + "ORDER BY c.company_id, j.job_id";

    private static String pattern(String text) {
        return "%" + text.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    private static List<Object[]> find(String keyword, String location, String skill, String status)
            throws SQLException {
        String url = "jdbc:postgresql://127.0.0.1:31810/phase2_db";
        List<Object[]> rows = new ArrayList<>();
        try (Connection db = DriverManager.getConnection(url, "mliu241", "");
             PreparedStatement query = db.prepareStatement(SQL)) {
            query.setString(1, pattern(keyword));
            query.setString(2, pattern(keyword));
            query.setString(3, pattern(location));
            query.setString(4, status);
            query.setString(5, status);
            query.setString(6, skill);
            query.setString(7, pattern(skill));
            try (ResultSet result = query.executeQuery()) {
                while (result.next()) {
                    rows.add(new Object[]{result.getInt(1), result.getString(2), result.getObject(3),
                            result.getString(4), result.getString(5), result.getString(6), result.getString(7),
                            result.getString(8)});
                }
            }
        }
        return rows;
    }

    private final JTextField keyword = new JTextField(20);
    private final JTextField location = new JTextField(12);
    private final JTextField skill = new JTextField(12);
    private final JComboBox<String> status = new JComboBox<>(new String[]{"All", "open", "closed", "No jobs"});
    private final JButton search = new JButton("Search");
    private final JLabel summary = new JLabel(" ");
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Company ID", "Company", "Job ID", "Title", "Location", "Required Skills", "Status", "Job description"}, 0) {
        public boolean isCellEditable(int row, int column) { return false; }
        public Class<?> getColumnClass(int column) { return (column == 0 || column == 2) ? Integer.class : String.class; }
    };

    private void refresh() {
        if (!search.isEnabled()) return;
        String term = keyword.getText().trim();
        String place = location.getText().trim();
        String required = skill.getText().trim();
        String state = (String) status.getSelectedItem();
        search.setEnabled(false);
        summary.setText("Searching...");
        model.setRowCount(0);
        new SwingWorker<List<Object[]>, Void>() {
            protected List<Object[]> doInBackground() throws SQLException {
                return find(term, place, required, state);
            }
            protected void done() {
                try {
                    List<Object[]> rows = get();
                    for (Object[] row : rows) model.addRow(row);
                    summary.setText(rows.isEmpty() ? "No matches." : "Results: " + rows.size());
                } catch (ExecutionException ex) {
                    summary.setText("Search failed.");
                    JOptionPane.showMessageDialog(search, ex.getCause().getMessage());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    summary.setText("Search interrupted.");
                } finally {
                    search.setEnabled(true);
                }
            }
        }.execute();
    }

    private void show() {
        JFrame frame = new JFrame("Search Companies and Jobs");
        JPanel filters = new JPanel(new GridLayout(2, 4, 8, 4));
        filters.add(new JLabel("Company or job title"));
        filters.add(new JLabel("Location"));
        filters.add(new JLabel("Required skill"));
        filters.add(new JLabel("Status"));
        filters.add(keyword);
        filters.add(location);
        filters.add(skill);
        filters.add(status);
        JTable jobs = new JTable(model);
        jobs.setAutoCreateRowSorter(true);
        jobs.getColumnModel().getColumn(5).setPreferredWidth(155);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
        actions.add(search);
        actions.add(summary);
        search.addActionListener(event -> refresh());
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        panel.add(filters, BorderLayout.NORTH);
        panel.add(new JScrollPane(jobs), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        frame.setContentPane(panel);
        frame.getRootPane().setDefaultButton(search);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setSize(1000, 400);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
        refresh();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new SearchJobs().show());
    }
}
