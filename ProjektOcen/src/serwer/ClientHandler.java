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
 * Finalny, kompletny kod ClientHandler,
 * z obsługą:
 *  - login, register,
 *  - getGrades (z teacherLogin),
 *  - getTeacherGrades,
 *  - addGrade, editGradeAndDescriptionById, deleteGradeById,
 *  - getUserDetails, updateUserDetails,
 *  - getStudentUsers, getTeacherUsers,
 *  - getSubjects, getSubjectId, getSubjectName,
 *  - updateUserPassword, deleteUser,
 *  - authenticateUser.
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
            logger.info("Rozpoczęto obsługę klienta: " + clientSocket.getInetAddress());
            handleClient(in, out);
        } catch (IOException e) {
            logger.error("Błąd komunikacji z klientem:", e);
        } finally {
            try {
                clientSocket.close();
                logger.info("Zakończono połączenie z klientem: " + clientSocket.getInetAddress());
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
                        handleGetSubjects(in, out);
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
            logger.error("Błąd podczas obsługi klienta:", e);
        }
    }

    // ======================== LOGIN ============================
    private void handleLogin(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String username = (String) in.readObject();
        String password = (String) in.readObject();

        User user = authenticateUser(username, password);
        if (user != null) {
            out.writeObject(new AuthenticationResponse(true, user.getUserType()));
            out.flush();

            out.writeInt(user.getId());
            out.flush();

            if (user.getSubjectId() != null) {
                out.writeObject(user.getSubjectId());
            } else {
                out.writeObject(null);
            }
            out.flush();
        } else {
            out.writeObject(new AuthenticationResponse(false, null));
            out.flush();
        }
    }

    // ======================== REGISTER =========================
    /**
     * Rejestracja z polami imie, nazwisko, miejsce, telefon, pesel,
     * plus generowanie album_nr (6 cyfr).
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
                logger.warn("Rejestracja - login zajęty: " + username);
                return;
            }

            // Generujemy album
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
            logger.info("Zarejestrowano nowego usera: " + username);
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

    // ======================== GET GRADES (dla studenta) =========================
    /**
     * Zwraca 8 kolumn: [ teacherLogin, subjectName, g1..g6 ]
     */
    private void handleGetGrades(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {

        String studentLogin = (String) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Znajdź ID studenta
            String sqlStud = """
              SELECT id
              FROM uzytkownicy
              WHERE login=? AND typ_uzytkownika='student'
            """;
            PreparedStatement pstS = conn.prepareStatement(sqlStud);
            pstS.setString(1, studentLogin);
            ResultSet rsS = pstS.executeQuery();
            if (!rsS.next()) {
                out.writeObject(new Object[0][0]);
                out.flush();
                return;
            }
            int studentId = rsS.getInt("id");

            // Join przedmioty + nauczyciel
            String sqlJoin = """
              SELECT p.id AS pid,
                     p.nazwa_przedmiotu AS subjName,
                     u.login AS teacherLogin
              FROM przedmioty p
              LEFT JOIN uzytkownicy u
                ON u.id_przedmiotu=p.id
                AND u.typ_uzytkownika='nauczyciel'
            """;
            Statement st = conn.createStatement();
            ResultSet rsJoin = st.executeQuery(sqlJoin);

            List<Object[]> result = new ArrayList<>();

            while (rsJoin.next()) {
                int subjectId = rsJoin.getInt("pid");
                String subjectName = rsJoin.getString("subjName");
                String teacherLogin = rsJoin.getString("teacherLogin");
                if (teacherLogin == null) teacherLogin = "Brak-nauczyciela";

                // do 6 ocen
                String sqlGrades = """
                  SELECT ocena
                  FROM oceny
                  WHERE id_studenta=? AND id_przedmiotu=?
                  ORDER BY id ASC
                  LIMIT 6
                """;
                PreparedStatement pstG = conn.prepareStatement(sqlGrades);
                pstG.setInt(1, studentId);
                pstG.setInt(2, subjectId);
                ResultSet rsG = pstG.executeQuery();

                Object[] row = new Object[8];
                row[0] = teacherLogin;
                row[1] = subjectName;

                int idx = 2;
                while (rsG.next() && idx<=7) {
                    row[idx] = rsG.getInt("ocena");
                    idx++;
                }

                result.add(row);
            }

            Object[][] data = new Object[result.size()][8];
            for (int i=0; i<result.size(); i++) {
                data[i] = result.get(i);
            }

            out.writeObject(data);
            out.flush();

        } catch (SQLException e) {
            logger.error("Błąd w handleGetGrades:", e);
            out.writeObject(new Object[0][0]);
            out.flush();
        }
    }

    // ======================== GET TEACHER GRADES =========================
    /**
     * Zwraca 7 kolumn: [studentLogin, g1..g6].
     */
    private void handleGetTeacherGrades(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        int teacherId = in.readInt();
        int subjectId = in.readInt();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String sqlStud = "SELECT id, login FROM uzytkownicy WHERE typ_uzytkownika='student'";
            Statement st = conn.createStatement();
            ResultSet rsStud = st.executeQuery(sqlStud);

            List<Object[]> result = new ArrayList<>();
            while (rsStud.next()) {
                int studentId = rsStud.getInt("id");
                String studentLogin = rsStud.getString("login");

                String sqlG = """
                  SELECT ocena
                  FROM oceny
                  WHERE id_studenta=? AND id_przedmiotu=?
                  ORDER BY id ASC
                  LIMIT 6
                """;
                PreparedStatement pstG = conn.prepareStatement(sqlG);
                pstG.setInt(1, studentId);
                pstG.setInt(2, subjectId);
                ResultSet rsG = pstG.executeQuery();

                Object[] row = new Object[7];
                row[0] = studentLogin; // student
                int idx=1;
                while (rsG.next() && idx<=6) {
                    row[idx] = rsG.getInt("ocena");
                    idx++;
                }
                result.add(row);
            }

            Object[][] data = new Object[result.size()][7];
            for (int i=0; i<result.size(); i++) {
                data[i] = result.get(i);
            }
            out.writeObject(data);
            out.flush();

        } catch (SQLException e) {
            logger.error("Błąd w handleGetTeacherGrades:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // ======================== ADD GRADE =========================
    private void handleAddGrade(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String studentLogin = (String) in.readObject();
        int subjectId = in.readInt();
        double gradeVal = (Double) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Szukamy ID studenta
            String sqlS = "SELECT id FROM uzytkownicy WHERE login=? AND typ_uzytkownika='student'";
            PreparedStatement pstS = conn.prepareStatement(sqlS);
            pstS.setString(1, studentLogin);
            ResultSet rsS = pstS.executeQuery();
            if (!rsS.next()) {
                out.writeObject(false);
                out.flush();
                return;
            }
            int studentId = rsS.getInt("id");

            // Sprawdź, czy student nie ma już 6 ocen
            String sqlC = "SELECT COUNT(*) FROM oceny WHERE id_studenta=? AND id_przedmiotu=?";
            PreparedStatement pstC = conn.prepareStatement(sqlC);
            pstC.setInt(1, studentId);
            pstC.setInt(2, subjectId);
            ResultSet rsC = pstC.executeQuery();
            if (rsC.next()) {
                int count = rsC.getInt(1);
                if (count >= 6) {
                    out.writeObject(false);
                    out.flush();
                    return;
                }
            }

            // Dodaj ocenę (bez opisu)
            String sqlI = "INSERT INTO oceny (id_studenta, id_przedmiotu, ocena) VALUES (?, ?, ?)";
            PreparedStatement pstI = conn.prepareStatement(sqlI);
            pstI.setInt(1, studentId);
            pstI.setInt(2, subjectId);
            pstI.setInt(3, (int) gradeVal);
            pstI.executeUpdate();

            out.writeObject(true);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd w handleAddGrade:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // ======================== EDIT GRADE BY ID =========================
    /**
     * Edytuje ocenę i opis, wyszukując w tabeli oceny po id (klucz główny).
     */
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
            out.writeObject(rows>0);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd w handleEditGradeAndDescriptionById:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // ======================== DELETE GRADE BY ID =========================
    private void handleDeleteGradeById(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        int gradeId = in.readInt();
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "DELETE FROM oceny WHERE id=? LIMIT 1";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setInt(1, gradeId);
            int rows = pst.executeUpdate();
            out.writeObject(rows>0);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd w handleDeleteGradeById:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // ======================== GET USER DETAILS =========================
    /**
     * Zwraca [imie, nazwisko, miejsce_zamieszkania, telefon, pesel, album_nr].
     */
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

    // ======================== UPDATE USER DETAILS =========================
    /**
     * Edycja [imie, nazwisko, miejsce_zamieszkania, telefon, pesel] użytkownika (po loginie).
     */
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
            out.writeObject(rows>0);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd w handleUpdateUserDetails:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // ======================== DELETE USER =========================
    private void handleDeleteUser(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String user = (String) in.readObject();
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "DELETE FROM uzytkownicy WHERE login=?";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, user);
            int rows = pst.executeUpdate();
            out.writeObject(rows>0);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd w handleDeleteUser:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // ======================== GET STUDENT USERS =========================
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
            logger.error("Błąd w handleGetStudentUsers:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // ======================== GET TEACHER USERS =========================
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
                String subj  = rs.getString("nazwa_przedmiotu");
                if (subj==null) subj="Brak";
                list.add(new String[]{ login, haslo, subj });
            }
            out.writeObject(list);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd w handleGetTeacherUsers:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // ======================== GET SUBJECTS, GET SUBJECT ID, GET SUBJECT NAME =========================
    private void handleGetSubjects(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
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
            logger.error("Błąd w handleGetSubjects:", e);
            out.writeObject(null);
            out.flush();
        }
    }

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
            logger.error("Błąd w handleGetSubjectId:", e);
            out.writeObject(null);
            out.flush();
        }
    }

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
            logger.error("Błąd w handleGetSubjectName:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // ======================== UPDATE USER PASSWORD =========================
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
            out.writeObject(rows>0);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd w handleUpdateUserPassword:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // ======================== authenticateUser =========================
    private User authenticateUser(String username, String password) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = """
              SELECT id, typ_uzytkownika, id_przedmiotu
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
                Integer sid = (rs.getObject("id_przedmiotu") != null)
                        ? rs.getInt("id_przedmiotu")
                        : null;
                return new User(uid, username, userType, sid);
            }
        } catch (SQLException e) {
            logger.error("Błąd przy autentykacji:", e);
        }
        return null;
    }
}
