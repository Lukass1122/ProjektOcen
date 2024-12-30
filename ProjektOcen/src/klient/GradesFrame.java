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

/**
 * "GradesFrame" dla studenta - finalny:
 *  - Otrzymuje w wierszu 19 kolumn: [subjectName, grade1, desc1, id1, ..., grade6, desc6, id6].
 *  - W tabeli pokazuje 7 kolumn: [Przedmiot, G1..G6].
 *  - descriptions[row][6] i gradeIds[row][6] do trzymania opisów i ID.
 *  - Tooltip => opis, dwuklik => informacja o ocenie i opisie.
 */
public class GradesFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(GradesFrame.class);

    private Client client;
    private String username;

    private JTable gradesTable;
    private DefaultTableModel tableModel;

    // Tablice do opisów i ID
    private String[][] descriptions;
    private int[][] gradeIds;

    public GradesFrame(String username) {
        this.username = username;
        try {
            client = new Client("localhost", 12345);
        } catch (IOException e) {
            logger.error("Błąd połączenia z serwerem:", e);
            JOptionPane.showMessageDialog(this,
                    "Nie udało się połączyć z serwerem: " + e.getMessage(),
                    "Błąd", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }

        setTitle("Panel Studenta - " + username);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(800, 500);
        setLocationRelativeTo(null);

        initComponents();
        loadGrades();
        setVisible(true);
    }

    private void initComponents() {
        // 7 kolumn: [Przedmiot, G1, G2, G3, G4, G5, G6]
        String[] cols = {"Przedmiot", "G1", "G2", "G3", "G4", "G5", "G6"};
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

                // Tabela: [Przedmiot, G1, G2, G3, G4, G5, G6]
                Object[] tableRow = new Object[7];
                tableRow[0] = row[0]; // subjectName

                int idxData = 1;
                int idxTab  = 1;
                for (int g = 0; g < 6; g++) {
                    if (idxData + 2 < row.length) {
                        // row[idxData] = grade, row[idxData+1] = desc, row[idxData+2] = id
                        Object gradeVal = row[idxData];
                        String desc = (row[idxData + 1] == null) ? "" : row[idxData + 1].toString();
                        int gId = (int) row[idxData + 2];

                        tableRow[idxTab] = gradeVal;
                        descriptions[i][g] = desc;
                        gradeIds[i][g] = gId;
                    } else {
                        // Uzupełnienie brakujących ocen wartościami domyślnymi
                        tableRow[idxTab] = 0;
                        descriptions[i][g] = "";
                        gradeIds[i][g] = 0;
                    }
                    idxData += 3;
                    idxTab++;
                }
                tableModel.addRow(tableRow);
            }
            logger.info("Załadowano " + data.length + " wierszy ocen do GradesFrame.");
        } catch (Exception ex) {
            logger.error("Błąd loadGrades:", ex);
            JOptionPane.showMessageDialog(this, "Błąd pobierania ocen.", "Błąd", JOptionPane.ERROR_MESSAGE);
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
            } else {
                if (descriptions != null && row < descriptions.length && (column - 1) < descriptions[row].length) {
                    String desc = descriptions[row][column - 1];
                    setToolTipText((desc != null && !desc.isEmpty()) ? desc : null);
                } else {
                    setToolTipText(null);
                }
            }
            return this;
        }
    }
}
