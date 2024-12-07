package klient;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.util.Arrays;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class GradesFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(GradesFrame.class);

    private Client client;
    private String username;

    private JTable gradesTable;
    private DefaultTableModel tableModel;
    private JButton logoutButton;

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
        setSize(600, 400);
        setLocationRelativeTo(null);
        initComponents();
        loadGrades();
        setVisible(true);
    }

    private void initComponents() {
        // Tabela z ocenami
        tableModel = new DefaultTableModel();
        tableModel.addColumn("Przedmiot");
        tableModel.addColumn("Oceny");
        gradesTable = new JTable(tableModel);
        JScrollPane scrollPane = new JScrollPane(gradesTable);
        add(scrollPane, BorderLayout.CENTER);

        // Przycisk wylogowania
        logoutButton = new JButton("Wyloguj się");
        logoutButton.addActionListener(e -> logout());
        add(logoutButton, BorderLayout.SOUTH);
    }

    private void loadGrades() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            private Object[][] data;
            private String errorMessage = null;

            @Override
            protected Void doInBackground() {
                try {
                    data = client.getGrades(username);
                } catch (IOException e) {
                    logger.error("Błąd połączenia z serwerem: ", e);
                    errorMessage = "Nie udało się połączyć z serwerem.";
                } catch (ClassNotFoundException e) {
                    logger.error("Błąd podczas odczytu danych z serwera: ", e);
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
                    if (data.length == 0) {
                        logger.warn("Brak ocen do wyświetlenia dla studenta: " + username);
                        JOptionPane.showMessageDialog(GradesFrame.this, "Nie ma ocen do wyświetlenia.", "Informacja", JOptionPane.INFORMATION_MESSAGE);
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
}
