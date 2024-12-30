package klient;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Formularz rejestracji z polami:
 *  login, password, userType,
 *  imie, nazwisko, miejsce, telefon, pesel,
 *  subject (dla nauczyciela).
 */
public class RegisterFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(RegisterFrame.class);

    private Client client;

    private JTextField usernameField;
    private JPasswordField passwordField;
    private JComboBox<String> userTypeCombo;
    private JComboBox<String> subjectCombo;

    private JTextField imieField;
    private JTextField nazwiskoField;
    private JTextField miejsceField;
    private JTextField telefonField;
    private JTextField peselField;

    public RegisterFrame(Client client) {
        this.client = client;
        setTitle("GradeBook - Rejestracja");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(520, 640);
        setLocationRelativeTo(null);

        initComponents();
        populateSubjects(); // pobieramy listę przedmiotów
        setVisible(true);
    }

    private void initComponents() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.setBackground(Color.WHITE);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // 1) Login
        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Login:"), gbc);
        usernameField = new JTextField();
        gbc.gridx = 1;
        panel.add(usernameField, gbc);

        // 2) Hasło
        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Hasło:"), gbc);
        passwordField = new JPasswordField();
        gbc.gridx = 1;
        panel.add(passwordField, gbc);

        // 3) Typ usera
        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Typ użytkownika:"), gbc);
        userTypeCombo = new JComboBox<>(new String[]{"student", "nauczyciel"});
        gbc.gridx = 1;
        panel.add(userTypeCombo, gbc);

        // 4) Imię
        gbc.gridx = 0; gbc.gridy = 3;
        panel.add(new JLabel("Imię:"), gbc);
        imieField = new JTextField();
        gbc.gridx = 1;
        panel.add(imieField, gbc);

        // 5) Nazwisko
        gbc.gridx = 0; gbc.gridy = 4;
        panel.add(new JLabel("Nazwisko:"), gbc);
        nazwiskoField = new JTextField();
        gbc.gridx = 1;
        panel.add(nazwiskoField, gbc);

        // 6) Miejsce zam.
        gbc.gridx = 0; gbc.gridy = 5;
        panel.add(new JLabel("Miejsce zam.:"), gbc);
        miejsceField = new JTextField();
        gbc.gridx = 1;
        panel.add(miejsceField, gbc);

        // 7) Telefon
        gbc.gridx = 0; gbc.gridy = 6;
        panel.add(new JLabel("Telefon:"), gbc);
        telefonField = new JTextField();
        gbc.gridx = 1;
        panel.add(telefonField, gbc);

        // 8) Pesel
        gbc.gridx = 0; gbc.gridy = 7;
        panel.add(new JLabel("PESEL:"), gbc);
        peselField = new JTextField();
        gbc.gridx = 1;
        panel.add(peselField, gbc);

        // Przedmiot (dla nauczyciela)
        gbc.gridx = 0; gbc.gridy = 8;
        panel.add(new JLabel("Przedmiot (jeśli nauczyciel):"), gbc);
        subjectCombo = new JComboBox<>();
        subjectCombo.setEnabled(true);
        gbc.gridx = 1;
        panel.add(subjectCombo, gbc);

        // Gdy userType = "student", subjectCombo jest ignorowany
        userTypeCombo.addActionListener(e -> {
            String sel = (String) userTypeCombo.getSelectedItem();
            if ("nauczyciel".equals(sel)) {
                subjectCombo.setEnabled(true);
            } else {
                subjectCombo.setEnabled(false);
            }
        });

        // Przycisk "Zarejestruj"
        gbc.gridx = 0; gbc.gridy = 9; gbc.gridwidth = 2;
        JButton registerBtn = new JButton("Zarejestruj");
        registerBtn.addActionListener(this::onRegister);
        panel.add(registerBtn, gbc);

        add(panel);
    }

    // Pobieramy listę przedmiotów z serwera
    private void populateSubjects() {
        try {
            List<String> subjects = client.getSubjects();
            if (subjects != null) {
                for (String s : subjects) {
                    subjectCombo.addItem(s);
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            logger.error("Błąd pobierania listy przedmiotów:", e);
            JOptionPane.showMessageDialog(this,
                    "Nie udało się pobrać listy przedmiotów.",
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onRegister(ActionEvent e) {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String userType = (String) userTypeCombo.getSelectedItem();

        String imie      = imieField.getText().trim();
        String nazwisko  = nazwiskoField.getText().trim();
        String miejsce   = miejsceField.getText().trim();
        String telefon   = telefonField.getText().trim();
        String pesel     = peselField.getText().trim();

        Integer subjId = null;
        if ("nauczyciel".equals(userType)) {
            String selSubj = (String) subjectCombo.getSelectedItem();
            if (selSubj != null) {
                try {
                    subjId = client.getSubjectIdByName(selSubj);
                } catch (Exception ex2) {
                    logger.error("Błąd getSubjectIdByName:", ex2);
                }
            }
        }

        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Login i hasło nie mogą być puste.",
                    "Błąd", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            boolean success = client.registerUser(
                    username,
                    password,
                    userType,
                    imie,
                    nazwisko,
                    miejsce,
                    telefon,
                    pesel,
                    subjId
            );
            if (success) {
                JOptionPane.showMessageDialog(this,
                        "Rejestracja zakończona sukcesem!",
                        "Info", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Nie udało się zarejestrować (login może być zajęty).",
                        "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IOException | ClassNotFoundException ex) {
            logger.error("Błąd rejestracji:", ex);
            JOptionPane.showMessageDialog(this,
                    "Błąd podczas rejestracji: " + ex.getMessage(),
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }
}
