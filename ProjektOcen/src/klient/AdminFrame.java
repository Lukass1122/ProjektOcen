package klient;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.util.List;

/**
 * Panel Administratora:
 *  - Tabela [login, haslo, typ].
 *  - Dwuklik w kol.0 => UserInfoDialog(readOnly=false) => edycja danych usera.
 *  - Opcja usunięcia użytkownika poprzez menu kontekstowe.
 */
public class AdminFrame extends JFrame {
    private static final Logger logger = LogManager.getLogger(AdminFrame.class);

    private Client client;
    private JTable userTable;
    private DefaultTableModel tableModel;

    public AdminFrame(Client client) {
        this.client = client;
        setTitle("Panel Administratora");
        setSize(800, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initComponents();
        loadUsers();
        setVisible(true);
    }

    private void initComponents() {
        String[] cols = {"Login", "Hasło", "Typ"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        userTable = new JTable(tableModel);

        // Dwuklik => kol.0 => UserInfoDialog(readOnly=false)
        userTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount()==2 && SwingUtilities.isLeftMouseButton(e)) {
                    int row = userTable.getSelectedRow();
                    int col = userTable.getSelectedColumn();
                    if (row >= 0 && col==0) {
                        String login = (String) tableModel.getValueAt(row, 0);
                        if (login!=null) {
                            // Admin => readOnly=false => może edytować
                            new UserInfoDialog(AdminFrame.this, client, login, false);
                            loadUsers(); // Reload after editing
                        }
                    }
                }

                // Prawy klik => usunięcie użytkownika
                if (SwingUtilities.isRightMouseButton(e) && e.getClickCount() == 1) {
                    int row = userTable.rowAtPoint(e.getPoint());
                    if (row >= 0) {
                        userTable.setRowSelectionInterval(row, row);
                        showContextMenu(e, row);
                    }
                }
            }
        });

        JScrollPane scroll = new JScrollPane(userTable);
        add(scroll, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel();
        JButton logoutBtn = new JButton("Wyloguj");
        logoutBtn.addActionListener(e -> logout());
        bottomPanel.add(logoutBtn);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    private void loadUsers() {
        tableModel.setRowCount(0);
        try {
            // Pobierz listę studentów
            List<String[]> students = client.getStudentUsers();
            if (students != null) {
                for (String[] s : students) {
                    tableModel.addRow(new Object[]{ s[0], s[1], "student" });
                }
            }
            // Pobierz listę nauczycieli
            List<String[]> teachers = client.getTeacherUsers();
            if (teachers != null) {
                for (String[] t : teachers) {
                    // t[0] = login, t[1] = haslo, t[2] = nazwa_przedmiotu
                    tableModel.addRow(new Object[]{ t[0], t[1], "nauczyciel" });
                }
            }
            // Dodaj adminów jeśli istnieją (przykład)
            // Możesz dodać metodę getAdminUsers() w klasie Client jeśli potrzebujesz
        } catch (IOException | ClassNotFoundException ex) {
            logger.error("Błąd pobierania userów:", ex);
            JOptionPane.showMessageDialog(this,
                    "Błąd podczas pobierania listy użytkowników.",
                    "Błąd", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void showContextMenu(MouseEvent e, int row) {
        JPopupMenu contextMenu = new JPopupMenu();
        JMenuItem deleteItem = new JMenuItem("Usuń użytkownika");
        deleteItem.addActionListener(a -> {
            String username = (String) tableModel.getValueAt(row, 0);
            if (username != null && !username.equalsIgnoreCase("admin")) { // Nie usuwać admina
                int confirm = JOptionPane.showConfirmDialog(this,
                        "Czy na pewno usunąć użytkownika: " + username + "?",
                        "Potwierdzenie", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    try {
                        boolean success = client.deleteUser(username);
                        if (success) {
                            JOptionPane.showMessageDialog(this,
                                    "Użytkownik " + username + " został usunięty.",
                                    "Sukces", JOptionPane.INFORMATION_MESSAGE);
                            loadUsers();
                        } else {
                            JOptionPane.showMessageDialog(this,
                                    "Nie udało się usunąć użytkownika: " + username,
                                    "Błąd", JOptionPane.ERROR_MESSAGE);
                        }
                    } catch (IOException | ClassNotFoundException ex) {
                        logger.error("Błąd usuwania użytkownika:", ex);
                        JOptionPane.showMessageDialog(this,
                                "Błąd podczas usuwania użytkownika.",
                                "Błąd", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this,
                        "Nie można usunąć tego użytkownika.",
                        "Informacja", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        contextMenu.add(deleteItem);
        contextMenu.show(e.getComponent(), e.getX(), e.getY());
    }

    private void logout() {
        logger.info("Wylogowanie administratora.");
        try {
            client.close();
        } catch (IOException e) {
            logger.error("Błąd zamykania:", e);
        }
        dispose();
        new LoginFrame();
    }
}
