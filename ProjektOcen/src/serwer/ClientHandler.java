package serwer;

import common.AuthenticationResponse;
import java.io.*;
import java.net.Socket;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Kompletna klasa ClientHandler.
 * Obsługuje wszystkie akcje:
 *  - login, register,
 *  - getTeacherGrades, getGrades,
 *  - addGrade, editGradeAndDescriptionById, deleteGradeById,
 *  - getUserDetails, updateUserDetails,
 *  - getStudentUsers, getTeacherUsers,
 *  - getSubjects, getSubjectId, getSubjectName,
 *  - updateUserPassword, deleteUser,
 *  - authenticateUser (używane w handleLogin).
 */
public class ClientHandler implements Runnable {
    private static final Logger logger = LogManager.getLogger(ClientHandler.class);

    private Socket clientSocket;

    public ClientHandler(Socket socket) {
        this.clientSocket = socket;
    }

    @Override
    public void run() {
        try (
                ObjectOutputStream out = new ObjectOutputStream(clientSocket.getOutputStream());
                ObjectInputStream in = new ObjectInputStream(clientSocket.getInputStream());
        ) {
            logger.info("Obsługa klienta: " + clientSocket.getInetAddress());
            handleClient(in, out);
        } catch (IOException e) {
            logger.error("Błąd komunikacji z klientem:", e);
        } finally {
            try {
                clientSocket.close();
                logger.info("Zakończono połączenie: " + clientSocket.getInetAddress());
            } catch (IOException e) {
                logger.error("Nie udało się zamknąć połączenia:", e);
            }
        }
    }

