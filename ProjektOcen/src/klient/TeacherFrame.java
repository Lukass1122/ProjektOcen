package klient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.util.Arrays;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class TeacherFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(TeacherFrame.class);

    private Client client;
    private String username;
    private int teacherId;
    private Integer subjectId;
    private String subjectName;

    private JTable gradesTable;
    private DefaultTableModel tableModel;
    private JButton addGradeButton;
    private JButton editGradeButton;
    private JButton deleteGradeButton;
    private JButton logoutButton;

    public TeacherFrame(Client client, String username, int teacherId, Integer subjectId, String subjectName) {
        this.client = client;
        this.username = username;
        this.teacherId = teacherId;
        this.subjectId = subjectId;
        this.subjectName = subjectName;

        setTitle("Panel Nauczyciela - " + username + " (" + subjectName + ")");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 600);
        setLocationRelativeTo(null);
        initComponents();
        loadGrades();
        setVisible(true);
    }

    private void initComponents() {
        // Nagłówek z nazwą przedmiotu
        JPanel headerPanel = new JPanel(new BorderLayout());
        JLabel subjectLabel = new JLabel(subjectName, SwingConstants.CENTER);
        subjectLabel.setFont(new Font("Arial", Font.BOLD, 24));
        subjectLabel.setBorder(new EmptyBorder(10, 0, 10, 0));
        headerPanel.add(subjectLabel, BorderLayout.CENTER);

        add(headerPanel, BorderLayout.NORTH);

        // Tabela z ocenami
        tableModel = new DefaultTableModel();
        tableModel.addColumn("Student");
        tableModel.addColumn("Oceny");
        gradesTable = new JTable(tableModel);

        // Konfiguracja tabeli dla wyboru pojedynczych komórek
        gradesTable.setCellSelectionEnabled(true);
        gradesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane scrollPane = new JScrollPane(gradesTable);
        add(scrollPane, BorderLayout.CENTER);

        // Panel z przyciskami
        JPanel buttonPanel = new JPanel();
        addGradeButton = new JButton("Dodaj Ocenę");
        editGradeButton = new JButton("Edytuj Ocenę");
        deleteGradeButton = new JButton("Usuń Ocenę");
        logoutButton = new JButton("Wyloguj się");

        addGradeButton.addActionListener(e -> addGrade());
        editGradeButton.addActionListener(e -> openEditGradeDialog());
        deleteGradeButton.addActionListener(e -> deleteGrade());
        logoutButton.addActionListener(e -> logout());

        buttonPanel.add(addGradeButton);
        buttonPanel.add(editGradeButton);
        buttonPanel.add(deleteGradeButton);
        buttonPanel.add(logoutButton);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void loadGrades() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            private Object[][] data;
            private String errorMessage = null;

            @Override
            protected Void doInBackground() {
                try {
                    data = client.getTeacherGrades(teacherId, subjectId);
                } catch (SocketTimeoutException ex) {
                    logger.error("Timeout podczas pobierania ocen: ", ex);
                    errorMessage = "Przekroczono czas oczekiwania na odpowiedź od serwera.";
                } catch (IOException ex) {
                    logger.error("Błąd połączenia z serwerem: ", ex);
                    errorMessage = "Nie udało się połączyć z serwerem.";
                } catch (ClassNotFoundException ex) {
                    logger.error("Błąd podczas odczytu danych z serwera: ", ex);
                    errorMessage = "Błąd podczas komunikacji z serwerem.";
                }
                return null;
            }

            @Override
            protected void done() {
                if (errorMessage != null) {
                    JOptionPane.showMessageDialog(TeacherFrame.this, errorMessage, "Błąd", JOptionPane.ERROR_MESSAGE);
                } else if (data != null) {
                    tableModel.setRowCount(0);
                    if (data.length == 0) {
                        logger.warn("Brak ocen do wyświetlenia dla przedmiotu: " + subjectName);
                        JOptionPane.showMessageDialog(TeacherFrame.this, "Nie ma ocen do wyświetlenia.", "Informacja", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        logger.info("Oceny do wyświetlenia: " + Arrays.deepToString(data));
                        for (Object[] row : data) {
                            tableModel.addRow(row);
                        }
                    }
                }
            }
        };

        worker.execute();
    }

    private void addGrade() {
        int selectedRow = gradesTable.getSelectedRow();
        int selectedColumn = gradesTable.getSelectedColumn();

        // Sprawdzenie, czy wybrano komórkę w kolumnie ocen
        if (selectedRow >= 0 && selectedColumn == 1) {
            String studentLogin = (String) tableModel.getValueAt(selectedRow, 0); // Login studenta
            JTextField gradeField = new JTextField();

            Object[] message = {
                    "Login Studenta: " + studentLogin,
                    "Ocena (1-6):", gradeField
            };

            int option = JOptionPane.showConfirmDialog(this, message, "Dodaj Ocenę", JOptionPane.OK_CANCEL_OPTION);
            if (option == JOptionPane.OK_OPTION) {
                String gradeStr = gradeField.getText().trim();

                // Walidacja oceny
                if (gradeStr.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Proszę wprowadzić ocenę.", "Błąd", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                try {
                    double grade = Double.parseDouble(gradeStr.replace(",", ".")); // Zamiana przecinka na kropkę
                    if (grade < 1.0 || grade > 6.0) {
                        JOptionPane.showMessageDialog(this, "Ocena musi być w zakresie od 1 do 6.", "Błąd", JOptionPane.ERROR_MESSAGE);
                        return;
                    }

                    // Wywołanie metody dodawania oceny
                    boolean success = client.addGrade(studentLogin, subjectId, grade);
                    if (success) {
                        logger.info("Dodano ocenę " + grade + " dla " + studentLogin + " z przedmiotu " + subjectName);
                        loadGrades(); // Odświeżenie tabeli ocen
                        JOptionPane.showMessageDialog(this, "Ocena została dodana.", "Sukces", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        JOptionPane.showMessageDialog(this, "Nie udało się dodać oceny. Upewnij się, że student istnieje i ma mniej niż 5 ocen z tego przedmiotu.", "Błąd", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(this, "Niepoprawna ocena. Użyj liczby od 1 do 6.", "Błąd", JOptionPane.ERROR_MESSAGE);
                } catch (IOException | ClassNotFoundException e) {
                    logger.error("Błąd podczas dodawania oceny: ", e);
                    JOptionPane.showMessageDialog(this, "Błąd podczas dodawania oceny.", "Błąd", JOptionPane.ERROR_MESSAGE);
                }
            }
        } else {
            JOptionPane.showMessageDialog(this, "Proszę wybrać komórkę z ocenami do dodania oceny.", "Informacja", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void openEditGradeDialog() {
        int selectedRow = gradesTable.getSelectedRow();
        int selectedColumn = gradesTable.getSelectedColumn();

        if (selectedRow >= 0 && selectedColumn == 1) { // Kolumna 1 to oceny
            String student = (String) tableModel.getValueAt(selectedRow, 0);
            String grades = (String) tableModel.getValueAt(selectedRow, selectedColumn);

            // Wybór oceny do edycji
            String[] gradeArray = grades.replace("[", "").replace("]", "").split(", ");
            String selectedGrade = (String) JOptionPane.showInputDialog(
                    this,
                    "Wybierz ocenę do edycji:",
                    "Edycja oceny",
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    gradeArray,
                    gradeArray[0]
            );

            if (selectedGrade != null) {
                openGradeDescriptionDialog(student, selectedGrade);
            }
        } else {
            JOptionPane.showMessageDialog(this, "Proszę wybrać komórkę z ocenami do edycji.", "Informacja", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void openGradeDescriptionDialog(String student, String selectedGrade) {
        String currentDescription = "";
        try {
            currentDescription = client.getGradeDescription(student, selectedGrade);
        } catch (IOException | ClassNotFoundException e) {
            JOptionPane.showMessageDialog(this, "Błąd podczas pobierania opisu oceny.", "Błąd", JOptionPane.ERROR_MESSAGE);
            return;
        }

        JTextField gradeField = new JTextField(selectedGrade); // Pole do edycji oceny
        JTextField descriptionField = new JTextField(currentDescription); // Pole do edycji opisu

        Object[] message = {
                "Student: " + student,
                "Ocena (zmień wartość):",
                gradeField,
                "Opis oceny:",
                descriptionField
        };

        int option = JOptionPane.showConfirmDialog(
                this,
                message,
                "Edytuj ocenę i opis",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (option == JOptionPane.OK_OPTION) {
            String newGrade = gradeField.getText().trim();
            String newDescription = descriptionField.getText().trim();

            // Walidacja oceny
            if (newGrade.isEmpty() || !newGrade.matches("[1-6]")) {
                JOptionPane.showMessageDialog(this, "Ocena musi być liczbą od 1 do 6.", "Błąd", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (newDescription.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Opis nie może być pusty.", "Błąd", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try {
                boolean success = client.editGradeAndDescription(student, selectedGrade, newGrade, newDescription);
                if (success) {
                    JOptionPane.showMessageDialog(this, "Ocena i opis zostały zaktualizowane.", "Sukces", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, "Nie udało się zaktualizować oceny i opisu.", "Błąd", JOptionPane.ERROR_MESSAGE);
                }
            } catch (IOException | ClassNotFoundException e) {
                JOptionPane.showMessageDialog(this, "Błąd podczas aktualizacji oceny i opisu.", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void deleteGrade() {
        int selectedRow = gradesTable.getSelectedRow();
        int selectedColumn = gradesTable.getSelectedColumn();

        if (selectedRow >= 0 && selectedColumn == 1) { // Kolumna 1 to oceny
            String student = (String) tableModel.getValueAt(selectedRow, 0);
            String grades = (String) tableModel.getValueAt(selectedRow, selectedColumn);

            // Pytanie użytkownika o wybór oceny do usunięcia
            String[] gradeArray = grades.replace("[", "").replace("]", "").split(", ");
            String selectedGrade = (String) JOptionPane.showInputDialog(
                    this,
                    "Wybierz ocenę do usunięcia:",
                    "Usuń Ocenę",
                    JOptionPane.PLAIN_MESSAGE,
                    null,
                    gradeArray,
                    gradeArray[0]
            );

            if (selectedGrade != null) {
                try {
                    double gradeToDelete = Double.parseDouble(selectedGrade);
                    boolean success = client.deleteSpecificGrade(student, subjectId, gradeToDelete);
                    if (success) {
                        logger.info("Usunięto ocenę " + gradeToDelete + " dla " + student);
                        loadGrades();
                        JOptionPane.showMessageDialog(this, "Ocena została usunięta.", "Sukces", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        logger.warn("Nie udało się usunąć oceny.");
                        JOptionPane.showMessageDialog(this, "Nie udało się usunąć oceny.", "Błąd", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (IOException | ClassNotFoundException e) {
                    logger.error("Błąd podczas usuwania oceny: ", e);
                    JOptionPane.showMessageDialog(this, "Błąd podczas usuwania oceny.", "Błąd", JOptionPane.ERROR_MESSAGE);
                }
            }
        } else {
            JOptionPane.showMessageDialog(this, "Proszę wybrać komórkę z ocenami do usunięcia.", "Informacja", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void logout() {
        logger.info("Wylogowywanie użytkownika: " + username);
        try {
            client.close();
        } catch (IOException e) {
            logger.error("Błąd podczas zamykania połączenia z serwerem: ", e);
        }
        dispose();
        new LoginFrame();
    }
}
