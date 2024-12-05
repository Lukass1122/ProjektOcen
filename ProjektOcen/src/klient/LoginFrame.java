package klient;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.*;
import java.net.Socket;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class LoginFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(LoginFrame.class);

    private JTextField loginField;
    private JPasswordField passwordField;
    private JButton loginButton;

    // Konstruktor klasy LoginFrame - tworzy GUI logowania
    public LoginFrame() {
        setTitle("GradeBook - Logowanie");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(640, 720);
        setLocationRelativeTo(null);
        initComponents(); // Inicjalizacja komponentów GUI
        setVisible(true);
    }

    // Metoda inicjalizacji komponentów GUI
    private void initComponents() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 60, 0));
        panel.setBorder(new EmptyBorder(0, 20, 0, 20));
        panel.setBackground(Color.WHITE);

        JLabel title = new JLabel("GradeBook");
        title.setFont(new Font("Arial", Font.BOLD, 32));
        title.setPreferredSize(new Dimension(480, 176));
        title.setHorizontalAlignment(SwingConstants.CENTER);
        title.setBorder(new EmptyBorder(128, 0, 16, 0));

        JLabel subtitle = new JLabel("Dostosowany do twoich potrzeb");
        subtitle.setFont(new Font("Arial", Font.PLAIN, 16));
        subtitle.setHorizontalAlignment(SwingConstants.CENTER);
        subtitle.setPreferredSize(new Dimension(480, 48));
        subtitle.setBorder(new EmptyBorder(0, 0, 32, 0));

        JLabel loginLabel = new JLabel("Login:");
        loginLabel.setFont(new Font("Arial", Font.PLAIN, 16));
        loginLabel.setPreferredSize(new Dimension(480, 20));
        loginLabel.setBorder(new EmptyBorder(0, 0, 4, 0));

        loginField = new JTextField();
        loginField.setFont(new Font("Arial", Font.PLAIN, 16));
        loginField.setPreferredSize(new Dimension(480, 32));
        loginField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Color.BLACK),
                BorderFactory.createEmptyBorder(4, 0, 4, 0)
        ));

        JLabel passwordLabel = new JLabel("Hasło:");
        passwordLabel.setFont(new Font("Arial", Font.PLAIN, 16));
        passwordLabel.setPreferredSize(new Dimension(480, 44));
        passwordLabel.setBorder(new EmptyBorder(16, 0, 4, 0));

        passwordField = new JPasswordField();
        passwordField.setFont(new Font("Arial", Font.PLAIN, 16));
        passwordField.setPreferredSize(new Dimension(480, 32));
        passwordField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Color.BLACK),
                BorderFactory.createEmptyBorder(4, 0, 4, 0)
        ));

        JLabel loginButtonLabel = new JLabel("");
        loginButtonLabel.setPreferredSize(new Dimension(480, 32));

        loginButton = new JButton("Zaloguj");
        loginButton.setFont(new Font("Arial", Font.PLAIN, 20));
        loginButton.setPreferredSize(new Dimension(480, 48));
        loginButton.setBackground(Color.BLACK);
        loginButton.setForeground(Color.WHITE);
        loginButton.setBorder(BorderFactory.createLineBorder(Color.BLACK));
        loginButton.addActionListener((ActionEvent e) -> login()); // Obsługa przycisku logowania

        // Efekt wizualny przy najeżdżaniu na przycisk
        loginButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                loginButton.setBackground(Color.WHITE);
                loginButton.setForeground(Color.BLACK);
                loginButton.setBorder(BorderFactory.createLineBorder(Color.BLACK));
            }

            @Override
            public void mouseExited(MouseEvent e) {
                loginButton.setBackground(Color.BLACK);
                loginButton.setForeground(Color.WHITE);
            }
        });

        panel.add(title);
        panel.add(subtitle);
        panel.add(loginLabel);
        panel.add(loginField);
        panel.add(passwordLabel);
        panel.add(passwordField);
        panel.add(loginButtonLabel);
        panel.add(loginButton);

        add(panel);
    }

    // Metoda obsługi logowania - łączy się z serwerem i weryfikuje dane logowania
    private void login() {
        String login = loginField.getText();
        String password = new String(passwordField.getPassword());

        try (
                Socket socket = new Socket("localhost", 12345);
                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
        ) {
            out.writeObject("login");
            out.writeObject(login);
            out.writeObject(password);

            boolean success = (Boolean) in.readObject();
            if (success) {
                logger.info("Użytkownik " + login + " zalogowany pomyślnie.");
                new GradesFrame(login); // Przechodzi do okna ocen po udanym logowaniu
                dispose(); // Zamyka okno logowania
            } else {
                logger.warn("Nieudane logowanie dla użytkownika " + login);
                JOptionPane.showMessageDialog(this, "Niepoprawny login lub hasło.", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IOException | ClassNotFoundException ex) {
            logger.error("Błąd połączenia z serwerem: ", ex);
            JOptionPane.showMessageDialog(this, "Nie udało się połączyć z serwerem.", "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }
}
