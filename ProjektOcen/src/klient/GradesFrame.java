package klient;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.util.ArrayList; // Dodany import
import java.util.List;      // Dodany import

/**
 * GradesFrame dla studenta:
 *  - Otrzymuje tablicę 19 kolumn: [subjectName, grade1, desc1, id1, ..., grade6, desc6, id6].
 *  - W tabeli pokazuje 8 kolumn: [Przedmiot, G1, G2, G3, G4, G5, G6, Średnia].
 *  - descriptions[row][6] i gradeIds[row][6] do trzymania opisów i ID.
 *  - Średnia ocen wyliczana na podstawie istniejących ocen.
 *  - Dwuklik => opis oceny, dwuklik na przedmiot => lista nauczycieli.
 */
public class GradesFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(GradesFrame.class);

    private Client client;
    private String username;
    private int userId;
    private Integer subjectId;

    private JTable gradesTable;
    private DefaultTableModel tableModel;

    // Tablice do opisów i ID
    private String[][] descriptions;
    private int[][] gradeIds;

    public GradesFrame(Client client, String username, int userId, Integer subjectId) {
        this.client = client;
        this.username = username;
        this.userId = userId;
        this.subjectId = subjectId;

        setTitle("Panel Studenta - " + username);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);

        initComponents();
        loadGrades();
        setVisible(true);
    }

    private void initComponents() {
        // 8 kolumn: [Przedmiot, G1, G2, G3, G4, G5, G6, Średnia]
        String[] cols = {"Przedmiot", "G1", "G2", "G3", "G4", "G5", "G6", "Średnia"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };

        gradesTable = new JTable(tableModel);
        gradesTable.setDefaultRenderer(Object.class, new TooltipCellRenderer());

        // Dwuklik w ocenę => pokazanie szczegółów
        gradesTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = gradesTable.getSelectedRow();
                int col = gradesTable.getSelectedColumn();
                if (row >= 0 && col > 0 && e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    // Pokazanie informacji o ocenie i opisie
                    Object gradeObj = tableModel.getValueAt(row, col);
                    String desc = descriptions[row][col - 1];
                    JOptionPane.showMessageDialog(GradesFrame.this,
                            "Ocena: " + gradeObj + "\nOpis: " + desc,
                            "Szczegóły oceny", JOptionPane.INFORMATION_MESSAGE);
                }

                // Dwuklik w kolumnę Przedmiot => lista nauczycieli
                if (row >= 0 && col == 0 && e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    String subjectName = (String) tableModel.getValueAt(row, col);
                    showTeachersForSubject(subjectName);
                }
            }
        });

        JScrollPane scroll = new JScrollPane(gradesTable);
        add(scroll, BorderLayout.CENTER);

        JButton logoutBtn = new JButton("Wyloguj");
        logoutBtn.addActionListener(e -> logout());
        add(logoutBtn, BorderLayout.SOUTH);
    }

    private void loadGrades() {
        try {
            // Zwraca 19 kolumn: [subjectName, grade1, desc1, id1, ..., grade6, desc6, id6]
            Object[][] data = client.getGrades(username);
            tableModel.setRowCount(0);

            // Inicjujemy descriptions, gradeIds
            descriptions = new String[data.length][6];
            gradeIds     = new int[data.length][6];

            for (int i = 0; i < data.length; i++) {
                Object[] row = data[i];
                // [0] = subjectName
                // [1..3] = grade1, desc1, id1
                // [4..6] = grade2, desc2, id2
                // ...
                // => 19 elementów  => 1 + 6*3 = 19

                if (row.length < 19) {
                    logger.warn("Wiersz ma mniej niż 19 kolumn: " + row.length);
                    continue;
                }

                // Tabela: [Przedmiot, G1, G2, G3, G4, G5, G6, Średnia]
                Object[] tableRow = new Object[8];
                tableRow[0] = row[0]; // subjectName

                int idxData = 1;
                int idxTab  = 1;
                double sum = 0;
                int count = 0;
                for (int g = 0; g < 6; g++) {
                    if (idxData + 2 < row.length) {
                        // row[idxData] = grade, row[idxData+1] = desc, row[idxData+2] = id
                        Object gradeVal = row[idxData];
                        String desc = (row[idxData + 1] == null) ? "" : row[idxData + 1].toString();
                        int gId = (int) row[idxData + 2];

                        tableRow[idxTab] = (gradeVal instanceof Integer && ((Integer) gradeVal) != 0) ? gradeVal : "";
                        descriptions[i][g] = desc;
                        gradeIds[i][g] = gId;

                        if (gradeVal instanceof Integer && ((Integer) gradeVal) != 0) {
                            sum += (Integer) gradeVal;
                            count++;
                        }
                    } else {
                        // Uzupełnienie brakujących ocen wartościami domyślnymi
                        tableRow[idxTab] = "";
                        descriptions[i][g] = "";
                        gradeIds[i][g] = 0;
                    }
                    idxData += 3;
                    idxTab++;
                }
                double average = (count > 0) ? (sum / count) : 0.0;
                tableRow[7] = String.format("%.2f", average);
                tableModel.addRow(tableRow);
            }
            logger.info("Załadowano " + data.length + " wierszy ocen do GradesFrame.");
        } catch (Exception ex) {
            logger.error("Błąd loadGrades:", ex);
            JOptionPane.showMessageDialog(this, "Błąd pobierania ocen.", "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Wyświetla listę nauczycieli dla danego przedmiotu.
     *
     * @param subjectName Nazwa przedmiotu.
     */
    private void showTeachersForSubject(String subjectName) {
        try {
            // Pobierz ID przedmiotu
            Integer subjectId = client.getSubjectIdByName(subjectName);
            if (subjectId == null) {
                JOptionPane.showMessageDialog(this,
                        "Nie znaleziono przedmiotu: " + subjectName,
                        "Błąd", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Pobierz listę nauczycieli dla przedmiotu
            List<String[]> teachers = client.getTeacherUsers();
            List<String[]> filteredTeachers = new ArrayList<>();
            for (String[] t : teachers) {
                String teacherLogin = t[0];
                String teacherPassword = t[1];
                String teacherSubject = t[2];
                if (subjectName.equals(teacherSubject)) {
                    // Pobierz dodatkowe informacje o nauczycielu
                    Object[] details = client.getUserDetails(teacherLogin);
                    if (details != null) {
                        String imie = details[0].toString();
                        String nazwisko = details[1].toString();
                        String album = (details[5] != null) ? details[5].toString() : "";
                        filteredTeachers.add(new String[]{teacherLogin, album, imie, nazwisko});
                    }
                }
            }

            if (filteredTeachers.isEmpty()) {
                JOptionPane.showMessageDialog(this,
                        "Brak nauczycieli dla przedmiotu: " + subjectName,
                        "Informacja", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            // Wyświetl w dialogu
            String[] columns = {"Login", "Album", "Imię", "Nazwisko"};
            Object[][] data = new Object[filteredTeachers.size()][4];
            for (int i = 0; i < filteredTeachers.size(); i++) {
                data[i] = filteredTeachers.get(i);
            }

            JTable table = new JTable(data, columns);
            JScrollPane scrollPane = new JScrollPane(table);
            table.setFillsViewportHeight(true);

            JOptionPane.showMessageDialog(this, scrollPane, "Nauczyciele dla " + subjectName, JOptionPane.INFORMATION_MESSAGE);

        } catch (IOException | ClassNotFoundException ex) {
            logger.error("Błąd podczas pobierania nauczycieli:", ex);
            JOptionPane.showMessageDialog(this, "Błąd pobierania nauczycieli.", "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void logout() {
        logger.info("Wylogowanie studenta: " + username);
        try {
            client.close();
        } catch (IOException e) {
            logger.error("Błąd zamykania:", e);
        }
        dispose();
        new LoginFrame();
    }

    /**
     * Renderer tooltip => kol.0 = przedmiot => brak tooltipu,
     * kol.1..6 => descriptions[row][col-1].
     */
    private class TooltipCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);

            if (column == 0) {
                setToolTipText(null);
            } else if (column >=1 && column <=6) {
                if (descriptions != null && row < descriptions.length && (column - 1) < descriptions[row].length) {
                    String desc = descriptions[row][column - 1];
                    setToolTipText((desc != null && !desc.isEmpty()) ? desc : null);
                } else {
                    setToolTipText(null);
                }
            } else {
                setToolTipText(null);
            }
            return this;
        }
    }
}
