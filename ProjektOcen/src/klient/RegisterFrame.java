package klient;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.util.List;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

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
        populateSubjects(); // Pobranie listy przedmiotów
        setVisible(true);
    }

    private void initComponents() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        panel.setBackground(Color.WHITE);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Pola formularza
        addField(panel, "Login:", gbc, 0, usernameField = new JTextField());
        addField(panel, "Hasło:", gbc, 1, passwordField = new JPasswordField());
        addComboBox(panel, "Typ użytkownika:", gbc, 2, userTypeCombo = new JComboBox<>(new String[]{"student", "nauczyciel"}));
        addField(panel, "Imię:", gbc, 3, imieField = new JTextField());
        addField(panel, "Nazwisko:", gbc, 4, nazwiskoField = new JTextField());
        addField(panel, "Miejsce zam.:", gbc, 5, miejsceField = new JTextField());
        addField(panel, "Telefon:", gbc, 6, telefonField = new JTextField());
        addField(panel, "PESEL:", gbc, 7, peselField = new JTextField());
        addComboBox(panel, "Przedmiot (jeśli nauczyciel):", gbc, 8, subjectCombo = new JComboBox<>());

        subjectCombo.setEnabled(false);
        userTypeCombo.addActionListener(e -> {
            subjectCombo.setEnabled("nauczyciel".equals(userTypeCombo.getSelectedItem()));
        });

        JButton registerBtn = new JButton("Zarejestruj");
        registerBtn.addActionListener(this::onRegister);
        gbc.gridx = 0; gbc.gridy = 9; gbc.gridwidth = 2;
        panel.add(registerBtn, gbc);

        add(panel);
    }

    private void addField(JPanel panel, String label, GridBagConstraints gbc, int row, JTextField field) {
        gbc.gridx = 0; gbc.gridy = row;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        panel.add(field, gbc);
    }

    private void addComboBox(JPanel panel, String label, GridBagConstraints gbc, int row, JComboBox<String> comboBox) {
        gbc.gridx = 0; gbc.gridy = row;
        panel.add(new JLabel(label), gbc);
        gbc.gridx = 1;
        panel.add(comboBox, gbc);
    }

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
            JOptionPane.showMessageDialog(this, "Nie udało się pobrać listy przedmiotów.", "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onRegister(ActionEvent e) {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());
        String userType = (String) userTypeCombo.getSelectedItem();

        String imie = imieField.getText().trim();
        String nazwisko = nazwiskoField.getText().trim();
        String miejsce = miejsceField.getText().trim();
        String telefon = telefonField.getText().trim();
        String pesel = peselField.getText().trim();

        if (!validateInputs(username, password, imie, nazwisko, telefon, pesel)) {
            return;
        }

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
                JOptionPane.showMessageDialog(this, "Rejestracja zakończona sukcesem!", "Info", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this, "Nie udało się zarejestrować (login może być zajęty).", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IOException | ClassNotFoundException ex) {
            logger.error("Błąd rejestracji:", ex);
            JOptionPane.showMessageDialog(this, "Błąd podczas rejestracji: " + ex.getMessage(), "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean validateInputs(String username, String password, String imie, String nazwisko, String telefon, String pesel) {
        if (username.isEmpty() || password.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Login i hasło nie mogą być puste.", "Błąd", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        if (!Pattern.matches("\\d{9}", telefon)) {
            JOptionPane.showMessageDialog(this, "Numer telefonu musi zawierać 9 cyfr.", "Błąd", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        if (!Pattern.matches("\\d{11}", pesel)) {
            JOptionPane.showMessageDialog(this, "PESEL musi zawierać 11 cyfr.", "Błąd", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        if (imie.isEmpty() || nazwisko.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Imię i nazwisko nie mogą być puste.", "Błąd", JOptionPane.ERROR_MESSAGE);
            return false;
        }
        return true;
    }
}
