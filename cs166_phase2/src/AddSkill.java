import java.awt.BorderLayout;
import java.sql.*;
import java.util.concurrent.ExecutionException;
import javax.swing.*;

public class AddSkill {
    private static final String URL = "jdbc:postgresql://127.0.0.1:31810/phase2_db";

    private static int insertSkill(String name) throws SQLException {
        String sql = "INSERT INTO skills (name) VALUES (?) RETURNING skill_id";
        try (Connection db = DriverManager.getConnection(URL, "mliu241", "");
             PreparedStatement stmt = db.prepareStatement(sql)) {
            stmt.setString(1, name);
            try (ResultSet rows = stmt.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    private static void show() {
        JFrame frame = new JFrame("Add Skill");
        JTextField name = new JTextField(26);
        JButton save = new JButton("Save");
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(new JLabel("Skill name"), BorderLayout.NORTH);
        panel.add(name, BorderLayout.CENTER);
        panel.add(save, BorderLayout.SOUTH);

        save.addActionListener(event -> {
            String skill = name.getText().trim();
            if (skill.isEmpty()) {
                JOptionPane.showMessageDialog(frame, "Enter a skill name.");
                name.requestFocusInWindow();
                return;
            }
            save.setEnabled(false);
            new SwingWorker<Integer, Void>() {
                protected Integer doInBackground() throws SQLException {
                    return insertSkill(skill);
                }

                protected void done() {
                    try {
                        int id = get();
                        JOptionPane.showMessageDialog(frame, "Skill ID: " + id + "\nName: " + skill);
                        frame.dispose();
                    } catch (ExecutionException ex) {
                        Throwable cause = ex.getCause();
                        boolean duplicate = cause instanceof SQLException
                                && "23505".equals(((SQLException) cause).getSQLState());
                        String message = duplicate ? "This skill already exists."
                                : "Could not save skill: " + cause.getMessage();
                        JOptionPane.showMessageDialog(frame, message);
                        save.setEnabled(true);
                        name.requestFocusInWindow();
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        JOptionPane.showMessageDialog(frame, "Interrupted. Check the skills list before retrying.");
                    }
                }
            }.execute();
        });

        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setContentPane(panel);
        frame.getRootPane().setDefaultButton(save);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(AddSkill::show);
    }
}
