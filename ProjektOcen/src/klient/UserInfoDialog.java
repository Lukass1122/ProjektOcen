package klient;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.IOException;

/**
 * Dialog do wyświetlania i edycji informacji o użytkowniku.
 */
public class UserInfoDialog extends JDialog {
    private static final Logger logger = LogManager.getLogger(UserInfoDialog.class);

    private Client client;
    private String username;
    private boolean editable;

    private JTextField imieField;
    private JTextField nazwiskoField;
    private JTextField miejsceField;
    private JTextField telefonField;
    private JTextField peselField;
    private JTextField albumNrField; // Dodatkowe pole

    public UserInfoDialog(Frame owner, Client client, String username, boolean editable) {
        super(owner, "Informacje o użytkowniku: " + username, true);
        this.client = client;
        this.username = username;
        this.editable = editable;

        setSize(400, 400);
        setLocationRelativeTo(owner);

        initComponents();
        loadUserDetails();
        setVisible(true);
    }

    private void initComponents() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Imię
        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Imię:"), gbc);
        imieField = new JTextField();
        imieField.setEditable(editable);
        gbc.gridx = 1;
        panel.add(imieField, gbc);

        // Nazwisko
        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Nazwisko:"), gbc);
        nazwiskoField = new JTextField();
        nazwiskoField.setEditable(editable);
        gbc.gridx = 1;
        panel.add(nazwiskoField, gbc);

        // Miejsce zam.
        gbc.gridx = 0; gbc.gridy = 2;
        panel.add(new JLabel("Miejsce zam.:"), gbc);
        miejsceField = new JTextField();
        miejsceField.setEditable(editable);
        gbc.gridx = 1;
        panel.add(miejsceField, gbc);

        // Telefon
        gbc.gridx = 0; gbc.gridy = 3;
        panel.add(new JLabel("Telefon:"), gbc);
        telefonField = new JTextField();
        telefonField.setEditable(editable);
        gbc.gridx = 1;
        panel.add(telefonField, gbc);

        // Pesel
        gbc.gridx = 0; gbc.gridy = 4;
        panel.add(new JLabel("PESEL:"), gbc);
        peselField = new JTextField();
        peselField.setEditable(editable);
        gbc.gridx = 1;
        panel.add(peselField, gbc);

        // Album Nr (tylko do wyświetlenia)
        gbc.gridx = 0; gbc.gridy = 5;
        panel.add(new JLabel("Numer Albumu:"), gbc);
        albumNrField = new JTextField();
        albumNrField.setEditable(false); // Nieedytowalne
        gbc.gridx = 1;
        panel.add(albumNrField, gbc);

        // Przycisk Zapisz (tylko jeśli editable)
        if (editable) {
            gbc.gridx = 0; gbc.gridy = 6; gbc.gridwidth = 2;
            JButton saveBtn = new JButton("Zapisz");
            saveBtn.addActionListener(this::onSave);
            panel.add(saveBtn, gbc);
        }

        add(panel);
    }

    private void loadUserDetails() {
        try {
            Object[] details = client.getUserDetails(username);
            if (details != null && details.length >= 6) {
                imieField.setText((String) details[0]);
                nazwiskoField.setText((String) details[1]);
                miejsceField.setText((String) details[2]);
                telefonField.setText((String) details[3]);
                peselField.setText((String) details[4]);
                albumNrField.setText((String) details[5]);
            } else {
                JOptionPane.showMessageDialog(this, "Nie znaleziono danych użytkownika.", "Błąd", JOptionPane.ERROR_MESSAGE);
                dispose();
            }
        } catch (IOException | ClassNotFoundException e) {
            logger.error("Błąd podczas pobierania danych użytkownika:", e);
            JOptionPane.showMessageDialog(this, "Błąd podczas pobierania danych użytkownika.", "Błąd", JOptionPane.ERROR_MESSAGE);
            dispose();
        }
    }

    private void onSave(ActionEvent e) {
        String imie = imieField.getText().trim();
        String nazwisko = nazwiskoField.getText().trim();
        String miejsce = miejsceField.getText().trim();
        String telefon = telefonField.getText().trim();
        String pesel = peselField.getText().trim();

        if (imie.isEmpty() || nazwisko.isEmpty() || pesel.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Imię, nazwisko i PESEL nie mogą być puste.",
                    "Błąd", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            boolean success = client.updateUserDetails(username, imie, nazwisko, miejsce, telefon, pesel);
            if (success) {
                JOptionPane.showMessageDialog(this,
                        "Dane zostały zaktualizowane.",
                        "Sukces", JOptionPane.INFORMATION_MESSAGE);
                dispose();
            } else {
                JOptionPane.showMessageDialog(this,
                        "Nie udało się zaktualizować danych.",
                        "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        } catch (IOException | ClassNotFoundException ex) {
            logger.error("Błąd podczas aktualizacji danych użytkownika:", ex);
            JOptionPane.showMessageDialog(this,
                    "Błąd podczas aktualizacji danych: " + ex.getMessage(),
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }
}