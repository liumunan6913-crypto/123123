import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.*;

public class AddComment {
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
        List<Choice> items = new ArrayList<>();
        try (Statement stmt = db.createStatement(); ResultSet rows = stmt.executeQuery(sql)) {
            while (rows.next()) {
                items.add(new Choice(rows.getInt(1), rows.getString(2)));
            }
        }
        return items;
    }

    private static int insertComment(int postId, int authorId, String body) throws SQLException {
        String sql = "INSERT INTO comments (post_id, user_id, content) VALUES (?, ?, ?) RETURNING comment_id";
        try (Connection db = connect(); PreparedStatement stmt = db.prepareStatement(sql)) {
            stmt.setInt(1, postId);
            stmt.setInt(2, authorId);
            stmt.setString(3, body);
            try (ResultSet rows = stmt.executeQuery()) {
                rows.next();
                return rows.getInt(1);
            }
        }
    }

    private static void show(List<Choice> posts, List<Choice> users) {
        if (posts.isEmpty() || users.isEmpty()) {
            JOptionPane.showMessageDialog(null, "Create a user and a post before adding a comment.");
            return;
        }
        JFrame frame = new JFrame("Add Comment");
        JComboBox<Choice> postBox = new JComboBox<>(posts.toArray(new Choice[0]));
        JComboBox<Choice> userBox = new JComboBox<>(users.toArray(new Choice[0]));
        postBox.setSelectedIndex(-1);
        userBox.setSelectedIndex(-1);
        JPanel header = new JPanel(new GridLayout(0, 1, 0, 4));
        header.add(new JLabel("Post"));
        header.add(postBox);
        header.add(new JLabel("Comment author"));
        header.add(userBox);
        header.add(new JLabel("Comment"));
        JTextArea content = new JTextArea(5, 32);
        content.setLineWrap(true);
        content.setWrapStyleWord(true);
        JButton save = new JButton("Add Comment");
        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(header, BorderLayout.NORTH);
        panel.add(new JScrollPane(content), BorderLayout.CENTER);
        panel.add(save, BorderLayout.SOUTH);

        save.addActionListener(event -> {
            Choice post = (Choice) postBox.getSelectedItem();
            Choice author = (Choice) userBox.getSelectedItem();
            String body = content.getText().trim();
            if (post == null || author == null || body.isEmpty()) {
                JOptionPane.showMessageDialog(frame, "Choose a post and an author, and enter a comment.");
                return;
            }
            save.setEnabled(false);
            new SwingWorker<Integer, Void>() {
                protected Integer doInBackground() throws SQLException {
                    return insertComment(post.id, author.id, body);
                }

                protected void done() {
                    try {
                        int id = get();
                        JOptionPane.showMessageDialog(frame, "Comment ID: " + id + "\nPost: " + post
                                + "\nComment author: " + author);
                        frame.dispose();
                    } catch (ExecutionException ex) {
                        JOptionPane.showMessageDialog(frame, "Could not add comment: " + ex.getCause().getMessage());
                        save.setEnabled(true);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        JOptionPane.showMessageDialog(frame, "Interrupted. Check the comments before retrying.");
                    }
                }
            }.execute();
        });
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.setContentPane(panel);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    public static void main(String[] args) {
        try (Connection db = connect()) {
            List<Choice> posts = choices(db, "SELECT p.post_id, p.title || ' - ' || u.name FROM posts p "
                    + "JOIN users u ON u.user_id = p.user_id ORDER BY p.post_id DESC");
            List<Choice> users = choices(db, "SELECT user_id, name FROM users ORDER BY name, user_id");
            SwingUtilities.invokeLater(() -> show(posts, users));
        } catch (SQLException ex) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, "Could not load posts or users: " + ex.getMessage()));
        }
    }
}
