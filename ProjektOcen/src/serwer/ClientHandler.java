package serwer;

import common.AuthenticationResponse;
import java.io.*;
import java.net.Socket;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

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
            logger.error("Błąd komunikacji z klientem: ", e);
        } finally {
            try {
                clientSocket.close();
                logger.info("Zakończono połączenie z klientem: " + clientSocket.getInetAddress());
            } catch (IOException e) {
                logger.error("Nie udało się zamknąć połączenia: ", e);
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

                    case "register":
                        handleRegister(in, out);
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

                    case "getStudentUsers":
                        handleGetStudentUsers(out);
                        break;

                    case "getTeacherUsers":
                        handleGetTeacherUsers(out);
                        break;

                    case "updateUserPassword":
                        handleUpdateUserPassword(in, out);
                        break;

                    case "deleteUser":
                        handleDeleteUser(in, out);
                        break;

                    default:
                        logger.warn("Nieznane żądanie: " + action);
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            logger.error("Błąd podczas obsługi klienta: ", e);
        }
    }

    // -------------------------- LOGIN --------------------------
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
            logger.info("Użytkownik zalogowany: " + username + " (id=" + user.getId() + ")");
        } else {
            out.writeObject(new AuthenticationResponse(false, null));
            out.flush();
            logger.warn("Nieudane logowanie: " + username);
        }
    }

    // -------------------------- GET TEACHER GRADES --------------------------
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

                // pobieramy 6 ocen (id, ocena, opis)
                String sqlG = """
                  SELECT id, ocena, IFNULL(opis,'') AS opis
                  FROM oceny
                  WHERE id_studenta=? AND id_przedmiotu=?
                  ORDER BY id ASC
                  LIMIT 6
                """;
                PreparedStatement pst = conn.prepareStatement(sqlG);
                pst.setInt(1, studentId);
                pst.setInt(2, subjectId);
                ResultSet rsG = pst.executeQuery();

                Object[] row = new Object[19];
                row[0] = studentLogin;

                int idx = 1;
                while (rsG.next() && idx <= 18) {
                    int gradeId = rsG.getInt("id");
                    int gradeVal = rsG.getInt("ocena");
                    String opis = rsG.getString("opis");

                    row[idx]   = gradeVal;
                    row[idx+1] = opis;
                    row[idx+2] = gradeId;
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
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleGetTeacherGrades:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // -------------------------- GET GRADES (STUDENT) --------------------------
    private void handleGetGrades(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String username = (String) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String sqlU = "SELECT id FROM uzytkownicy WHERE login=? AND typ_uzytkownika='student'";
            PreparedStatement pstU = conn.prepareStatement(sqlU);
            pstU.setString(1, username);
            ResultSet rsU = pstU.executeQuery();
            if (!rsU.next()) {
                out.writeObject(new Object[0][0]);
                out.flush();
                return;
            }
            int studentId = rsU.getInt("id");

            String sqlSubj = "SELECT id, nazwa_przedmiotu FROM przedmioty";
            Statement st = conn.createStatement();
            ResultSet rsSubj = st.executeQuery(sqlSubj);

            List<Object[]> result = new ArrayList<>();
            while (rsSubj.next()) {
                int sid = rsSubj.getInt("id");
                String subjName = rsSubj.getString("nazwa_przedmiotu");

                String sqlG = """
                  SELECT id, ocena, IFNULL(opis,'') AS opis
                  FROM oceny
                  WHERE id_studenta=? AND id_przedmiotu=?
                  ORDER BY id ASC
                  LIMIT 6
                """;
                PreparedStatement pstG = conn.prepareStatement(sqlG);
                pstG.setInt(1, studentId);
                pstG.setInt(2, sid);
                ResultSet rsG = pstG.executeQuery();

                Object[] row = new Object[19];
                row[0] = subjName;

                int idx = 1;
                while (rsG.next() && idx <= 18) {
                    int gradeId = rsG.getInt("id");
                    int gradeVal = rsG.getInt("ocena");
                    String opis = rsG.getString("opis");

                    row[idx]   = gradeVal;
                    row[idx+1] = opis;
                    row[idx+2] = gradeId;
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
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleGetGrades:", e);
            out.writeObject(new Object[0][0]);
            out.flush();
        }
    }

    // -------------------------- ADD GRADE --------------------------
    private void handleAddGrade(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String studentLogin = (String) in.readObject();
        int subjectId = in.readInt();
        double grade = (Double) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String sqlStud = "SELECT id FROM uzytkownicy WHERE login=? AND typ_uzytkownika='student'";
            PreparedStatement pstS = conn.prepareStatement(sqlStud);
            pstS.setString(1, studentLogin);
            ResultSet rsS = pstS.executeQuery();
            if (!rsS.next()) {
                out.writeObject(false);
                out.flush();
                return;
            }
            int studentId = rsS.getInt("id");

            // limit 6 ocen
            String sqlCount = "SELECT COUNT(*) FROM oceny WHERE id_studenta=? AND id_przedmiotu=?";
            PreparedStatement pstC = conn.prepareStatement(sqlCount);
            pstC.setInt(1, studentId);
            pstC.setInt(2, subjectId);
            ResultSet rsC = pstC.executeQuery();
            if (rsC.next()) {
                int cnt = rsC.getInt(1);
                if (cnt >= 6) {
                    out.writeObject(false);
                    out.flush();
                    return;
                }
            }

            String sqlIns = "INSERT INTO oceny (id_studenta, id_przedmiotu, ocena) VALUES (?, ?, ?)";
            PreparedStatement pstI = conn.prepareStatement(sqlIns);
            pstI.setInt(1, studentId);
            pstI.setInt(2, subjectId);
            pstI.setInt(3, (int) grade);
            pstI.executeUpdate();

            out.writeObject(true);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleAddGrade:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // -------------------------- EDIT GRADE BY ID --------------------------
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
            logger.error("Błąd SQL w handleEditGradeAndDescriptionById:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // -------------------------- DELETE GRADE BY ID --------------------------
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
            logger.error("Błąd SQL w handleDeleteGradeById:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // -------------------------- REGISTER --------------------------
    private void handleRegister(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String username = (String) in.readObject();
        String password = (String) in.readObject();
        String userType = (String) in.readObject();
        Integer subjectId = null;

        if ("nauczyciel".equals(userType)) {
            subjectId = (Integer) in.readObject();
        }
        logger.info("Rejestracja: " + username + ", type=" + userType + ", subjId=" + subjectId);

        try (Connection conn = DatabaseConnection.getConnection()) {
            String checkQ = "SELECT id FROM uzytkownicy WHERE login=?";
            PreparedStatement pstC = conn.prepareStatement(checkQ);
            pstC.setString(1, username);
            ResultSet rsC = pstC.executeQuery();
            if (rsC.next()) {
                out.writeObject(false);
                out.flush();
                logger.warn("Rejestracja nieudana: login zajęty " + username);
                return;
            }

            String sqlIns = """
              INSERT INTO uzytkownicy (login, haslo, typ_uzytkownika, id_przedmiotu)
              VALUES (?, ?, ?, ?)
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
            pstI.executeUpdate();

            out.writeObject(true);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleRegister:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // -------------------------- GET SUBJECTS --------------------------
    private void handleGetSubjects(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "SELECT nazwa_przedmiotu FROM przedmioty ORDER BY id ASC";
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(sql);

            List<String> subjects = new ArrayList<>();
            while (rs.next()) {
                subjects.add(rs.getString("nazwa_przedmiotu"));
            }
            out.writeObject(subjects);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleGetSubjects:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // -------------------------- GET SUBJECT ID --------------------------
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
            logger.error("Błąd SQL w handleGetSubjectId:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // -------------------------- GET SUBJECT NAME --------------------------
    private void handleGetSubjectName(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        int subjId = in.readInt();
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "SELECT nazwa_przedmiotu FROM przedmioty WHERE id=?";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setInt(1, subjId);
            ResultSet rs = pst.executeQuery();
            if (rs.next()) {
                out.writeObject(rs.getString("nazwa_przedmiotu"));
            } else {
                out.writeObject(null);
            }
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleGetSubjectName:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // -------------------------- GET STUDENT USERS --------------------------
    private void handleGetStudentUsers(ObjectOutputStream out) throws IOException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "SELECT login, haslo FROM uzytkownicy WHERE typ_uzytkownika='student'";
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(sql);

            List<String[]> students = new ArrayList<>();
            while (rs.next()) {
                students.add(new String[]{ rs.getString("login"), rs.getString("haslo") });
            }
            out.writeObject(students);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleGetStudentUsers:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // -------------------------- GET TEACHER USERS --------------------------
    private void handleGetTeacherUsers(ObjectOutputStream out) throws IOException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = """
              SELECT u.login, u.haslo, p.nazwa_przedmiotu
              FROM uzytkownicy u
              LEFT JOIN przedmioty p ON u.id_przedmiotu = p.id
              WHERE u.typ_uzytkownika='nauczyciel'
            """;
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(sql);

            List<String[]> teachers = new ArrayList<>();
            while (rs.next()) {
                String subj = rs.getString("nazwa_przedmiotu");
                if (subj == null) subj = "Brak";
                teachers.add(new String[]{ rs.getString("login"), rs.getString("haslo"), subj });
            }
            out.writeObject(teachers);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleGetTeacherUsers:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // -------------------------- UPDATE USER PASSWORD --------------------------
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
            logger.error("Błąd SQL w handleUpdateUserPassword:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // -------------------------- DELETE USER --------------------------
    private void handleDeleteUser(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String username = (String) in.readObject();
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "DELETE FROM uzytkownicy WHERE login=?";
            PreparedStatement pst = conn.prepareStatement(sql);
            pst.setString(1, username);
            int rows = pst.executeUpdate();

            out.writeObject(rows > 0);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleDeleteUser:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // -------------------------- authenticateUser --------------------------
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
                int id = rs.getInt("id");
                String userType = rs.getString("typ_uzytkownika");
                Integer subjId = (rs.getObject("id_przedmiotu") != null)
                        ? rs.getInt("id_przedmiotu")
                        : null;

                return new User(id, username, userType, subjId);
            }
        } catch (SQLException e) {
            logger.error("Błąd przy autentykacji:", e);
        }
        return null;
    }
}
