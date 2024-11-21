package klient;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.io.*;
import java.net.Socket;
import java.util.Arrays;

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
        setSize(1280, 720);
        setLocationRelativeTo(null);
        initComponents();
        setVisible(true);
    }

    private void initComponents() {
        // Pobierz dane z serwera (zakładając, że fetchGrades() zwraca poprawny format danych)
        Object[][] data = fetchGrades(); // Zakładamy, że fetchGrades() zwraca Object[][]
        logger.info("dane" + Arrays.deepToString(data));
        // Nagłówki kolumn
        String[] columnNames = {"Przedmiot", "Ocena"};

        // Sprawdzenie, czy dane nie są puste
        if (data == null || data.length == 0) {
            // Możesz obsłużyć przypadek braku danych, np. wyświetlając komunikat lub pustą tabelę
            data = new Object[][] { {"Brak danych", "Brak"} }; // Przykładowa alternatywa w przypadku braku danych
        }

        // Utwórz model tabeli (opcjonalnie, lepsza kontrola nad tabelą)
        DefaultTableModel model = new DefaultTableModel(data, columnNames);

        // Utwórz tabelę z odpowiednim modelem
        gradesTable = new JTable(model);

        // Dodaj tabelę do JScrollPane
        JScrollPane scrollPane = new JScrollPane(gradesTable);
        add(scrollPane);

        // Ustawienia tabeli (opcjonalnie, zależnie od potrzeb)
        gradesTable.setFillsViewportHeight(true); // Zapełnia całą wysokość widoku
        gradesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); // Wybór pojedynczego wiersza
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