    private void handleClient(ObjectInputStream in, ObjectOutputStream out) {
        try {
            while (true) {
                String action = (String) in.readObject();
                logger.info("Otrzymano akcję: " + action);

                switch (action) {
                    case "login":
                        handleLogin(in, out);
                        break;

                    case "register":
                        handleRegister(in, out);
                        break;

                    case "getTeacherGrades":
                        handleGetTeacherGrades(in, out);
                        break;

                    case "getGrades":
                        handleGetGrades(in, out);
                        break;

                    case "addGrade":
                        handleAddGrade(in, out);
                        break;

                    case "editGradeAndDescriptionById":
                        handleEditGradeAndDescriptionById(in, out);
                        break;

                    case "deleteGradeById":
                        handleDeleteGradeById(in, out);
                        break;

                    case "getUserDetails":
                        handleGetUserDetails(in, out);
                        break;

                    case "updateUserDetails":
                        handleUpdateUserDetails(in, out);
                        break;

                    case "deleteUser":
                        handleDeleteUser(in, out);
                        break;

                    case "getStudentUsers":
                        handleGetStudentUsers(out);
                        break;

                    case "getTeacherUsers":
                        handleGetTeacherUsers(out);
                        break;

                    case "getSubjects":
                        handleGetSubjects(out);
                        break;

                    case "getSubjectId":
                        handleGetSubjectId(in, out);
                        break;

                    case "getSubjectName":
                        handleGetSubjectName(in, out);
                        break;

                    case "updateUserPassword":
                        handleUpdateUserPassword(in, out);
                        break;

                    default:
                        logger.warn("Nieznana akcja: " + action);
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            logger.error("Błąd obsługi klienta:", e);
        }
    }

    // ========================= 1) handleLogin =========================
    private void handleLogin(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String username = (String) in.readObject();
        String password = (String) in.readObject();

        User user = authenticateUser(username, password);
        if (user != null) {
            AuthenticationResponse response = new AuthenticationResponse(true, user.getUserType(), user.getId(), user.getSubjectId());
            out.writeObject(response);
            out.flush();
            logger.info("Użytkownik " + username + " zalogowany jako " + user.getUserType());
        } else {
            AuthenticationResponse response = new AuthenticationResponse(false, null, 0, null);
            out.writeObject(response);
            out.flush();
            logger.warn("Niepoprawne dane logowania dla " + username);
        }
    }

    // ========================= 2) handleRegister =========================
    /**
     * Rejestracja z polami (imie, nazwisko, miejsce, telefon, pesel) + automatyczny album_nr.
     */
    private void handleRegister(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {

        String username = (String) in.readObject();
        String password = (String) in.readObject();
        String userType = (String) in.readObject();

        String imie = (String) in.readObject();
        String nazwisko = (String) in.readObject();
        String miejsce = (String) in.readObject();
        String telefon = (String) in.readObject();
        String pesel   = (String) in.readObject();

        Integer subjectId = null;
        if ("nauczyciel".equals(userType)) {
            subjectId = (Integer) in.readObject();
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Czy login wolny?
            String checkSql = "SELECT id FROM uzytkownicy WHERE login=?";
            PreparedStatement pstC = conn.prepareStatement(checkSql);
            pstC.setString(1, username);
            ResultSet rsC = pstC.executeQuery();
            if (rsC.next()) {
                out.writeObject(false);
                out.flush();
                logger.warn("Rejestracja: login zajęty=" + username);
                return;
            }

            // Generujemy unikalny album
            String albumNr = generateUniqueAlbum(conn);

            String sqlIns = """
              INSERT INTO uzytkownicy
                (login, haslo, typ_uzytkownika, id_przedmiotu,
                 imie, nazwisko, miejsce_zamieszkania,
                 telefon, pesel, album_nr)
              VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;
            PreparedStatement pstI = conn.prepareStatement(sqlIns);
            pstI.setString(1, username);
            pstI.setString(2, password);
            pstI.setString(3, userType);

            if ("nauczyciel".equals(userType) && subjectId != null) {
                pstI.setInt(4, subjectId);
            } else {
                pstI.setNull(4, Types.INTEGER);
            }

            pstI.setString(5, imie);
            pstI.setString(6, nazwisko);
            pstI.setString(7, miejsce);
            pstI.setString(8, telefon);
            pstI.setString(9, pesel);
            pstI.setString(10, albumNr);

            pstI.executeUpdate();

            out.writeObject(true);
            out.flush();
            logger.info("Rejestracja OK dla " + username);
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleRegister:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    private String generateUniqueAlbum(Connection conn) throws SQLException {
        Random rand = new Random();
        while (true) {
            int num = rand.nextInt(1_000_000);
            String album = String.format("%06d", num);
            String sql = "SELECT id FROM uzytkownicy WHERE album_nr=?";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, album);
            ResultSet rs = pst.executeQuery();
            if (!rs.next()) {
                return album;
            }
        }
    }

    // ========================= 3) handleGetTeacherGrades =========================
    /**
     * Dla nauczyciela: 19 kolumn => [studentLogin, grade1, desc1, id1, grade2, desc2, id2, ..., grade6, desc6, id6].
     */
    private void handleGetTeacherGrades(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        int teacherId = in.readInt();
        int subjectId = in.readInt();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String sqlStud = "SELECT u.id, u.login FROM uzytkownicy u " +
                    "JOIN oceny o ON u.id = o.id_studenta " +
                    "WHERE o.id_przedmiotu=? AND o.id_nauczyciela=?";
            PreparedStatement pstStud = conn.prepareStatement(sqlStud);
            pstStud.setInt(1, subjectId);
            pstStud.setInt(2, teacherId);
            ResultSet rsStud = pstStud.executeQuery();

            List<Object[]> result = new ArrayList<>();
            while (rsStud.next()) {
                int studentId = rsStud.getInt("id");
                String studentLogin = rsStud.getString("login");

                String gradesSql = """
                  SELECT id, ocena, IFNULL(opis,'') AS opis
                  FROM oceny
                  WHERE id_studenta=? AND id_przedmiotu=?
                  ORDER BY id ASC
                  LIMIT 6
                """;
                PreparedStatement pstGrades = conn.prepareStatement(gradesSql);
                pstGrades.setInt(1, studentId);
                pstGrades.setInt(2, subjectId);
                ResultSet rsGrades = pstGrades.executeQuery();

                Object[] row = new Object[19];
                row[0] = studentLogin;

                int idx = 1;
                for (int g = 0; g < 6; g++) {
                    if (rsGrades.next()) {
                        int gradeId = rsGrades.getInt("id");
                        int gradeVal = rsGrades.getInt("ocena");
                        String opis = rsGrades.getString("opis");

                        row[idx] = gradeVal;
                        row[idx + 1] = opis;
                        row[idx + 2] = gradeId;
                    } else {
                        // Uzupełnienie brakujących ocen wartościami domyślnymi
                        row[idx] = 0;   // gradeVal
                        row[idx + 1] = "";  // opis
                        row[idx + 2] = 0;   // gradeId
                    }
                    idx += 3;
                }
                result.add(row);
            }

            Object[][] data = new Object[result.size()][19];
            for (int i = 0; i < result.size(); i++) {
                data[i] = result.get(i);
            }
            out.writeObject(data);
            out.flush();
            logger.info("Wysłano teacherGrades: " + data.length + " wierszy.");
        } catch (SQLException e) {
            logger.error("Błąd w handleGetTeacherGrades:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // ========================= 4) handleGetGrades =========================
    /**
     * Dla studenta: 19 kolumn => [subjectName, grade1, desc1, id1, ..., grade6, desc6, id6].
     */
    private void handleGetGrades(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String username = (String) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Id studenta
            String studSql = "SELECT id FROM uzytkownicy WHERE login=? AND typ_uzytkownika='student'";
            PreparedStatement pstS = conn.prepareStatement(studSql);
            pstS.setString(1, username);
            ResultSet rsS = pstS.executeQuery();
            if (!rsS.next()) {
                out.writeObject(new Object[0][0]);
                out.flush();
                return;
            }
            int studentId = rsS.getInt("id");

            // Pobierz wszystkie przedmioty
            String subjSql = "SELECT id, nazwa_przedmiotu FROM przedmioty";
            Statement st = conn.createStatement();
            ResultSet rsSubj = st.executeQuery(subjSql);

            List<Object[]> result = new ArrayList<>();
            while (rsSubj.next()) {
                int subjId = rsSubj.getInt("id");
                String subjName = rsSubj.getString("nazwa_przedmiotu");

                String gradSql = """
                  SELECT id, ocena, IFNULL(opis,'') AS opis
                  FROM oceny
                  WHERE id_studenta=? AND id_przedmiotu=?
                  ORDER BY id ASC
                  LIMIT 6
                """;
                PreparedStatement pstG = conn.prepareStatement(gradSql);
                pstG.setInt(1, studentId);
                pstG.setInt(2, subjId);
                ResultSet rsG = pstG.executeQuery();

                Object[] row = new Object[19];
                row[0] = subjName;

                int idx = 1;
                for (int g = 0; g < 6; g++) {
                    if (rsG.next()) {
                        int gradeId = rsG.getInt("id");
                        int gradeVal = rsG.getInt("ocena");
                        String opis = rsG.getString("opis");

                        row[idx] = gradeVal;
                        row[idx + 1] = opis;
                        row[idx + 2] = gradeId;
                    } else {
                        // Uzupełnienie brakujących ocen wartościami domyślnymi
                        row[idx] = 0;   // gradeVal
                        row[idx + 1] = "";  // opis
                        row[idx + 2] = 0;   // gradeId
                    }
                    idx += 3;
                }
                result.add(row);
            }

            Object[][] data = new Object[result.size()][19];
            for (int i = 0; i < result.size(); i++) {
                data[i] = result.get(i);
            }
            out.writeObject(data);
            out.flush();
            logger.info("Wysłano studentGrades: " + data.length + " wierszy.");
        } catch (SQLException e) {
            logger.error("Błąd w handleGetGrades:", e);
            out.writeObject(new Object[0][0]);
            out.flush();
        }
    }

    // ========================= 5) handleAddGrade =========================
    private void handleAddGrade(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String studentLogin = (String) in.readObject();
        int subjectId = in.readInt();
        int gradeVal = in.readInt();
        int teacherId = in.readInt();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Znajdź studenta
            String sqlS = "SELECT id FROM uzytkownicy WHERE login=? AND typ_uzytkownika='student'";
            PreparedStatement pstS = conn.prepareStatement(sqlS);
            pstS.setString(1, studentLogin);
            ResultSet rsS = pstS.executeQuery();
            if (!rsS.next()) {
                out.writeObject(false);
                out.flush();
                return;
            }
            int studId = rsS.getInt("id");

            // Sprawdź przedmiot
            String sqlSubj = "SELECT id FROM przedmioty WHERE id=?";
            PreparedStatement pstSubj = conn.prepareStatement(sqlSubj);
            pstSubj.setInt(1, subjectId);
            ResultSet rsSubj = pstSubj.executeQuery();
            if (!rsSubj.next()) {
                out.writeObject(false);
                out.flush();
                return;
            }

            // Sprawdź nauczyciela
            String sqlTeach = "SELECT id FROM uzytkownicy WHERE id=? AND typ_uzytkownika='nauczyciel'";
            PreparedStatement pstT = conn.prepareStatement(sqlTeach);
            pstT.setInt(1, teacherId);
            ResultSet rsT = pstT.executeQuery();
            if (!rsT.next()) {
                out.writeObject(false);
                out.flush();
                return;
            }

            // Sprawdź liczbę ocen dla studenta i przedmiotu
            String sqlCount = "SELECT COUNT(*) FROM oceny WHERE id_studenta=? AND id_przedmiotu=?";
            PreparedStatement pstCount = conn.prepareStatement(sqlCount);
            pstCount.setInt(1, studId);
            pstCount.setInt(2, subjectId);
            ResultSet rsCount = pstCount.executeQuery();
            if (rsCount.next()) {
                int count = rsCount.getInt(1);
                if (count >= 6) {
                    out.writeObject(false);
                    out.flush();
                    return;
                }
            }

            // Dodaj ocenę
            String sqlIns = "INSERT INTO oceny (id_studenta, id_przedmiotu, id_nauczyciela, ocena, opis) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement pstI = conn.prepareStatement(sqlIns);
            pstI.setInt(1, studId);
            pstI.setInt(2, subjectId);
            pstI.setInt(3, teacherId);
            pstI.setInt(4, gradeVal);
            pstI.setString(5, ""); // Opis może być później edytowany
            pstI.executeUpdate();

            out.writeObject(true);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd w handleAddGrade:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // ========================= 6) handleEditGradeAndDescriptionById =========================
    private void handleEditGradeAndDescriptionById(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        int gradeId = in.readInt();
        int newGrade = in.readInt();
        String newDesc = (String) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "UPDATE oceny SET ocena=?, opis=? WHERE id=? LIMIT 1";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setInt(1, newGrade);
            pst.setString(2, newDesc);
            pst.setInt(3, gradeId);

            int rows = pst.executeUpdate();
            out.writeObject(rows > 0);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd w handleEditGradeAndDescriptionById:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // ========================= 7) handleDeleteGradeById =========================
    private void handleDeleteGradeById(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        int gradeId = in.readInt();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "DELETE FROM oceny WHERE id=? LIMIT 1";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setInt(1, gradeId);
            int rows = pst.executeUpdate();

            out.writeObject(rows > 0);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd w handleDeleteGradeById:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // ========================= 8) handleGetUserDetails =========================
    private void handleGetUserDetails(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String login = (String) in.readObject();
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = """
              SELECT imie, nazwisko, miejsce_zamieszkania,
                     telefon, pesel, album_nr
              FROM uzytkownicy
              WHERE login=?
            """;
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, login);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                Object[] details = new Object[6];
                details[0] = rs.getString("imie");
                details[1] = rs.getString("nazwisko");
                details[2] = rs.getString("miejsce_zamieszkania");
                details[3] = rs.getString("telefon");
                details[4] = rs.getString("pesel");
                details[5] = rs.getString("album_nr");

                out.writeObject(details);
                out.flush();
            } else {
                out.writeObject(null);
                out.flush();
            }
        } catch (SQLException e) {
            logger.error("Błąd w handleGetUserDetails:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // ========================= 9) handleUpdateUserDetails =========================
    private void handleUpdateUserDetails(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String login = (String) in.readObject();
        String imie = (String) in.readObject();
        String nazwisko = (String) in.readObject();
        String miejsce = (String) in.readObject();
        String telefon = (String) in.readObject();
        String pesel = (String) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = """
              UPDATE uzytkownicy
              SET imie=?, nazwisko=?, miejsce_zamieszkania=?,
                  telefon=?, pesel=?
              WHERE login=?
              LIMIT 1
            """;
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, imie);
            pst.setString(2, nazwisko);
            pst.setString(3, miejsce);
            pst.setString(4, telefon);
            pst.setString(5, pesel);
            pst.setString(6, login);

            int rows = pst.executeUpdate();
            out.writeObject(rows > 0);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd handleUpdateUserDetails:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // ========================= 10) handleDeleteUser =========================
    private void handleDeleteUser(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String user = (String) in.readObject();
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "DELETE FROM uzytkownicy WHERE login=?";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, user);
            int rows = pst.executeUpdate();
            out.writeObject(rows > 0);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd handleDeleteUser:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // ========================= 11) handleGetStudentUsers =========================
    private void handleGetStudentUsers(ObjectOutputStream out) throws IOException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "SELECT login, haslo FROM uzytkownicy WHERE typ_uzytkownika='student'";
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(sql);

            List<String[]> list = new ArrayList<>();
            while (rs.next()) {
                list.add(new String[]{ rs.getString("login"), rs.getString("haslo") });
            }
            out.writeObject(list);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd handleGetStudentUsers:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // ========================= 12) handleGetTeacherUsers =========================
    private void handleGetTeacherUsers(ObjectOutputStream out) throws IOException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = """
              SELECT u.login, u.haslo, p.nazwa_przedmiotu
              FROM uzytkownicy u
              LEFT JOIN przedmioty p ON u.id_przedmiotu=p.id
              WHERE u.typ_uzytkownika='nauczyciel'
            """;
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(sql);

            List<String[]> list = new ArrayList<>();
            while (rs.next()) {
                String login = rs.getString("login");
                String haslo = rs.getString("haslo");
                String subj = rs.getString("nazwa_przedmiotu");
                if (subj == null) subj = "Brak";
                list.add(new String[]{ login, haslo, subj });
            }
            out.writeObject(list);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd handleGetTeacherUsers:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // ========================= 13) handleGetSubjects =========================
    private void handleGetSubjects(ObjectOutputStream out)
            throws IOException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "SELECT nazwa_przedmiotu FROM przedmioty";
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(sql);

            List<String> subjs = new ArrayList<>();
            while (rs.next()) {
                subjs.add(rs.getString("nazwa_przedmiotu"));
            }
            out.writeObject(subjs);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd handleGetSubjects:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // ========================= 14) handleGetSubjectId =========================
    private void handleGetSubjectId(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String subjName = (String) in.readObject();
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "SELECT id FROM przedmioty WHERE nazwa_przedmiotu=?";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, subjName);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                out.writeObject(rs.getInt("id"));
            } else {
                out.writeObject(null);
            }
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd handleGetSubjectId:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // ========================= 15) handleGetSubjectName =========================
    private void handleGetSubjectName(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        int subjectId = in.readInt();
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "SELECT nazwa_przedmiotu FROM przedmioty WHERE id=?";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setInt(1, subjectId);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                out.writeObject(rs.getString("nazwa_przedmiotu"));
            } else {
                out.writeObject(null);
            }
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd handleGetSubjectName:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // ========================= 16) handleUpdateUserPassword =========================
    private void handleUpdateUserPassword(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String username = (String) in.readObject();
        String newPass  = (String) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "UPDATE uzytkownicy SET haslo=? WHERE login=?";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, newPass);
            pst.setString(2, username);
            int rows = pst.executeUpdate();

            out.writeObject(rows > 0);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd handleUpdateUserPassword:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // ========================= 17) authenticateUser (pomocnicza) =========================
    private User authenticateUser(String username, String password) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = """
              SELECT id, typ_uzytkownika, id_przedmiotu, imie, nazwisko, miejsce_zamieszkania, telefon, pesel, album_nr
              FROM uzytkownicy
              WHERE login=? AND haslo=?
            """;
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, username);
            pst.setString(2, password);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                int uid = rs.getInt("id");
                String userType = rs.getString("typ_uzytkownika");
                Integer sid = (rs.getObject("id_przedmiotu") != null) ? rs.getInt("id_przedmiotu") : null;
                String imie = rs.getString("imie");
                String nazwisko = rs.getString("nazwisko");
                String miejsceZamieszkania = rs.getString("miejsce_zamieszkania");
                String telefon = rs.getString("telefon");
                String pesel = rs.getString("pesel");
                String albumNr = rs.getString("album_nr");

                return new User(uid, username, userType, sid, imie, nazwisko, miejsceZamieszkania, telefon, pesel, albumNr);
            }
        } catch (SQLException e) {
            logger.error("Błąd przy autentykacji:", e);
        }
        return null;
    }
}
