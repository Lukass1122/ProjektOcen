package klient;

import common.AuthenticationResponse;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.*;
import java.net.SocketTimeoutException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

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
                BorderFactory.createMatteBorder(0,0,1,0, Color.BLACK),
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
                BorderFactory.createMatteBorder(0,0,1,0, Color.BLACK),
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
        loginButton.addActionListener((ActionEvent e) -> login());

        registerButton = new JButton("Zarejestruj się");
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
        String login = loginField.getText();
        String password = new String(passwordField.getPassword());

        if (login.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Proszę wprowadzić login i hasło.", "Błąd", JOptionPane.ERROR_MESSAGE);
            return;
        }

        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            private AuthenticationResponse response;
            private int userId;
            private Integer subjectId;
            private String subjectName;
            private String errorMessage = null;

            @Override
            protected Void doInBackground() {
                Client client = null;
                try {
                    client = new Client("localhost", 12345);
                    response = client.login(login, password);
                    if (response.isSuccess()) {
                        userId = client.getUserId();
                        subjectId = client.getSubjectId();
                        if ("nauczyciel".equals(response.getUserType())) {
                            if (subjectId == null) {
                                errorMessage = "Brak przypisanego przedmiotu nauczycielowi.";
                            } else {
                                subjectName = client.getSubjectName(subjectId);
                                if (subjectName == null) {
                                    errorMessage = "Nie znaleziono nazwy przedmiotu dla nauczyciela.";
                                }
                            }
                        }
                    } else {
                        errorMessage = "Niepoprawny login lub hasło.";
                    }
                } catch (SocketTimeoutException ex) {
                    logger.error("Timeout podczas logowania: ", ex);
                    errorMessage = "Przekroczono czas oczekiwania na odpowiedź od serwera.";
                } catch (IOException ex) {
                    logger.error("Błąd połączenia z serwerem: ", ex);
                    errorMessage = "Nie udało się połączyć z serwerem.";
                } catch (ClassNotFoundException ex) {
                    logger.error("Błąd podczas odczytu danych z serwera: ", ex);
                    errorMessage = "Błąd podczas komunikacji z serwerem.";
                } finally {
                    if (client != null) {
                        try {
                            client.close();
                        } catch (IOException ex) {
                            logger.error("Błąd podczas zamykania klienta: ", ex);
                        }
                    }
                }
                return null;
            }

            @Override
            protected void done() {
                if (errorMessage != null) {
                    JOptionPane.showMessageDialog(LoginFrame.this, errorMessage, "Błąd", JOptionPane.ERROR_MESSAGE);
                } else if (response != null && response.isSuccess()) {
                    logger.info("Użytkownik " + login + " zalogowany pomyślnie jako " + response.getUserType());
                    if ("admin".equals(response.getUserType())) {
                        try {
                            Client client = new Client("localhost", 12345);
                            new AdminFrame(client); // Przejście do widoku administratora
                            dispose();
                        } catch (IOException ex) {
                            logger.error("Błąd połączenia z serwerem podczas tworzenia AdminFrame: ", ex);
                            JOptionPane.showMessageDialog(LoginFrame.this, "Nie udało się połączyć z serwerem.", "Błąd", JOptionPane.ERROR_MESSAGE);
                        }
                    } else if ("student".equals(response.getUserType())) {
                        new GradesFrame(login);
                        dispose();
                    } else if ("nauczyciel".equals(response.getUserType())) {
                        if (subjectId == null || subjectName == null) {
                            JOptionPane.showMessageDialog(LoginFrame.this, "Brak przypisanego przedmiotu lub jego nazwy.", "Błąd", JOptionPane.ERROR_MESSAGE);
                        } else {
                            try {
                                Client client = new Client("localhost", 12345);
                                new TeacherFrame(client, login, userId, subjectId, subjectName);
                                dispose();
                            } catch (IOException ex) {
                                logger.error("Błąd połączenia z serwerem podczas tworzenia TeacherFrame: ", ex);
                                JOptionPane.showMessageDialog(LoginFrame.this, "Nie udało się połączyć z serwerem.", "Błąd", JOptionPane.ERROR_MESSAGE);
                            }
                        }
                    }
                } else {
                    JOptionPane.showMessageDialog(LoginFrame.this, "Niepoprawny login lub hasło.", "Błąd", JOptionPane.ERROR_MESSAGE);
                }
            }
        };

        worker.execute();
    }

    private void openRegisterFrame() {
        try {
            Client client = new Client("localhost", 12345);
            new RegisterFrame(client);
        } catch (IOException ex) {
            logger.error("Błąd połączenia z serwerem podczas rejestracji: ", ex);
            JOptionPane.showMessageDialog(this, "Nie udało się połączyć z serwerem.", "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }
}
