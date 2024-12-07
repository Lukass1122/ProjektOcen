package klient;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.IOException;
import java.util.List;

public class AdminFrame extends JFrame {
    private Client client;

    public AdminFrame(Client client) {
        this.client = client;

        setTitle("Panel Administratora");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane tabbedPane = new JTabbedPane();

        tabbedPane.add("Studenci", createStudentTable());
        tabbedPane.add("Nauczyciele", createTeacherTable());

        add(tabbedPane, BorderLayout.CENTER);
        setVisible(true);
    }

    private JScrollPane createStudentTable() {
        String[] columns = {"Login", "Hasło"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);

        try {
            List<String[]> students = client.getStudentUsers();
            for (String[] student : students) {
                model.addRow(student);
            }
        } catch (IOException | ClassNotFoundException e) {
            JOptionPane.showMessageDialog(this, "Błąd podczas pobierania danych o studentach.", "Błąd", JOptionPane.ERROR_MESSAGE);
        }

        JTable table = new JTable(model);
        return new JScrollPane(table);
    }

    private JScrollPane createTeacherTable() {
        String[] columns = {"Login", "Hasło", "Przedmiot"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);

        try {
            List<String[]> teachers = client.getTeacherUsers();
            for (String[] teacher : teachers) {
                model.addRow(teacher);
            }
        } catch (IOException | ClassNotFoundException e) {
            JOptionPane.showMessageDialog(this, "Błąd podczas pobierania danych o nauczycielach.", "Błąd", JOptionPane.ERROR_MESSAGE);
        }

        JTable table = new JTable(model);
        return new JScrollPane(table);
    }
}