package klient;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.net.SocketTimeoutException;
import java.io.IOException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Student ma 1 wiersz na przedmiot,
 * a w nim do 6 ocen, opis i ID, ale ID nie wyświetlamy,
 * tooltip bierzemy z row[X+1].
 */
public class GradesFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(GradesFrame.class);

    private Client client;
    private String username;

    private JTable gradesTable;
    private DefaultTableModel tableModel;

    // descriptions[row][0..5]
    private String[][] descriptions;

    public GradesFrame(String username) {
        this.username = username;
        try {
            client = new Client("localhost", 12345);
        } catch (IOException e) {
            logger.error("Błąd połączenia z serwerem:", e);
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

        JScrollPane scroll = new JScrollPane(gradesTable);
        add(scroll, BorderLayout.CENTER);

        JButton logoutBtn = new JButton("Wyloguj się");
        logoutBtn.addActionListener(e -> logout());
        add(logoutBtn, BorderLayout.SOUTH);
    }

    private void loadGrades() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            Object[][] data;
            String error;

            @Override
            protected Void doInBackground() {
                try {
                    data = client.getGrades(username);
                } catch (SocketTimeoutException ex) {
                    error = "Przekroczono czas na odpowiedź serwera.";
                    logger.error("Timeout:", ex);
                } catch (IOException ex) {
                    error = "Błąd połączenia z serwerem.";
                    logger.error("IOErr:", ex);
                } catch (ClassNotFoundException ex) {
                    error = "Błąd odczytu z serwera.";
                    logger.error("ClassErr:", ex);
                }
                return null;
            }

            @Override
            protected void done() {
                if (error != null) {
                    JOptionPane.showMessageDialog(GradesFrame.this, error, "Błąd", JOptionPane.ERROR_MESSAGE);
                } else if (data != null) {
                    tableModel.setRowCount(0);

                    descriptions = new String[data.length][6];

                    for (int i = 0; i < data.length; i++) {
                        Object[] row = data[i];
                        // row[0] = subjectName
                        // row[1], row[2], row[3]  => grade1, desc1, id1
                        // row[4], row[5], row[6]  => grade2, desc2, id2
                        // ...
                        // row[16], row[17], row[18] => grade6, desc6, id6

                        String subjName = row[0] == null ? "" : row[0].toString();
                        Object[] tabRow = new Object[7];
                        tabRow[0] = subjName;

                        int colIndex = 1;
                        int dataIndex = 1;
                        for (int g = 0; g < 6; g++) {
                            if (dataIndex + 2 < row.length) {
                                tabRow[colIndex] = row[dataIndex]; // grade
                                String desc = (row[dataIndex+1] == null) ? "" : row[dataIndex+1].toString();
                                descriptions[i][g] = desc;
                            }
                            dataIndex += 3;
                            colIndex++;
                        }

                        tableModel.addRow(tabRow);
                    }
                }
            }
        };
        worker.execute();
    }

    private void logout() {
        try {
            client.close();
        } catch (IOException e) {
            logger.error("Błąd zamykania:", e);
        }
        dispose();
        new LoginFrame();
    }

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
