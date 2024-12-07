package klient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.util.Arrays;
import java.net.SocketTimeoutException;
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
        JScrollPane scrollPane = new JScrollPane(gradesTable);
        add(scrollPane, BorderLayout.CENTER);

        // Panel z przyciskami
        JPanel buttonPanel = new JPanel();
        addGradeButton = new JButton("Dodaj Ocenę");
        editGradeButton = new JButton("Edytuj Ocenę");
        deleteGradeButton = new JButton("Usuń Ocenę");
        logoutButton = new JButton("Wyloguj się");

        addGradeButton.addActionListener(e -> addGrade());
        editGradeButton.addActionListener(e -> editGrade());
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

    private void addGrade() {
        JTextField studentField = new JTextField();
        JTextField gradeField = new JTextField();

        Object[] message = {
                "Login Studenta:", studentField,
                "Ocena (1-6):", gradeField
        };

        int option = JOptionPane.showConfirmDialog(this, message, "Dodaj Ocenę", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            String studentLogin = studentField.getText().trim();
            String gradeStr = gradeField.getText().trim();

            if (studentLogin.isEmpty() || gradeStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Proszę wprowadzić login studenta i ocenę.", "Błąd", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try {
                double grade = Double.parseDouble(gradeStr);
                if (grade < 1.0 || grade > 6.0) {
                    JOptionPane.showMessageDialog(this, "Ocena musi być w zakresie od 1 do 6.", "Błąd", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                boolean success = client.addGrade(studentLogin, subjectId, grade);
                if (success) {
                    logger.info("Dodano ocenę " + grade + " dla " + studentLogin + " z " + subjectName);
                    loadGrades();
                    JOptionPane.showMessageDialog(this, "Ocena została dodana.", "Sukces", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    logger.warn("Nie udało się dodać oceny.");
                    JOptionPane.showMessageDialog(this, "Nie udało się dodać oceny. Upewnij się, że student istnieje i ma mniej niż 5 ocen z tego przedmiotu.", "Błąd", JOptionPane.ERROR_MESSAGE);
                }
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Niepoprawna ocena. Użyj liczby od 1 do 6.", "Błąd", JOptionPane.ERROR_MESSAGE);
            } catch (IOException | ClassNotFoundException e) {
                logger.error("Błąd podczas dodawania oceny: ", e);
                JOptionPane.showMessageDialog(this, "Błąd podczas dodawania oceny.", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void editGrade() {
        int selectedRow = gradesTable.getSelectedRow();
        if (selectedRow >= 0) {
            String student = (String) tableModel.getValueAt(selectedRow, 0);
            String currentGrades = (String) tableModel.getValueAt(selectedRow, 1);
            String newGradeStr = JOptionPane.showInputDialog(this, "Dodaj nową ocenę dla " + student + " w " + subjectName + ":", "Dodaj Ocenę", JOptionPane.PLAIN_MESSAGE);
            if (newGradeStr != null && !newGradeStr.trim().isEmpty()) {
                try {
                    double newGrade = Double.parseDouble(newGradeStr.trim());
                    if (newGrade < 1.0 || newGrade > 6.0) {
                        JOptionPane.showMessageDialog(this, "Ocena musi być w zakresie od 1 do 6.", "Błąd", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                    boolean success = client.addGrade(student, subjectId, newGrade);
                    if (success) {
                        logger.info("Dodano ocenę " + newGrade + " dla " + student + " z " + subjectName);
                        loadGrades();
                        JOptionPane.showMessageDialog(this, "Ocena została dodana.", "Sukces", JOptionPane.INFORMATION_MESSAGE);
                    } else {
                        logger.warn("Nie udało się dodać oceny.");
                        JOptionPane.showMessageDialog(this, "Nie udało się dodać oceny. Upewnij się, że student ma mniej niż 5 ocen z tego przedmiotu.", "Błąd", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (NumberFormatException e) {
                    JOptionPane.showMessageDialog(this, "Niepoprawna ocena. Użyj liczby od 1 do 6.", "Błąd", JOptionPane.ERROR_MESSAGE);
                } catch (IOException | ClassNotFoundException e) {
                    logger.error("Błąd podczas dodawania oceny: ", e);
                    JOptionPane.showMessageDialog(this, "Błąd podczas dodawania oceny.", "Błąd", JOptionPane.ERROR_MESSAGE);
                }
            }
        } else {
            JOptionPane.showMessageDialog(this, "Proszę wybrać studenta do dodania oceny.", "Informacja", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void deleteGrade() {
        int selectedRow = gradesTable.getSelectedRow();
        if (selectedRow >= 0) {
            String student = (String) tableModel.getValueAt(selectedRow, 0);
            int confirm = JOptionPane.showConfirmDialog(this, "Czy na pewno chcesz usunąć wszystkie oceny " + student + " z " + subjectName + "?", "Potwierdzenie", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    boolean success = client.deleteGrade(student, subjectName);
                    if (success) {
                        logger.info("Usunięto ocenę/oceny dla " + student + " z " + subjectName);
                        loadGrades();
                        JOptionPane.showMessageDialog(this, "Ocena/e zostały usunięte.", "Sukces", JOptionPane.INFORMATION_MESSAGE);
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
            JOptionPane.showMessageDialog(this, "Proszę wybrać studenta do usunięcia oceny.", "Informacja", JOptionPane.INFORMATION_MESSAGE);
        }
    }
}
