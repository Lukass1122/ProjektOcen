package klient;

import javax.swing.*;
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
 * Wiersz = [student, G1..G6]
 * w data => 19 elementów: [0] = studentLogin, [1..3] = (grade1, desc1, id1), itd.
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

    // descriptions[row][0..5] => opis
    private String[][] descriptions;
    // gradeIds[row][0..5] => id rekordu oceny w bazie
    private int[][] gradeIds;

    // NOWE: Menu kontekstowe do usuwania oceny
    private JPopupMenu popupMenu;
    private JMenuItem deleteGradeMenuItem;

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
        // Górny nagłówek
        JPanel topPanel = new JPanel(new BorderLayout());
        JLabel subjectLabel = new JLabel(subjectName, SwingConstants.CENTER);
        subjectLabel.setFont(new Font("Arial", Font.BOLD, 24));
        topPanel.add(subjectLabel, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        // Tabela
        String[] cols = {"Student", "G1", "G2", "G3", "G4", "G5", "G6"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        gradesTable = new JTable(tableModel);
        gradesTable.setDefaultRenderer(Object.class, new TooltipCellRenderer());

        // NOWE: Dodajemy MouseAdapter, który obsługuje 2 rzeczy:
        // 1) double-click (edycja)
        // 2) right-click (menu kontekstowe -> usunięcie)
        gradesTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                // Sprawdzamy double-click
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    int row = gradesTable.getSelectedRow();
                    int col = gradesTable.getSelectedColumn();
                    if (row >= 0 && col > 0) {
                        openEditGradeDialog(row, col);
                    }
                }
                // Sprawdzamy right-click (Windows: mouseClicked, Mac: mousePressed)
                if (SwingUtilities.isRightMouseButton(e)) {
                    int row = gradesTable.rowAtPoint(e.getPoint());
                    int col = gradesTable.columnAtPoint(e.getPoint());

                    if (row >= 0 && col > 0) {
                        // zaznacz wiersz/kolumnę w tabeli
                        gradesTable.setRowSelectionInterval(row, row);
                        gradesTable.setColumnSelectionInterval(col, col);

                        showPopupMenu(e, row, col);
                    }
                }
            }

            // Dla różnych systemów jest to w mousePressed/Released
            @Override
            public void mousePressed(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    int row = gradesTable.rowAtPoint(e.getPoint());
                    int col = gradesTable.columnAtPoint(e.getPoint());
                    if (row >= 0 && col > 0) {
                        gradesTable.setRowSelectionInterval(row, row);
                        gradesTable.setColumnSelectionInterval(col, col);
                        showPopupMenu(e, row, col);
                    }
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    int row = gradesTable.rowAtPoint(e.getPoint());
                    int col = gradesTable.columnAtPoint(e.getPoint());
                    if (row >= 0 && col > 0) {
                        showPopupMenu(e, row, col);
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(gradesTable);
        add(scrollPane, BorderLayout.CENTER);

        // Menu kontekstowe
        popupMenu = new JPopupMenu();
        deleteGradeMenuItem = new JMenuItem("Usuń ocenę");
        deleteGradeMenuItem.addActionListener(e -> {
            int row = gradesTable.getSelectedRow();
            int col = gradesTable.getSelectedColumn();
            deleteGradeDialog(row, col);
        });
        popupMenu.add(deleteGradeMenuItem);

        // Dolny panel
        JPanel bottomPanel = new JPanel();
        JButton addGradeButton = new JButton("Dodaj Ocenę");
        addGradeButton.addActionListener(e -> addGradeDialog());
        bottomPanel.add(addGradeButton);

        JButton refreshButton = new JButton("Odśwież");
        refreshButton.addActionListener(e -> loadGrades());
        bottomPanel.add(refreshButton);

        JButton logoutButton = new JButton("Wyloguj");
        logoutButton.addActionListener(e -> logout());
        bottomPanel.add(logoutButton);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    // NOWE: Pokazujemy menu kontekstowe w pozycji kursora
    private void showPopupMenu(MouseEvent e, int row, int col) {
        if (e.isPopupTrigger()) {
            popupMenu.show(e.getComponent(), e.getX(), e.getY());
        }
    }

    private void loadGrades() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            Object[][] data;
            String error;

            @Override
            protected Void doInBackground() {
                try {
                    data = client.getTeacherGrades(teacherId, subjectId);
                } catch (SocketTimeoutException ex) {
                    error = "Przekroczono czas oczekiwania na serwer.";
                } catch (IOException ex) {
                    error = "Błąd połączenia z serwerem.";
                } catch (ClassNotFoundException ex) {
                    error = "Błąd odbioru danych z serwera.";
                }
                return null;
            }

            @Override
            protected void done() {
                if (error != null) {
                    JOptionPane.showMessageDialog(TeacherFrame.this, error, "Błąd", JOptionPane.ERROR_MESSAGE);
                } else if (data != null) {
                    tableModel.setRowCount(0);
                    descriptions = new String[data.length][6];
                    gradeIds = new int[data.length][6];

                    // Każdy wiersz: [ studentLogin, grade1, desc1, id1, grade2, desc2, id2, ... grade6, desc6, id6 ]
                    // 19 elementów
                    for (int i = 0; i < data.length; i++) {
                        Object[] row = data[i];
                        String stud = (row[0] != null) ? row[0].toString() : "";

                        Object[] tableRow = new Object[7];
                        tableRow[0] = stud;

                        int idxData = 1;
                        int idxTab = 1;
                        for (int g = 0; g < 6; g++) {
                            if (idxData + 2 < row.length) {
                                Integer gradeVal = (row[idxData] != null)
                                        ? (Integer) row[idxData] : null;
                                String desc = (row[idxData+1] != null)
                                        ? row[idxData+1].toString() : "";
                                int gradeId = (row[idxData+2] != null)
                                        ? (int) row[idxData+2] : 0;

                                tableRow[idxTab] = gradeVal;
                                descriptions[i][g] = desc;
                                gradeIds[i][g] = gradeId;
                            }
                            idxData += 3;
                            idxTab++;
                        }

                        tableModel.addRow(tableRow);
                    }
                }
            }
        };
        worker.execute();
    }

    private void addGradeDialog() {
        JTextField studentField = new JTextField();
        JTextField gradeField = new JTextField();

        Object[] msg = {
                "Login studenta:", studentField,
                "Ocena (1-6):", gradeField
        };

        int opt = JOptionPane.showConfirmDialog(this, msg, "Dodawanie oceny", JOptionPane.OK_CANCEL_OPTION);
        if (opt == JOptionPane.OK_OPTION) {
            String stud = studentField.getText().trim();
            String gradeStr = gradeField.getText().trim();
            if (stud.isEmpty() || gradeStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Niepoprawne dane.", "Błąd", JOptionPane.ERROR_MESSAGE);
                return;
            }
            try {
                int gVal = Integer.parseInt(gradeStr);
                if (gVal < 1 || gVal > 6) {
                    JOptionPane.showMessageDialog(this, "Zakres oceny 1-6.", "Błąd", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                boolean success = client.addGrade(stud, subjectId, gVal);
                if (!success) {
                    JOptionPane.showMessageDialog(this, "Nie udało się dodać oceny.", "Błąd", JOptionPane.ERROR_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, "Dodano ocenę.", "OK", JOptionPane.INFORMATION_MESSAGE);
                    loadGrades();
                }
            } catch (Exception ex) {
                logger.error("Błąd dodawania oceny:", ex);
                JOptionPane.showMessageDialog(this, "Błąd dodawania oceny.", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /**
     * Dwukrotne kliknięcie w ocenę => edycja
     *  - Jeśli puste, wyświetlamy "Brak oceny do edycji"
     */
    private void openEditGradeDialog(int row, int col) {
        Object oldGradeObj = tableModel.getValueAt(row, col);
        if (oldGradeObj == null) {
            JOptionPane.showMessageDialog(this, "Brak oceny do edycji", "Informacja", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        String oldGradeStr = oldGradeObj.toString();
        int gIndex = col - 1; // bo col=1..6
        String oldDesc = descriptions[row][gIndex];
        int gradeId = gradeIds[row][gIndex];

        if (gradeId == 0) {
            // To też znaczy brak oceny (id=0)
            JOptionPane.showMessageDialog(this, "Brak oceny do edycji", "Informacja", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JTextField gradeField = new JTextField(oldGradeStr);
        JTextField descField  = new JTextField(oldDesc);

        Object[] msg = {
                "Nowa ocena (1-6):", gradeField,
                "Nowy opis oceny:", descField
        };

        int opt = JOptionPane.showConfirmDialog(this, msg, "Edycja oceny", JOptionPane.OK_CANCEL_OPTION);
        if (opt == JOptionPane.OK_OPTION) {
            String newGradeStr = gradeField.getText().trim();
            String newDesc = descField.getText().trim();
            if (newGradeStr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Ocena jest pusta.", "Błąd", JOptionPane.ERROR_MESSAGE);
                return;
            }
            try {
                int newGrade = Integer.parseInt(newGradeStr);
                if (newGrade < 1 || newGrade > 6) {
                    JOptionPane.showMessageDialog(this, "Ocena 1-6.", "Błąd", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                // Nowa metoda:
                boolean success = client.editGradeAndDescriptionById(gradeId, newGrade, newDesc);
                if (!success) {
                    JOptionPane.showMessageDialog(this, "Edycja nie powiodła się.", "Błąd", JOptionPane.ERROR_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, "Zmieniono ocenę.", "OK", JOptionPane.INFORMATION_MESSAGE);
                    loadGrades();
                }
            } catch (Exception ex) {
                logger.error("Błąd edycji oceny:", ex);
                JOptionPane.showMessageDialog(this, "Błąd edycji oceny.", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /**
     * NOWE: Usuwanie oceny (prawy przycisk myszy -> "Usuń ocenę")
     */
    private void deleteGradeDialog(int row, int col) {
        Object oldGradeObj = tableModel.getValueAt(row, col);
        if (oldGradeObj == null) {
            JOptionPane.showMessageDialog(this, "Brak oceny do usunięcia.", "Informacja", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int gIndex = col - 1;
        int gradeId = gradeIds[row][gIndex];
        if (gradeId == 0) {
            JOptionPane.showMessageDialog(this, "Brak oceny do usunięcia.", "Informacja", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Czy na pewno chcesz usunąć wybraną ocenę?",
                "Potwierdzenie usunięcia",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                boolean success = client.deleteGradeById(gradeId);
                if (!success) {
                    JOptionPane.showMessageDialog(this, "Nie udało się usunąć oceny.", "Błąd", JOptionPane.ERROR_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, "Ocena została usunięta.", "OK", JOptionPane.INFORMATION_MESSAGE);
                    loadGrades();
                }
            } catch (Exception ex) {
                logger.error("Błąd usuwania oceny:", ex);
                JOptionPane.showMessageDialog(this, "Błąd usuwania oceny.", "Błąd", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void logout() {
        logger.info("Wylogowywanie użytkownika: " + username);
        try {
            client.close();
        } catch (IOException e) {
            logger.error("Błąd zamykania połączenia:", e);
        }
        dispose();
        new LoginFrame();
    }

    /**
     * Renderer do tooltipów (jeśli desc != null i nie jest puste).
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
                    setToolTipText((desc == null || desc.isEmpty()) ? null : desc);
                } else {
                    setToolTipText(null);
                }
            }
            return this;
        }
    }
}
