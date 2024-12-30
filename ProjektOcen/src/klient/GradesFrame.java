package klient;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.net.SocketTimeoutException;

/**
 * "GradesFrame" dla studenta.
 *  - 8 kolumn: [Nauczyciel, Przedmiot, G1..G6].
 *  - Dwuklik w kol.0 => UserInfoDialog(readOnly=true),
 *    by student nie mógł edytować nauczyciela.
 */
public class GradesFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(GradesFrame.class);

    private Client client;
    private String username;

    private JTable gradesTable;
    private DefaultTableModel tableModel;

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
        String[] columns = {"Nauczyciel", "Przedmiot", "G1", "G2", "G3", "G4", "G5", "G6"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };

        gradesTable = new JTable(tableModel);

        // Dwuklik w kol.0 => UserInfoDialog w readOnly=true
        gradesTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount()==2 && SwingUtilities.isLeftMouseButton(e)) {
                    int row = gradesTable.getSelectedRow();
                    int col = gradesTable.getSelectedColumn();
                    if (row>=0 && col==0) {
                        Object teacherObj = tableModel.getValueAt(row, 0);
                        if (teacherObj != null) {
                            String teacherLogin = teacherObj.toString();
                            // Student => readOnly=true (nie może edytować nauczyciela)
                            new UserInfoDialog(GradesFrame.this, client, teacherLogin, true);
                        }
                    }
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
        tableModel.setRowCount(0);
        try {
            // Serwer zwraca 8 kolumn: [teacherLogin, subjectName, g1..g6]
            Object[][] data = client.getGrades(username);

            logger.info("Pobrano " + data.length + " wierszy ocen.");

            for (Object[] row : data) {
                if (row.length<8) {
                    logger.warn("Otrzymano wiersz o długości " + row.length + ", oczekiwano 8.");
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
}
