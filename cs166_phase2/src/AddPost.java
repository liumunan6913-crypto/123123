import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import javax.swing.*;

public class AddPost {
    private static Connection connect() throws SQLException {
        return DriverManager.getConnection("jdbc:postgresql://127.0.0.1:31810/phase2_db", "mliu241", "");
    }

    private static final class Author {
        final int id;
        final String name;

        Author(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public String toString() {
            return name + " (ID " + id + ")";
        }
    }

    private static int insertPost(int authorId, String title, String content) throws SQLException {
        String sql = "INSERT INTO posts (user_id, title, content) VALUES (?, ?, ?) RETURNING post_id";
        try (Connection db = connect(); PreparedStatement stmt = db.prepareStatement(sql)) {
            stmt.setInt(1, authorId);
            stmt.setString(2, title);
            stmt.setString(3, content);
            try (ResultSet result = stmt.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private static void show(List<Author> authors) {
        if (authors.isEmpty()) {
            JOptionPane.showMessageDialog(null, "Create a user before publishing a post.");
            return;
        }
        JFrame frame = new JFrame("Publish Post");
        JComboBox<Author> authorBox = new JComboBox<>(authors.toArray(new Author[0]));
        authorBox.setSelectedIndex(-1);
        JTextField titleBox = new JTextField(32);
        JTextArea contentBox = new JTextArea(6, 32);
        contentBox.setLineWrap(true);
        contentBox.setWrapStyleWord(true);

        JPanel header = new JPanel(new GridLayout(0, 1, 0, 4));
        header.add(new JLabel("Author"));
        header.add(authorBox);
        header.add(new JLabel("Title"));
        header.add(titleBox);
        header.add(new JLabel("Content"));
        JPanel panel = new JPanel(new BorderLayout(0, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        panel.add(header, BorderLayout.NORTH);
        panel.add(new JScrollPane(contentBox), BorderLayout.CENTER);
        JButton publish = new JButton("Publish");
        panel.add(publish, BorderLayout.SOUTH);
        publish.addActionListener(event -> {
            Author author = (Author) authorBox.getSelectedItem();
            String title = titleBox.getText().trim();
            String content = contentBox.getText().trim();
            if (author == null || title.isEmpty() || content.isEmpty()) {
                JOptionPane.showMessageDialog(frame, "Choose an author and enter a title and content.");
                return;
            }
            publish.setEnabled(false);
            new SwingWorker<Integer, Void>() {
                protected Integer doInBackground() throws SQLException {
                    return insertPost(author.id, title, content);
                }

                protected void done() {
                    try {
                        int postId = get();
                        JOptionPane.showMessageDialog(frame, "Post ID: " + postId + "\nAuthor: " + author);
                        frame.dispose();
                    } catch (ExecutionException ex) {
                        JOptionPane.showMessageDialog(frame, "Could not publish: " + ex.getCause().getMessage());
                        publish.setEnabled(true);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        JOptionPane.showMessageDialog(frame, "Interrupted. Check the posts before retrying.");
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
        List<Author> authors = new ArrayList<>();
        try (Connection db = connect(); Statement stmt = db.createStatement();
             ResultSet rows = stmt.executeQuery("SELECT user_id, name FROM users ORDER BY name, user_id")) {
            while (rows.next()) {
                authors.add(new Author(rows.getInt(1), rows.getString(2)));
            }
        } catch (SQLException ex) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, "Could not load authors: " + ex.getMessage()));
            return;
        }
        SwingUtilities.invokeLater(() -> show(authors));
    }
}
