package klient;

import common.AuthenticationResponse;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.net.Socket;

public class LoginFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(LoginFrame.class);

    private JTextField loginField;
    private JPasswordField passwordField;
    private JButton loginButton;
    private JButton registerButton;

    public LoginFrame() {
        setTitle("GradeBook - Logowanie");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(640, 720);
        setLocationRelativeTo(null);
        initComponents();
        setVisible(true);
    }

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

        // Label spacer for login button (optional)
        JLabel loginButtonLabel = new JLabel("");
        loginButtonLabel.setPreferredSize(new Dimension(480, 32));

        loginButton = new JButton("Zaloguj");
        loginButton.setFont(new Font("Arial", Font.PLAIN, 20));
        loginButton.setPreferredSize(new Dimension(480, 48));
        loginButton.setBackground(Color.BLACK);
        loginButton.setForeground(Color.WHITE);
        loginButton.setBorder(BorderFactory.createLineBorder(Color.BLACK));
        loginButton.addActionListener((ActionEvent e) -> login());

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

        registerButton = new JButton("Rejestracja");
        registerButton.setFont(new Font("Arial", Font.PLAIN, 16));
        registerButton.setPreferredSize(new Dimension(480, 32));
        registerButton.setBackground(Color.GRAY);
        registerButton.setForeground(Color.WHITE);
        registerButton.setBorder(BorderFactory.createLineBorder(Color.BLACK));
        registerButton.addActionListener((ActionEvent e) -> openRegisterFrame());

        panel.add(title);
        panel.add(subtitle);
        panel.add(loginLabel);
        panel.add(loginField);
        panel.add(passwordLabel);
        panel.add(passwordField);
        panel.add(loginButtonLabel);
        panel.add(loginButton);
        panel.add(registerButton);

        add(panel);
    }

    private void login() {
        String login = loginField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (login.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Wpisz login i hasło!", "Błąd", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            Client client = new Client("localhost", 12345);
            AuthenticationResponse resp = client.login(login, password);
            if (resp.isSuccess()) {
                logger.info("Użytkownik " + login + " zalogowany pomyślnie.");
                String userType = resp.getUserType();
                int userId = resp.getUserId();
                Integer subjId = resp.getSubjectId();
                switch (userType) {
                    case "admin":
                        new AdminFrame(client);
                        dispose();
                        break;
                    case "nauczyciel":
                        String subjName = (subjId != null) ? client.getSubjectName(subjId) : null;
                        new TeacherFrame(client, login, userId, subjId, subjName);
                        dispose();
                        break;
                    case "student":
                        new GradesFrame(client, login, userId, subjId);
                        dispose();
                        break;
                    default:
                        JOptionPane.showMessageDialog(this, "Nieznany typ użytkownika: " + userType,
                                "Błąd", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Niepoprawny login lub hasło", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IOException | ClassNotFoundException ex) {
            logger.error("Błąd połączenia z serwerem:", ex);
            JOptionPane.showMessageDialog(this, "Nie udało się połączyć z serwerem.", "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openRegisterFrame() {
        try {
            Client c = new Client("localhost", 12345);
            new RegisterFrame(c);
        } catch (IOException ex) {
            logger.error("Błąd podczas otwierania rejestracji:", ex);
            JOptionPane.showMessageDialog(this,
                    "Nie udało się połączyć z serwerem przy rejestracji.",
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }
}
