package klient;

import javax.swing.*;
import java.awt.event.ActionEvent;
import java.io.*;
import java.net.Socket;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class LoginFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(LoginFrame.class);

    private JTextField loginField;
    private JPasswordField passwordField;
    private JButton loginButton;

    public LoginFrame() {
        setTitle("Logowanie");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(300, 150);
        setLocationRelativeTo(null);
        initComponents();
        setVisible(true);
    }

    private void initComponents() {
        loginField = new JTextField(15);
        passwordField = new JPasswordField(15);
        loginButton = new JButton("Zaloguj");

        loginButton.addActionListener((ActionEvent e) -> login());

        JPanel panel = new JPanel();
        panel.add(new JLabel("Login:"));
        panel.add(loginField);
        panel.add(new JLabel("Hasło:"));
        panel.add(passwordField);
        panel.add(loginButton);

        add(panel);
    }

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
                new GradesFrame(login);
                dispose();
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
