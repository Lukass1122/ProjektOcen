package klient;

import common.AuthenticationResponse;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.IOException;

/**
 * LoginFrame - logowanie użytkownika, przejście do AdminFrame / TeacherFrame / GradesFrame
 */
public class LoginFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(LoginFrame.class);

    private JTextField loginField;
    private JPasswordField passField;

    public LoginFrame() {
        setTitle("GradeBook - Logowanie");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 250);
        setLocationRelativeTo(null);

        initComponents();
        setVisible(true);
    }

    private void initComponents() {
        JPanel panel = new JPanel(new GridLayout(3, 2, 10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JLabel userLabel = new JLabel("Login:");
        JLabel passLabel = new JLabel("Hasło:");

        loginField = new JTextField();
        passField = new JPasswordField();

        JButton loginButton = new JButton("Zaloguj");
        loginButton.addActionListener(this::onLogin);

        JButton registerButton = new JButton("Rejestracja");
        registerButton.addActionListener(e -> openRegisterFrame());

        panel.add(userLabel);
        panel.add(loginField);
        panel.add(passLabel);
        panel.add(passField);
        panel.add(loginButton);
        panel.add(registerButton);

        add(panel);
    }

    private void onLogin(ActionEvent e) {
        String login = loginField.getText().trim();
        String password = new String(passField.getPassword());

        if (login.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Wpisz login i hasło!", "Błąd", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            Client client = new Client("localhost", 12345);
            AuthenticationResponse resp = client.login(login, password);
            if (resp.isSuccess()) {
                String userType = resp.getUserType();
                int userId = resp.getUserId();
                Integer subjectId = resp.getSubjectId();
                switch(userType) {
                    case "admin":
                        new AdminFrame(client);
                        dispose();
                        break;
                    case "nauczyciel":
                        String subjName = null;
                        if (subjectId != null) {
                            subjName = client.getSubjectName(subjectId);
                        }
                        new TeacherFrame(client, login, userId, subjectId, subjName);
                        dispose();
                        break;
                    case "student":
                        new GradesFrame(client, login, userId, subjectId);
                        dispose();
                        break;
                    default:
                        JOptionPane.showMessageDialog(this, "Nieznany typ usera: " + userType, "Błąd", JOptionPane.ERROR_MESSAGE);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Niepoprawny login lub hasło", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IOException ex) {
            logger.error("Błąd połączenia z serwerem:", ex);
            JOptionPane.showMessageDialog(this,
                    "Błąd połączenia z serwerem: " + ex.getMessage(),
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        } catch (ClassNotFoundException ex) {
            logger.error("Błąd odczytu obiektu:", ex);
            JOptionPane.showMessageDialog(this,
                    "Błąd odczytu danych z serwera.",
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void openRegisterFrame() {
        try {
            Client c = new Client("localhost", 12345);
            new RegisterFrame(c);
        } catch (IOException ex) {
            logger.error("Błąd w rejestracji:", ex);
            JOptionPane.showMessageDialog(this,
                    "Nie udało się połączyć z serwerem przy rejestracji.",
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }
}
