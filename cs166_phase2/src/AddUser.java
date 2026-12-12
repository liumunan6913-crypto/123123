import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.*;
import java.util.concurrent.ExecutionException;
import javax.swing.*;

public class AddUser {
    private final JFrame frame = new JFrame("Add User");
    private final JTextField name = new JTextField(26);
    private final JTextField email = new JTextField(26);
    private final JTextArea bio = new JTextArea(3, 26);
    private final JButton save = new JButton("Save");

    private void show() {
        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 4));
        fields.add(new JLabel("Name (required)"));
        fields.add(name);
        fields.add(new JLabel("Email (required)"));
        fields.add(email);
        fields.add(new JLabel("Bio (optional)"));
        bio.setLineWrap(true);
        bio.setWrapStyleWord(true);
        fields.add(new JScrollPane(bio));

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(fields, BorderLayout.CENTER);
        panel.add(save, BorderLayout.SOUTH);
        save.addActionListener(event -> submit());
        frame.setContentPane(panel);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private void submit() {
        String fullName = name.getText().trim();
        String address = email.getText().trim();
        String biography = bio.getText().trim();
        if (fullName.isEmpty() || !address.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            JOptionPane.showMessageDialog(frame, "Enter a name and a valid email address.");
            return;
        }

        save.setEnabled(false);
        new SwingWorker<Integer, Void>() {
            protected Integer doInBackground() throws SQLException {
                String url = "jdbc:postgresql://127.0.0.1:31810/phase2_db";
                String sql = "INSERT INTO users (name, email, bio) VALUES (?, ?, ?) RETURNING user_id";
                try (Connection db = DriverManager.getConnection(url, "mliu241", "");
                     PreparedStatement stmt = db.prepareStatement(sql)) {
                    stmt.setString(1, fullName);
                    stmt.setString(2, address);
                    stmt.setString(3, biography.isEmpty() ? null : biography);
                    try (ResultSet rows = stmt.executeQuery()) {
                        rows.next();
                        return rows.getInt(1);
                    }
                }
            }

            protected void done() {
                save.setEnabled(true);
                try {
                    int id = get();
                    JOptionPane.showMessageDialog(frame, "User saved. ID: " + id);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    JOptionPane.showMessageDialog(frame, "Save was interrupted.");
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    boolean duplicate = cause instanceof SQLException
                            && "23505".equals(((SQLException) cause).getSQLState());
                    String message = duplicate ? "This email is already registered."
                            : "Could not save user: " + cause.getMessage();
                    JOptionPane.showMessageDialog(frame, message);
                }
            }
        }.execute();
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new AddUser().show());
    }
}
