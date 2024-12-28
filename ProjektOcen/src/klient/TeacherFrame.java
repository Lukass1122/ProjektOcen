package klient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.net.SocketTimeoutException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Widok nauczyciela:
 *  - 7 kolumn: ["Student", "G1", "G2", "G3", "G4", "G5", "G6"]
 *  - Tooltip z opisem oceny (descriptions[row][col-1])
 *  - Podwójny klik -> edycja oceny i opisu
 */
public class TeacherFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(TeacherFrame.class);

    private Client client;
    private String username;
    private int teacherId;
    private Integer subjectId;
    private String subjectName;

    private JTable gradesTable;
    private DefaultTableModel tableModel;
    // descriptions[row][col], col = 0..5 => opis G1..G6
    private String[][] descriptions;

    public TeacherFrame(Client client, String username, int teacherId, Integer subjectId, String subjectName) {
        this.client = client;
        this.username = username;
        this.teacherId = teacherId;
        this.subjectId = subjectId;
        this.subjectName = subjectName;

        setTitle("Panel Nauczyciela - " + username + " (" + subjectName + ")");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 600);
        setLocationRelativeTo(null);

        initComponents();
        loadGrades();
        setVisible(true);
    }

    private void initComponents() {
        JPanel headerPanel = new JPanel(new BorderLayout());
        JLabel subjectLabel = new JLabel(subjectName, SwingConstants.CENTER);
        subjectLabel.setFont(new Font("Arial", Font.BOLD, 24));
        subjectLabel.setBorder(new EmptyBorder(10, 0, 10, 0));
        headerPanel.add(subjectLabel, BorderLayout.CENTER);
        add(headerPanel, BorderLayout.NORTH);

        // Kolumny
        String[] columns = {"Student", "G1", "G2", "G3", "G4", "G5", "G6"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        gradesTable = new JTable(tableModel);

        // Renderer, który będzie ustawiał tooltip z opisem oceny
        gradesTable.setDefaultRenderer(Object.class, new TooltipCellRenderer());

        // Podwójne kliknięcie -> edycja oceny
        gradesTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = gradesTable.getSelectedRow();
                    int col = gradesTable.getSelectedColumn();
                    if (row >= 0 && col > 0) { // kolumna 1..6 to ocena
                        openEditGradeDialog(row, col);
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(gradesTable);
        add(scrollPane, BorderLayout.CENTER);

        // Dolny panel z przyciskami
        JPanel buttonPanel = new JPanel();
        JButton addGradeButton = new JButton("Dodaj Ocenę");
        addGradeButton.addActionListener(e -> addGradeDialog());
        buttonPanel.add(addGradeButton);

        JButton refreshButton = new JButton("Odśwież");
        refreshButton.addActionListener(e -> loadGrades());
        buttonPanel.add(refreshButton);

        JButton logoutButton = new JButton("Wyloguj się");
        logoutButton.addActionListener(e -> logout());
        buttonPanel.add(logoutButton);

        add(buttonPanel, BorderLayout.SOUTH);
    }

    private void loadGrades() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            private Object[][] data;
            private String errorMessage;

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
                    logger.error("Błąd odczytu danych z serwera: ", ex);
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
                    descriptions = new String[data.length][6];

                    for (int i = 0; i < data.length; i++) {
                        Object[] row = data[i];
                        // row[0] = studentLogin
                        // row[1]=grade1, row[2]=desc1
                        // row[3]=grade2, row[4]=desc2
                        // ...
                        // row[11]=grade6, row[12]=desc6

                        String studentLogin = row[0] == null ? "" : row[0].toString();
                        Object[] tableRow = new Object[] {
                                studentLogin,
                                row[1], row[3], row[5], row[7], row[9], row[11]
                        };
                        tableModel.addRow(tableRow);

                        // descriptions[i][0..5] -> opisy G1..G6
                        descriptions[i][0] = row[2] == null ? "" : row[2].toString();
                        descriptions[i][1] = row[4] == null ? "" : row[4].toString();
                        descriptions[i][2] = row[6] == null ? "" : row[6].toString();
                        descriptions[i][3] = row[8] == null ? "" : row[8].toString();
                        descriptions[i][4] = row[10] == null ? "" : row[10].toString();
                        descriptions[i][5] = row[12] == null ? "" : row[12].toString();
                    }
                }
            }
        };
        worker.execute();
    }

    private void addGradeDialog() {
        JTextField studentField = new JTextField();
        JTextField gradeField = new JTextField();
        JTextField descField  = new JTextField(); // w tym przykładzie opis nie jest wstawiany od razu

        Object[] msg = {
                "Login studenta:", studentField,
                "Ocena (1-6):", gradeField,
                "Opis oceny (opcjonalny):", descField
        };

        int opt = JOptionPane.showConfirmDialog(this, msg, "Dodawanie oceny", JOptionPane.OK_CANCEL_OPTION);
        if (opt == JOptionPane.OK_OPTION) {
            String student = studentField.getText().trim();
            String gradeStr = gradeField.getText().trim();
            String descStr  = descField.getText().trim();

            if (student.isEmpty() || gradeStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Wypełnij poprawnie dane.", "Błąd", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try {
                double gVal = Double.parseDouble(gradeStr);
                if (gVal < 1 || gVal > 6) {
                    JOptionPane.showMessageDialog(this, "Ocena musi być w zakresie 1-6.", "Błąd", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                boolean success = client.addGrade(student, subjectId, gVal);
                if (!success) {
                    JOptionPane.showMessageDialog(this, "Nie udało się dodać oceny. Może student nie istnieje albo ma już 6 ocen?", "Błąd", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                // Jeśli chcesz od razu dodać opis do tej nowej oceny,
                // można tutaj wstawić wywołanie client.editGradeAndDescription(...)
                // z parametrem oldGrade = gradeStr i newGrade = gradeStr
                // ALE to wymaga pewnej heurystyki, bo jeśli student miał już taką samą ocenę,
                // to nie wiadomo, która jest "nowa".

                JOptionPane.showMessageDialog(this, "Dodano ocenę.", "Sukces", JOptionPane.INFORMATION_MESSAGE);
                loadGrades();
            } catch (NumberFormatException | IOException | ClassNotFoundException ex) {
                logger.error("Błąd dodawania oceny: ", ex);
                JOptionPane.showMessageDialog(this, "Błąd podczas dodawania oceny.", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /**
     * Podwójne kliknięcie -> edycja oceny i opisu
     */
    private void openEditGradeDialog(int row, int col) {
        Object oldGradeObj = tableModel.getValueAt(row, col);
        String oldGradeStr = (oldGradeObj == null) ? "" : oldGradeObj.toString();

        // w descriptions[row][col-1] mamy opis
        String oldDesc = descriptions[row][col - 1];

        String studentLogin = (String) tableModel.getValueAt(row, 0);
        if (studentLogin == null) studentLogin = "";

        JTextField gradeField = new JTextField(oldGradeStr);
        JTextField descField = new JTextField(oldDesc);

        Object[] msg = {
                "Student: " + studentLogin,
                "Nowa wartość oceny (1-6):", gradeField,
                "Nowy opis oceny:", descField
        };

        int option = JOptionPane.showConfirmDialog(this, msg, "Edycja oceny", JOptionPane.OK_CANCEL_OPTION);
        if (option == JOptionPane.OK_OPTION) {
            String newGradeStr = gradeField.getText().trim();
            String newDesc = descField.getText().trim();

            if (newGradeStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Ocena nie może być pusta.", "Błąd", JOptionPane.ERROR_MESSAGE);
                return;
            }
            try {
                double newGradeVal = Double.parseDouble(newGradeStr);
                if (newGradeVal < 1.0 || newGradeVal > 6.0) {
                    JOptionPane.showMessageDialog(this, "Ocena musi być liczbą 1-6.", "Błąd", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                // Wywołanie metody w kliencie:
                boolean success = client.editGradeAndDescription(studentLogin, oldGradeStr, newGradeStr, newDesc);
                if (!success) {
                    JOptionPane.showMessageDialog(this, "Nie udało się zaktualizować oceny i opisu.", "Błąd", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                JOptionPane.showMessageDialog(this, "Zaktualizowano ocenę i opis.", "Sukces", JOptionPane.INFORMATION_MESSAGE);
                loadGrades();
            } catch (NumberFormatException e) {
                JOptionPane.showMessageDialog(this, "Wpisz liczbę w formacie 1-6.", "Błąd", JOptionPane.ERROR_MESSAGE);
            } catch (IOException | ClassNotFoundException e) {
                logger.error("Błąd edycji oceny: ", e);
                JOptionPane.showMessageDialog(this, "Błąd podczas edycji oceny.", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void logout() {
        logger.info("Wylogowanie nauczyciela: " + username);
        try {
            client.close();
        } catch (IOException e) {
            logger.error("Błąd zamykania połączenia z serwerem: ", e);
        }
        dispose();
        new LoginFrame();
    }

    /**
     * Renderer do tooltipu - kolumny 1..6 -> descriptions[row][col-1]
     */
    private class TooltipCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value,
                boolean isSelected, boolean hasFocus,
                int row, int column) {

            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

            if (column == 0) {
                setToolTipText(null);
            } else {
                int descIndex = column - 1;
                if (descriptions != null && row < descriptions.length && descIndex < descriptions[row].length) {
                    String desc = descriptions[row][descIndex];
                    setToolTipText(desc.isEmpty() ? null : desc);
                } else {
                    setToolTipText(null);
                }
            }
            return this;
        }
    }
}
