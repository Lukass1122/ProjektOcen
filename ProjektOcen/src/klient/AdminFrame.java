package klient;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.util.List;
import java.util.ArrayList;

public class AdminFrame extends JFrame {
    private Client client;

    public AdminFrame(Client client) {
        this.client = client;

        setTitle("Panel Administratora");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabbedPane = new JTabbedPane();

        tabbedPane.add("Studenci", createStudentTable());
        tabbedPane.add("Nauczyciele", createTeacherTable());

        add(tabbedPane, BorderLayout.CENTER);

        // Dolny pasek z przyciskami
        JButton editPasswordButton = new JButton("Edytuj hasło użytkownika");
        editPasswordButton.addActionListener(e -> openEditPasswordDialog());

        JButton logoutButton = new JButton("Wyloguj się");
        logoutButton.addActionListener(e -> logout());

        JButton deleteUserButton = new JButton("Usuń użytkownika");
        deleteUserButton.addActionListener(e -> openDeleteUserDialog());

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttonPanel.add(editPasswordButton);
        buttonPanel.add(deleteUserButton);
        buttonPanel.add(logoutButton);
        add(buttonPanel, BorderLayout.SOUTH);

        setVisible(true);
    }

    private JScrollPane createStudentTable() {
        String[] columns = {"Login", "Hasło"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);

        try {
            List<String[]> students = client.getStudentUsers();
            for (String[] student : students) {
                model.addRow(student);
            }
        } catch (IOException | ClassNotFoundException e) {
            JOptionPane.showMessageDialog(this, "Błąd podczas pobierania danych o studentach.", "Błąd", JOptionPane.ERROR_MESSAGE);
        }

        JTable table = new JTable(model);
        return new JScrollPane(table);
    }

    private JScrollPane createTeacherTable() {
        String[] columns = {"Login", "Hasło", "Przedmiot"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);

        try {
            List<String[]> teachers = client.getTeacherUsers();
            for (String[] teacher : teachers) {
                model.addRow(teacher); // Każdy wiersz zawiera login, hasło i nazwę przedmiotu
            }
        } catch (IOException | ClassNotFoundException e) {
            JOptionPane.showMessageDialog(this, "Błąd podczas pobierania danych o nauczycielach.", "Błąd", JOptionPane.ERROR_MESSAGE);
        }

        JTable table = new JTable(model);
        return new JScrollPane(table);
    }

