package klient;

import javax.swing.*;
import java.io.*;
import java.net.Socket;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class GradesFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(GradesFrame.class);

    private String username;
    private JTable gradesTable;

    public GradesFrame(String username) {
        this.username = username;
        setTitle("Oceny - " + username);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 300);
        setLocationRelativeTo(null);
        initComponents();
        setVisible(true);
    }

    private void initComponents() {
        // Pobierz oceny z serwera
        Object[][] data = fetchGrades();

        // Nagłówki kolumn
        String[] columnNames = {"Przedmiot", "Ocena"};

        // Utwórz tabelę
        gradesTable = new JTable(data, columnNames);
        JScrollPane scrollPane = new JScrollPane(gradesTable);
        add(scrollPane);
    }

    private Object[][] fetchGrades() {
        try (
                Socket socket = new Socket("localhost", 12345);
                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
        ) {
            out.writeObject("getGrades");
            out.writeObject(username);

            Object[][] grades = (Object[][]) in.readObject();
            logger.info("Pobrano oceny dla użytkownika: " + username);
            return grades;
        } catch (IOException | ClassNotFoundException ex) {
            logger.error("Błąd podczas pobierania ocen: ", ex);
            JOptionPane.showMessageDialog(this, "Nie udało się pobrać ocen.", "Błąd", JOptionPane.ERROR_MESSAGE);
            return new Object[0][0];
        }
    }
}
