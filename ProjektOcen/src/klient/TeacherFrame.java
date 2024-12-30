package klient;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;

/**
 * Panel Nauczyciela - finalny:
 *  - Odbiera wiersze 19 kolumn: [ studentLogin, grade1, desc1, id1, grade2, desc2, id2, ..., grade6, desc6, id6 ].
 *  - W tabeli wyświetla 7 kolumn: [Student, G1, G2, G3, G4, G5, G6].
 *  - Tablice descriptions[row][6] i gradeIds[row][6] do trzymania opisów i ID.
 *  - Dwuklik => edytujemy ocenę + opis (editGradeAndDescriptionById).
 *  - Prawy klik => menu "Usuń ocenę" => deleteGradeById( gradeIds[row][col-1] ).
 *  - Dwuklik w kol.0 => UserInfoDialog(readOnly=false) => edycja danych studenta.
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

    // Tablice do opisów i ID: descriptions[row][6], gradeIds[row][6]
    private String[][] descriptions;
    private int[][] gradeIds;

    // Menu kontekstowe do usuwania oceny
    private JPopupMenu popupMenu;
    private JMenuItem deleteItem;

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
        // Header
        JPanel header = new JPanel(new BorderLayout());
        JLabel lbl = new JLabel(subjectName, SwingConstants.CENTER);
        lbl.setFont(new Font("Arial", Font.BOLD, 24));
        lbl.setBorder(new EmptyBorder(10, 0, 10, 0));
        header.add(lbl, BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);

        // 7 kolumn: [Student, G1, G2, G3, G4, G5, G6]
        String[] cols = {"Student", "G1", "G2", "G3", "G4", "G5", "G6"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        gradesTable = new JTable(tableModel);
        gradesTable.setDefaultRenderer(Object.class, new TooltipCellRenderer());

        // Obsługa dwukliku i prawego kliku
        gradesTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = gradesTable.rowAtPoint(e.getPoint());
                int col = gradesTable.columnAtPoint(e.getPoint());

                if (row >= 0 && col >= 0) {
                    // Dwuklik
                    if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                        if (col == 0) {
                            // Dwuklik w kolumnę Student => UserInfoDialog
                            String studentLogin = (String) tableModel.getValueAt(row, 0);
                            if (studentLogin != null) {
                                new UserInfoDialog(TeacherFrame.this, client, studentLogin, false);
                            }
                        } else {
                            // Dwuklik w ocenę => edycja
                            openEditGradeDialog(row, col);
                        }
                    }
                    // Prawy przycisk => menu kontekstowe "Usuń ocenę"
                    if (SwingUtilities.isRightMouseButton(e)) {
                        gradesTable.setRowSelectionInterval(row, row);
                        gradesTable.setColumnSelectionInterval(col, col);
                        showPopup(e, row, col);
                    }
                }
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    int row = gradesTable.rowAtPoint(e.getPoint());
                    int col = gradesTable.columnAtPoint(e.getPoint());
                    if (row >= 0 && col >= 0) {
                        gradesTable.setRowSelectionInterval(row, row);
                        gradesTable.setColumnSelectionInterval(col, col);
                        showPopup(e, row, col);
                    }
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    int row = gradesTable.rowAtPoint(e.getPoint());
                    int col = gradesTable.columnAtPoint(e.getPoint());
                    if (row >= 0 && col >= 0) {
                        showPopup(e, row, col);
                    }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(gradesTable);
        add(scroll, BorderLayout.CENTER);

        // Popup menu
        popupMenu = new JPopupMenu();
        deleteItem = new JMenuItem("Usuń ocenę");
        deleteItem.addActionListener(a -> {
            int row = gradesTable.getSelectedRow();
            int col = gradesTable.getSelectedColumn();
            deleteGrade(row, col);
        });
        popupMenu.add(deleteItem);

        // Dolny panel
        JPanel bottom = new JPanel();
        JButton logoutBtn = new JButton("Wyloguj");
        logoutBtn.addActionListener(e -> logout());
        bottom.add(logoutBtn);

        add(bottom, BorderLayout.SOUTH);
    }

    private void showPopup(MouseEvent e, int row, int col) {
        if (e.isPopupTrigger()) {
            popupMenu.show(e.getComponent(), e.getX(), e.getY());
        }
    }

    // Pobranie ocen z serwera:
    // Otrzymujemy [ studentLogin, grade1, desc1, id1, grade2, desc2, id2, ..., grade6, desc6, id6 ] => 19 kolumn.
    private void loadGrades() {
        try {
            Object[][] data = client.getTeacherGrades(teacherId, (subjectId == null ? 0 : subjectId));
            // data[i][0] = student
            // potem co 3 elementy: [gradeVal, desc, id]
            // => 19 kolumn
            tableModel.setRowCount(0);

            if (data == null) {
                logger.warn("getTeacherGrades zwróciło null");
                return;
            }
            // Inicjujemy tablice descriptions i gradeIds
            descriptions = new String[data.length][6];
            gradeIds     = new int[data.length][6];

            for (int i = 0; i < data.length; i++) {
                Object[] row = data[i];
                // W tabeli chcemy 7 kolumn: [Student, G1, G2, G3, G4, G5, G6]
                // row[0] => student
                Object[] tableRow = new Object[7];
                tableRow[0] = row[0]; // student

                int idxData = 1;  // w data
                int idxTab  = 1;  // w tableRow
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
            logger.info("Załadowano " + data.length + " wierszy ocen do TeacherFrame.");
        } catch (Exception ex) {
            logger.error("Błąd loadGrades:", ex);
            JOptionPane.showMessageDialog(this, "Błąd podczas pobierania ocen.", "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Dwuklik w ocenę => edycja
    private void openEditGradeDialog(int row, int col) {
        if (col < 1 || col > 6) return;

        Object oldGradeObj = tableModel.getValueAt(row, col);
        String oldGradeStr = (oldGradeObj == null) ? "" : oldGradeObj.toString();
        String oldDesc     = descriptions[row][col - 1];
        int gId            = gradeIds[row][col - 1];

        if (gId == 0) {
            JOptionPane.showMessageDialog(this,
                    "Brak oceny do edycji (id=0).",
                    "Informacja", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JTextField gradeField = new JTextField(oldGradeStr);
        JTextField descField  = new JTextField(oldDesc);

        Object[] msg = {
                "Nowa wartość oceny (1-6):", gradeField,
                "Opis oceny:", descField
        };
        int opt = JOptionPane.showConfirmDialog(this, msg, "Edycja oceny", JOptionPane.OK_CANCEL_OPTION);
        if (opt == JOptionPane.OK_OPTION) {
            String newGradeStr = gradeField.getText().trim();
            String newDesc = descField.getText().trim();
            if (newGradeStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Ocena pusta.", "Błąd", JOptionPane.ERROR_MESSAGE);
                return;
            }
            try {
                int newGrade = Integer.parseInt(newGradeStr);
                if (newGrade < 1 || newGrade > 6) {
                    JOptionPane.showMessageDialog(this, "Ocena 1..6.", "Błąd", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                // Edycja w serwerze
                boolean success = client.editGradeAndDescriptionById(gId, newGrade, newDesc);
                if (!success) {
                    JOptionPane.showMessageDialog(this, "Edycja nie powiodła się.", "Błąd", JOptionPane.ERROR_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, "Zmieniono ocenę i opis.", "OK", JOptionPane.INFORMATION_MESSAGE);
                    loadGrades();
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "Wpisz liczbę 1..6.", "Błąd", JOptionPane.ERROR_MESSAGE);
            } catch (IOException | ClassNotFoundException ex) {
                logger.error("Błąd edycji oceny:", ex);
                JOptionPane.showMessageDialog(this, "Błąd komunikacji z serwerem.", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // Prawy klik => usunięcie oceny
    private void deleteGrade(int row, int col) {
        if (col < 1 || col > 6) return;

        int gradeId = gradeIds[row][col - 1];
        if (gradeId == 0) {
            JOptionPane.showMessageDialog(this, "Brak oceny do usunięcia (id=0).",
                    "Informacja", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int conf = JOptionPane.showConfirmDialog(this,
                "Czy na pewno usunąć tę ocenę?",
                "Potwierdzenie", JOptionPane.YES_NO_OPTION);
        if (conf == JOptionPane.YES_OPTION) {
            try {
                boolean success = client.deleteGradeById(gradeId);
                if (!success) {
                    JOptionPane.showMessageDialog(this,
                            "Nie udało się usunąć oceny.",
                            "Błąd", JOptionPane.ERROR_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this,
                            "Ocena usunięta.",
                            "OK", JOptionPane.INFORMATION_MESSAGE);
                    loadGrades();
                }
            } catch (IOException | ClassNotFoundException ex) {
                logger.error("Błąd usuwania oceny:", ex);
                JOptionPane.showMessageDialog(this,
                        "Błąd komunikacji z serwerem.",
                        "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void logout() {
        logger.info("Wylogowywanie nauczyciela: " + username);
        try {
            client.close();
        } catch (IOException e) {
            logger.error("Błąd zamykania:", e);
        }
        dispose();
        new LoginFrame();
    }

    /**
     * Renderer tooltip => kol.0 to "Student" (bez tooltipu),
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
                // col.1..6 => descriptions[row][col-1]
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
