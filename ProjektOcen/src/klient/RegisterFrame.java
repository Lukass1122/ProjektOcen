package klient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.*;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class RegisterFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(RegisterFrame.class);

    private Client client;
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JComboBox<String> userTypeComboBox;
    private JComboBox<String> subjectComboBox;
    private JButton registerButton;

    public RegisterFrame(Client client) {
        this.client = client;
        setTitle("GradeBook - Rejestracja");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(640, 720);
        setLocationRelativeTo(null);
        initComponents();
        setVisible(true);
    }

    private void initComponents() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));
        panel.setBackground(Color.WHITE);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Username
        gbc.gridx = 0;
        gbc.gridy = 0;
        panel.add(new JLabel("Login:"), gbc);

        gbc.gridx = 1;
        usernameField = new JTextField();
        panel.add(usernameField, gbc);

        // Password
        gbc.gridx = 0;
        gbc.gridy = 1;
        panel.add(new JLabel("Hasło:"), gbc);

        gbc.gridx = 1;
        passwordField = new JPasswordField();
        panel.add(passwordField, gbc);

        // User Type
        gbc.gridx = 0;
        gbc.gridy = 2;
        panel.add(new JLabel("Typ użytkownika:"), gbc);

        gbc.gridx = 1;
        userTypeComboBox = new JComboBox<>(new String[]{"student", "nauczyciel"});
        panel.add(userTypeComboBox, gbc);

        // Subject (only for teacher)
        gbc.gridx = 0;
        gbc.gridy = 3;
        panel.add(new JLabel("Przedmiot:"), gbc);

        gbc.gridx = 1;
        subjectComboBox = new JComboBox<>();
        populateSubjects();
        subjectComboBox.setEnabled(false); // Disabled by default
        panel.add(subjectComboBox, gbc);

        // Listener to enable subject selection for teacher
        userTypeComboBox.addActionListener((ActionEvent e) -> {
            String selectedType = (String) userTypeComboBox.getSelectedItem();
            if ("nauczyciel".equals(selectedType)) {
                subjectComboBox.setEnabled(true);
            } else {
                subjectComboBox.setEnabled(false);
            }
        });

        // Register Button
        gbc.gridx = 0;
        gbc.gridy = 4;
        gbc.gridwidth = 2;
        registerButton = new JButton("Zarejestruj się");
        registerButton.addActionListener((ActionEvent e) -> register());
        panel.add(registerButton, gbc);

        add(panel);
    }

    private void populateSubjects() {
        try {
            List<String> subjects = client.getSubjects();
            for (String subject : subjects) {
                subjectComboBox.addItem(subject);
            }
        } catch (IOException | ClassNotFoundException e) {
            logger.error("Błąd podczas pobierania przedmiotów: ", e);
            JOptionPane.showMessageDialog(this, "Nie udało się pobrać listy przedmiotów.", "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void register() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String userType = (String) userTypeComboBox.getSelectedItem();
        Integer subjectId = null;

        if ("nauczyciel".equals(userType)) {
            String selectedSubject = (String) subjectComboBox.getSelectedItem();
            try {
                subjectId = client.getSubjectIdByName(selectedSubject);
            } catch (IOException | ClassNotFoundException e) {
                logger.error("Błąd podczas pobierania id przedmiotu: ", e);
                JOptionPane.showMessageDialog(this, "Błąd podczas pobierania id przedmiotu.", "Błąd", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }

        if (username.isEmpty() || password.isEmpty() || ("nauczyciel".equals(userType) && subjectId == null)) {
            JOptionPane.showMessageDialog(this, "Proszę wypełnić wszystkie pola.", "Błąd", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            boolean success = client.registerUser(username, password, userType, subjectId);
            if (success) {
                logger.info("Użytkownik zarejestrowany: " + username + " jako " + userType);
                JOptionPane.showMessageDialog(this, "Rejestracja zakończona sukcesem.", "Sukces", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Rejestracja nieudana. Login może być już zajęty.", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IOException | ClassNotFoundException e) {
            logger.error("Błąd podczas rejestracji: ", e);
            JOptionPane.showMessageDialog(this, "Błąd podczas rejestracji.", "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }
}