    private void openEditPasswordDialog() {
        String selectedTab = ((JTabbedPane) getContentPane().getComponent(0)).getTitleAt(((JTabbedPane) getContentPane().getComponent(0)).getSelectedIndex());

        List<String[]> users = new ArrayList<>();
        try {
            if ("Studenci".equals(selectedTab)) {
                users = client.getStudentUsers(); // Pobierz tylko studentów
            } else if ("Nauczyciele".equals(selectedTab)) {
                users = client.getTeacherUsers(); // Pobierz tylko nauczycieli
            }
        } catch (IOException | ClassNotFoundException e) {
            JOptionPane.showMessageDialog(this, "Błąd podczas pobierania użytkowników.", "Błąd", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Przygotowanie listy użytkowników
        String[] userOptions = users.stream()
                .map(user -> user[0]) // Wybieramy login użytkownika
                .toArray(String[]::new);

        // Wyświetlenie dialogu wyboru użytkownika
        String selectedUser = (String) JOptionPane.showInputDialog(
                this,
                "Wybierz użytkownika do edycji hasła:",
                "Edycja hasła",
                JOptionPane.PLAIN_MESSAGE,
                null,
                userOptions,
                userOptions.length > 0 ? userOptions[0] : null
        );

        if (selectedUser != null) {
            openPasswordEditor(selectedUser);
        }
    }


    private void openPasswordEditor(String username) {
        JTextField passwordField = new JTextField();

        Object[] message = {
                "Nowe hasło dla użytkownika: " + username,
                passwordField
        };

        int option = JOptionPane.showConfirmDialog(
                this,
                message,
                "Edycja hasła",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (option == JOptionPane.OK_OPTION) {
            String newPassword = passwordField.getText().trim();
            if (newPassword.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Hasło nie może być puste.", "Błąd", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try {
                boolean success = client.updateUserPassword(username, newPassword);
                if (success) {
                    JOptionPane.showMessageDialog(this, "Hasło zostało zaktualizowane.", "Sukces", JOptionPane.INFORMATION_MESSAGE);
                    refreshTable(); // Odśwież widok tabeli
                } else {
                    JOptionPane.showMessageDialog(this, "Nie udało się zaktualizować hasła.", "Błąd", JOptionPane.ERROR_MESSAGE);
                }
            } catch (IOException | ClassNotFoundException e) {
                JOptionPane.showMessageDialog(this, "Błąd podczas aktualizacji hasła.", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void refreshTable() {
        String selectedTab = ((JTabbedPane) getContentPane().getComponent(0)).getTitleAt(((JTabbedPane) getContentPane().getComponent(0)).getSelectedIndex());

        if ("Studenci".equals(selectedTab)) {
            JScrollPane studentTable = createStudentTable();
            JTabbedPane tabbedPane = (JTabbedPane) getContentPane().getComponent(0);
            tabbedPane.setComponentAt(0, studentTable); // Odśwież pierwszą zakładkę
        } else if ("Nauczyciele".equals(selectedTab)) {
            JScrollPane teacherTable = createTeacherTable();
            JTabbedPane tabbedPane = (JTabbedPane) getContentPane().getComponent(0);
            tabbedPane.setComponentAt(1, teacherTable); // Odśwież drugą zakładkę
        }
    }

    private void openDeleteUserDialog() {
        String selectedTab = ((JTabbedPane) getContentPane().getComponent(0)).getTitleAt(((JTabbedPane) getContentPane().getComponent(0)).getSelectedIndex());

        List<String[]> users = new ArrayList<>();
        try {
            if ("Studenci".equals(selectedTab)) {
                users = client.getStudentUsers(); // Pobierz tylko studentów
            } else if ("Nauczyciele".equals(selectedTab)) {
                users = client.getTeacherUsers(); // Pobierz tylko nauczycieli
            }
        } catch (IOException | ClassNotFoundException e) {
            JOptionPane.showMessageDialog(this, "Błąd podczas pobierania użytkowników.", "Błąd", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Przygotowanie listy użytkowników
        String[] userOptions = users.stream()
                .map(user -> user[0]) // Wybieramy login użytkownika
                .toArray(String[]::new);

        // Wyświetlenie dialogu wyboru użytkownika
        String selectedUser = (String) JOptionPane.showInputDialog(
                this,
                "Wybierz użytkownika do usunięcia:",
                "Usuwanie użytkownika",
                JOptionPane.PLAIN_MESSAGE,
                null,
                userOptions,
                userOptions.length > 0 ? userOptions[0] : null
        );

        if (selectedUser != null) {
            confirmAndDeleteUser(selectedUser);
        }
    }

    private void confirmAndDeleteUser(String username) {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Czy na pewno chcesz usunąć użytkownika: " + username + "?",
                "Potwierdzenie usunięcia",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            try {
                boolean success = client.deleteUser(username);
                if (success) {
                    JOptionPane.showMessageDialog(this, "Użytkownik został usunięty.", "Sukces", JOptionPane.INFORMATION_MESSAGE);
                    refreshTable(); // Odśwież widok tabeli
                } else {
                    JOptionPane.showMessageDialog(this, "Nie udało się usunąć użytkownika.", "Błąd", JOptionPane.ERROR_MESSAGE);
                }
            } catch (IOException | ClassNotFoundException e) {
                JOptionPane.showMessageDialog(this, "Błąd podczas usuwania użytkownika.", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void logout() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Czy na pewno chcesz się wylogować?",
                "Wylogowanie",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            dispose(); // Zamknięcie bieżącego okna
            new LoginFrame(); // Powrót do ekranu logowania
        }
    }
}