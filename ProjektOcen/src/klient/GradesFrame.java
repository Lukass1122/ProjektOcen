package klient;

import javax.swing.*;
import java.io.*;
import java.net.Socket;
import java.util.Arrays;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class GradesFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(GradesFrame.class);

    private String username;
    private JTable gradesTable;

    // Konstruktor klasy GradesFrame - inicjuje GUI do wyświetlania ocen dla użytkownika
    public GradesFrame(String username) {
        this.username = username;
        setTitle("Oceny - " + username);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(400, 300);
        setLocationRelativeTo(null);
        initComponents(); // Inicjalizacja komponentów GUI
        setVisible(true);
    }

    // Metoda do inicjalizacji komponentów GUI
    private void initComponents() {
        // Pobierz oceny z serwera
        Object[][] data = fetchGrades();

        if (data.length == 0) {
            logger.warn("Brak ocen do wyświetlenia dla użytkownika: " + username);
        } else {
            logger.info("Oceny do wyświetlenia: " + Arrays.deepToString(data));
        }

        // Nagłówki kolumn tabeli
        String[] columnNames = {"Przedmiot", "Ocena"};

        // Tworzenie tabeli do wyświetlania ocen
        gradesTable = new JTable(data, columnNames);
        JScrollPane scrollPane = new JScrollPane(gradesTable);
        add(scrollPane);

        // Odśwież tabelę
        gradesTable.repaint();
    }

    // Metoda do pobierania ocen z serwera
    private Object[][] fetchGrades() {
        try (
                Socket socket = new Socket("localhost", 12345); // Połączenie z serwerem na porcie 12345
                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                ObjectInputStream in = new ObjectInputStream(socket.getInputStream());
        ) {
            out.writeObject("getGrades");
            out.writeObject(username);

            Object[][] grades = (Object[][]) in.readObject();

            if (grades == null) {
                logger.error("Brak danych do wyświetlenia - serwer zwrócił null");
                return new Object[0][0];
            }

            logger.info("Pobrano oceny dla użytkownika: " + username);
            return grades;
        } catch (IOException | ClassNotFoundException ex) {
            logger.error("Błąd podczas pobierania ocen: ", ex);
            JOptionPane.showMessageDialog(this, "Nie udało się pobrać ocen.", "Błąd", JOptionPane.ERROR_MESSAGE);
            return new Object[0][0];
        }
    }
}
