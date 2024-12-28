package klient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.net.SocketTimeoutException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Widok studenta:
 *  - kolumny: ["Przedmiot", "G1", "G2", "G3", "G4", "G5", "G6"]
 *  - tooltip z opisem oceny w descriptions[row][col-1],
 *  - brak edycji (tylko podgląd).
 */
public class GradesFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(GradesFrame.class);

    private Client client;
    private String username;

    private JTable gradesTable;
    private DefaultTableModel tableModel;
    // descriptions[row][col], col=0..5 => opis G1..G6
    private String[][] descriptions;

    public GradesFrame(String username) {
        this.username = username;
        try {
            client = new Client("localhost", 12345);
        } catch (IOException e) {
            logger.error("Błąd połączenia z serwerem: ", e);
            JOptionPane.showMessageDialog(this, "Nie udało się połączyć z serwerem.", "Błąd", JOptionPane.ERROR_MESSAGE);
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
        String[] columns = {"Przedmiot", "G1", "G2", "G3", "G4", "G5", "G6"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        gradesTable = new JTable(tableModel);

        gradesTable.setDefaultRenderer(Object.class, new TooltipCellRenderer());

        JScrollPane scrollPane = new JScrollPane(gradesTable);
        add(scrollPane, BorderLayout.CENTER);

        JButton logoutButton = new JButton("Wyloguj się");
        logoutButton.addActionListener(e -> logout());
        add(logoutButton, BorderLayout.SOUTH);
    }

    private void loadGrades() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            private Object[][] data;
            private String errorMessage;

            @Override
            protected Void doInBackground() {
                try {
                    data = client.getGrades(username);
                } catch (SocketTimeoutException ex) {
                    logger.error("Timeout podczas pobierania ocen studenta: ", ex);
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
                    JOptionPane.showMessageDialog(GradesFrame.this, errorMessage, "Błąd", JOptionPane.ERROR_MESSAGE);
                } else if (data != null) {
                    tableModel.setRowCount(0);
                    descriptions = new String[data.length][6];

                    for (int i = 0; i < data.length; i++) {
                        Object[] row = data[i];
                        // row[0] = przedmiot
                        // row[1] = grade1, row[2] = desc1
                        // row[3] = grade2, row[4] = desc2
                        // ...
                        // row[11] = grade6, row[12] = desc6

                        String subjectName = row[0] == null ? "" : row[0].toString();
                        Object[] tableRow = new Object[] {
                                subjectName,
                                row[1], row[3], row[5], row[7], row[9], row[11]
                        };
                        tableModel.addRow(tableRow);

                        // opisy w descriptions[i]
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

    private void logout() {
        logger.info("Wylogowywanie studenta: " + username);
        try {
            client.close();
        } catch (IOException e) {
            logger.error("Błąd zamykania połączenia: ", e);
        }
        dispose();
        new LoginFrame();
    }

    /**
     * Tooltip renderer:
     *  - kolumna 0 = "Przedmiot" -> brak tooltipu,
     *  - kolumny 1..6 => descriptions[row][col-1]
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
