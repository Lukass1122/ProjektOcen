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
import java.net.SocketTimeoutException;

/**
 * Panel Nauczyciela:
 *  - 7 kolumn: [Student, G1..G6].
 *  - loadGrades() -> client.getTeacherGrades(teacherId, subjectId).
 *  - Dwuklik w kol.0 => UserInfoDialog(readOnly=false) => edycja danych studenta.
 *  - Dwuklik w kol.1..6 => openEditGradeDialog => edycja oceny.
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
        JPanel header = new JPanel(new BorderLayout());
        JLabel lblTitle = new JLabel(subjectName, SwingConstants.CENTER);
        lblTitle.setFont(new Font("Arial", Font.BOLD, 24));
        lblTitle.setBorder(new EmptyBorder(10,0,10,0));
        header.add(lblTitle, BorderLayout.CENTER);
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

        // Dwuklik
        gradesTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount()==2 && SwingUtilities.isLeftMouseButton(e)) {
                    int row = gradesTable.getSelectedRow();
                    int col = gradesTable.getSelectedColumn();
                    if (row>=0) {
                        // Dwuklik w kol.0 => UserInfoDialog(readOnly=false)
                        if (col==0) {
                            String studentLogin = (String) tableModel.getValueAt(row, 0);
                            if (studentLogin!=null) {
                                // Nauczyciel może edytować dane studenta => readOnly=false
                                new UserInfoDialog(TeacherFrame.this, client, studentLogin, false);
                            }
                        }
                        // Dwuklik w kol.1..6 => openEditGradeDialog
                        else if (col>=1 && col<=6) {
                            openEditGradeDialog(row, col);
                        }
                    }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(gradesTable);
        add(scroll, BorderLayout.CENTER);

        // Dolny panel
        JPanel bottom = new JPanel();
        JButton logoutBtn = new JButton("Wyloguj");
        logoutBtn.addActionListener(e -> logout());
        bottom.add(logoutBtn);

        add(bottom, BorderLayout.SOUTH);
    }

    /**
     * Metoda wczytująca oceny z serwera:
     * client.getTeacherGrades(teacherId, subjectId),
     * co zwraca tablicę 7-kolumn [studentLogin, g1..g6].
     */
    private void loadGrades() {
        tableModel.setRowCount(0);
        try {
            Object[][] data = client.getTeacherGrades(teacherId, subjectId==null?0:subjectId);
            logger.info("Pobrano " + data.length + " wierszy ocen (TeacherFrame).");

            for (Object[] row : data) {
                // row[0] = studentLogin, row[1..6] = oceny
                if (row.length<7) {
                    logger.warn("Otrzymano wiersz krótszy niż 7: " + row.length);
                    continue;
                }
                tableModel.addRow(row);
            }
        } catch (SocketTimeoutException ex) {
            logger.error("Timeout:", ex);
            JOptionPane.showMessageDialog(this,
                    "Przekroczono czas oczekiwania na serwer.",
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        } catch (IOException ex) {
            logger.error("Błąd IO:", ex);
            JOptionPane.showMessageDialog(this,
                    "Błąd połączenia z serwerem.",
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        } catch (ClassNotFoundException ex) {
            logger.error("Błąd odczytu danych:", ex);
            JOptionPane.showMessageDialog(this,
                    "Błąd przy odbiorze danych z serwera.",
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Dwuklik w oceny: col=1..6 => logika edycji.
     * Możesz tu otworzyć okno dialogowe do zmiany oceny,
     * a potem wywołać client.editGradeAndDescriptionById(...)
     * (o ile masz ID oceny - w innej wersji).
     * Dla uproszczenia tylko przykładowo zmieniamy w tabeli.
     */
    private void openEditGradeDialog(int row, int col) {
        Object oldGradeObj = tableModel.getValueAt(row, col);
        String oldGradeStr = (oldGradeObj==null) ? "" : oldGradeObj.toString();

        JTextField gradeField = new JTextField(oldGradeStr);
        int option = JOptionPane.showConfirmDialog(this,
                new Object[]{"Nowa ocena:", gradeField},
                "Edycja oceny",
                JOptionPane.OK_CANCEL_OPTION);

        if (option==JOptionPane.OK_OPTION) {
            String newGradeStr = gradeField.getText().trim();
            // Tu docelowo => client.editGradeAndDescriptionById(gradeId,...)
            // tymczasowo tylko zmieniamy w tabeli
            tableModel.setValueAt(newGradeStr, row, col);
            JOptionPane.showMessageDialog(this, "Ocena została zmieniona lokalnie.");
        }
    }

    private void logout() {
        try {
            client.close();
        } catch (IOException e) {
            logger.error("Błąd przy wylogowaniu:", e);
        }
        dispose();
        new LoginFrame();
    }

    /**
     * Renderer do tooltipów.
     */
    private class TooltipCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value,
                boolean isSelected, boolean hasFocus,
                int row, int column) {

            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            setToolTipText("Dwuklik => edycja / podgląd");
            return this;
        }
    }
}
