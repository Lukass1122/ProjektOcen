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
                    case "getGrades":
                        handleGetGrades(in, out);
                        break;
                    case "getTeacherGrades":
                        handleGetTeacherGrades(in, out);
                        break;
                    case "addGrade":
                        handleAddGrade(in, out);
                        break;
                    case "editGradeAndDescription":
                        handleEditGradeAndDescription(in, out);
                        break;
                    case "deleteSpecificGrade":
                        handleDeleteSpecificGrade(in, out);
                        break;
                    case "register":
                        handleRegister(in, out);
                        break;
                    case "getSubjectName":
                        handleGetSubjectName(in, out);
                        break;
                    case "getSubjectId":
                        handleGetSubjectId(in, out);
                        break;
                    case "getSubjects":
                        handleGetSubjects(in, out);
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

    // =============================================================
    // 1) LOGIN
    // =============================================================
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

            logger.info("Zalogowano pomyślnie: " + username
                    + " (userId=" + user.getId() + ", subjectId=" + user.getSubjectId() + ")");
        } else {
            out.writeObject(new AuthenticationResponse(false, null));
            out.flush();
            logger.warn("Nieudane logowanie: " + username);
        }
    }

    // =============================================================
    // 2) GET TEACHER GRADES (maks 6 ocen + opis)
    // =============================================================
    private void handleGetTeacherGrades(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {

        int teacherId = in.readInt();
        int subjectId = in.readInt();
        logger.info("handleGetTeacherGrades(teacherId=" + teacherId + ", subjectId=" + subjectId + ")");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String studentsSql = "SELECT id, login FROM uzytkownicy WHERE typ_uzytkownika='student'";
            Statement st = conn.createStatement();
            ResultSet rsStudents = st.executeQuery(studentsSql);

            List<Object[]> result = new ArrayList<>();
            while (rsStudents.next()) {
                int studentId = rsStudents.getInt("id");
                String studentLogin = rsStudents.getString("login");

                String gradesSql = "SELECT ocena, IFNULL(opis, '') AS opis "
                        + "FROM oceny "
                        + "WHERE id_studenta=? AND id_przedmiotu=? "
                        + "ORDER BY id ASC LIMIT 6";
                PreparedStatement pst = conn.prepareStatement(gradesSql);
                pst.setInt(1, studentId);
                pst.setInt(2, subjectId);
                ResultSet rsGrades = pst.executeQuery();

                // [studentLogin, g1,desc1, g2,desc2, ..., g6,desc6] => 13 elementów
                Object[] row = new Object[13];
                row[0] = studentLogin;
                int idx = 1;
                while (rsGrades.next() && idx <= 11) {
                    int gradeValue = rsGrades.getInt("ocena");
                    String gradeDesc = rsGrades.getString("opis");
                    row[idx] = gradeValue;
                    row[idx + 1] = gradeDesc;
                    idx += 2;
                }
                result.add(row);
            }

            Object[][] data = new Object[result.size()][13];
            for (int i = 0; i < result.size(); i++) {
                data[i] = result.get(i);
            }

            out.writeObject(data);
            out.flush();
            logger.info("Wysłano oceny do teacherId=" + teacherId + ", subjectId=" + subjectId);
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleGetTeacherGrades:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // =============================================================
    // 3) GET GRADES (dla studenta) - maks 6 ocen + opis / przedmiot
    // =============================================================
    private void handleGetGrades(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {

        String username = (String) in.readObject();
        logger.info("handleGetGrades(username=" + username + ")");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String userSql = "SELECT id FROM uzytkownicy WHERE login=? AND typ_uzytkownika='student'";
            PreparedStatement userPst = conn.prepareStatement(userSql);
            userPst.setString(1, username);
            ResultSet rsUser = userPst.executeQuery();
            if (!rsUser.next()) {
                out.writeObject(new Object[0][0]);
                out.flush();
                logger.warn("Nie znaleziono studenta: " + username);
                return;
            }
            int studentId = rsUser.getInt("id");

            String subjSql = "SELECT id, nazwa_przedmiotu FROM przedmioty";
            Statement st = conn.createStatement();
            ResultSet rsSubj = st.executeQuery(subjSql);

            List<Object[]> result = new ArrayList<>();
            while (rsSubj.next()) {
                int sid = rsSubj.getInt("id");
                String subjName = rsSubj.getString("nazwa_przedmiotu");

                String gradesSql = "SELECT ocena, IFNULL(opis, '') AS opis "
                        + "FROM oceny "
                        + "WHERE id_studenta=? AND id_przedmiotu=? "
                        + "ORDER BY id ASC LIMIT 6";
                PreparedStatement pst = conn.prepareStatement(gradesSql);
                pst.setInt(1, studentId);
                pst.setInt(2, sid);
                ResultSet rsGrades = pst.executeQuery();

                Object[] row = new Object[13];
                row[0] = subjName;
                int idx = 1;
                while (rsGrades.next() && idx <= 11) {
                    int gradeVal = rsGrades.getInt("ocena");
                    String gradeDesc = rsGrades.getString("opis");
                    row[idx] = gradeVal;
                    row[idx + 1] = gradeDesc;
                    idx += 2;
                }
                result.add(row);
            }

            Object[][] data = new Object[result.size()][13];
            for (int i = 0; i < result.size(); i++) {
                data[i] = result.get(i);
            }

            out.writeObject(data);
            out.flush();
            logger.info("Wysłano listę ocen studenta=" + username);

        } catch (SQLException e) {
            logger.error("Błąd SQL w handleGetGrades:", e);
            out.writeObject(new Object[0][0]);
            out.flush();
        }
    }

    // =============================================================
    // 4) EDIT GRADE AND DESCRIPTION (podwójne kliknięcie w TeacherFrame)
    // =============================================================
    private void handleEditGradeAndDescription(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {

        String studentLogin = (String) in.readObject();
        String oldGrade = (String) in.readObject();
        String newGrade = (String) in.readObject();
        String description = (String) in.readObject();

        logger.info("handleEditGradeAndDescription(stud=" + studentLogin
                + ", oldGrade=" + oldGrade + ", newGrade=" + newGrade
                + ", desc=" + description + ")");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String studentQuery = "SELECT id FROM uzytkownicy WHERE login=? AND typ_uzytkownika='student'";
            PreparedStatement studentStmt = conn.prepareStatement(studentQuery);
            studentStmt.setString(1, studentLogin);
            ResultSet studentRs = studentStmt.executeQuery();

            if (!studentRs.next()) {
                out.writeObject(false);
                out.flush();
                logger.warn("Nie znaleziono studenta: " + studentLogin);
                return;
            }
            int studentId = studentRs.getInt("id");

            String sql = "UPDATE oceny SET ocena=?, opis=? "
                    + "WHERE id_studenta=? AND ocena=? LIMIT 1";
            PreparedStatement updateStmt = conn.prepareStatement(sql);
            updateStmt.setString(1, newGrade);
            updateStmt.setString(2, description);
            updateStmt.setInt(3, studentId);
            updateStmt.setString(4, oldGrade);

            int rowsUpdated = updateStmt.executeUpdate();
            if (rowsUpdated > 0) {
                out.writeObject(true);
                out.flush();
                logger.info("Zaktualizowano ocenę " + oldGrade + "->" + newGrade
                        + " z opisem, stud=" + studentLogin);
            } else {
                out.writeObject(false);
                out.flush();
                logger.warn("Nie udało się zaktualizować oceny " + oldGrade
                        + " dla studenta=" + studentLogin);
            }
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleEditGradeAndDescription:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // =============================================================
    // 5) ADD GRADE
    // =============================================================
    private void handleAddGrade(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String studentLogin = (String) in.readObject();
        int subjectId = in.readInt();
        double grade = (Double) in.readObject();

        logger.info("handleAddGrade(stud=" + studentLogin
                + ", subj=" + subjectId + ", grade=" + grade + ")");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String studentQuery = "SELECT id FROM uzytkownicy WHERE login=? AND typ_uzytkownika='student'";
            PreparedStatement studentStmt = conn.prepareStatement(studentQuery);
            studentStmt.setString(1, studentLogin);
            ResultSet studentRs = studentStmt.executeQuery();

            if (!studentRs.next()) {
                out.writeObject(false);
                out.flush();
                logger.warn("Brak studenta: " + studentLogin);
                return;
            }
            int studentId = studentRs.getInt("id");

            // (Ograniczenie do 6 ocen)
            String countQuery = "SELECT COUNT(*) FROM oceny WHERE id_studenta=? AND id_przedmiotu=?";
            PreparedStatement countStmt = conn.prepareStatement(countQuery);
            countStmt.setInt(1, studentId);
            countStmt.setInt(2, subjectId);
            ResultSet countRs = countStmt.executeQuery();
            if (countRs.next()) {
                int count = countRs.getInt(1);
                if (count >= 6) {
                    out.writeObject(false);
                    out.flush();
                    logger.warn("Student " + studentLogin
                            + " ma już 6 ocen z przedmiotu=" + subjectId);
                    return;
                }
            }

            String insertQuery = "INSERT INTO oceny (id_studenta, id_przedmiotu, ocena) VALUES (?, ?, ?)";
            PreparedStatement insertStmt = conn.prepareStatement(insertQuery);
            insertStmt.setInt(1, studentId);
            insertStmt.setInt(2, subjectId);
            insertStmt.setInt(3, (int) grade);
            insertStmt.executeUpdate();

            out.writeObject(true);
            out.flush();
            logger.info("Dodano ocenę " + grade + " stud=" + studentLogin
                    + " subj=" + subjectId);

        } catch (SQLException e) {
            logger.error("Błąd SQL w handleAddGrade:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // =============================================================
    // 6) DELETE SPECIFIC GRADE
    // =============================================================
    private void handleDeleteSpecificGrade(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String studentLogin = (String) in.readObject();
        int subjectId = in.readInt();
        double grade = (Double) in.readObject();

        logger.info("handleDeleteSpecificGrade(stud=" + studentLogin
                + ", subj=" + subjectId + ", grade=" + grade + ")");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String studentQuery = "SELECT id FROM uzytkownicy WHERE login=? AND typ_uzytkownika='student'";
            PreparedStatement stmt = conn.prepareStatement(studentQuery);
            stmt.setString(1, studentLogin);
            ResultSet rs = stmt.executeQuery();

            if (!rs.next()) {
                out.writeObject(false);
                out.flush();
                logger.warn("Nie znaleziono studenta: " + studentLogin);
                return;
            }
            int studentId = rs.getInt("id");

            String deleteQuery = "DELETE FROM oceny "
                    + "WHERE id_studenta=? AND id_przedmiotu=? AND ocena=? LIMIT 1";
            PreparedStatement delStmt = conn.prepareStatement(deleteQuery);
            delStmt.setInt(1, studentId);
            delStmt.setInt(2, subjectId);
            delStmt.setInt(3, (int) grade);

            int rows = delStmt.executeUpdate();
            if (rows > 0) {
                out.writeObject(true);
                out.flush();
                logger.info("Usunięto ocenę=" + grade
                        + " stud=" + studentLogin);
            } else {
                out.writeObject(false);
                out.flush();
                logger.warn("Nie znaleziono oceny do usunięcia");
            }
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleDeleteSpecificGrade:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // =============================================================
    // 7) REGISTER (rejestracja)
    // =============================================================
    private void handleRegister(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String username = (String) in.readObject();
        String password = (String) in.readObject();
        String userType = (String) in.readObject();
        Integer subjectId = null;

        if ("nauczyciel".equals(userType)) {
            subjectId = (Integer) in.readObject();
        }

        logger.info("handleRegister(u=" + username + ", type=" + userType
                + ", subjectId=" + subjectId + ")");

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Sprawdzamy, czy login nie zajęty
            String checkQuery = "SELECT id FROM uzytkownicy WHERE login=?";
            PreparedStatement checkStmt = conn.prepareStatement(checkQuery);
            checkStmt.setString(1, username);
            ResultSet rs = checkStmt.executeQuery();
            if (rs.next()) {
                out.writeObject(false);
                out.flush();
                logger.warn("Rejestracja nieudana, login zajęty: " + username);
                return;
            }

            // Dodajemy usera
            String insertQuery = "INSERT INTO uzytkownicy "
                    + "(login, haslo, typ_uzytkownika, id_przedmiotu) "
                    + "VALUES (?, ?, ?, ?)";
            PreparedStatement insertStmt = conn.prepareStatement(insertQuery);
            insertStmt.setString(1, username);
            insertStmt.setString(2, password);
            insertStmt.setString(3, userType);
            if ("nauczyciel".equals(userType) && subjectId != null) {
                insertStmt.setInt(4, subjectId);
            } else {
                insertStmt.setNull(4, Types.INTEGER);
            }
            insertStmt.executeUpdate();

            out.writeObject(true);
            out.flush();
            logger.info("Użytkownik zarejestrowany: " + username
                    + " jako " + userType);

        } catch (SQLException e) {
            logger.error("Błąd SQL w handleRegister:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // =============================================================
    // 8) GET SUBJECT NAME, GET SUBJECT ID, GET SUBJECTS
    // =============================================================
    private void handleGetSubjectName(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        int subjectId = in.readInt();
        logger.info("handleGetSubjectName(" + subjectId + ")");
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT nazwa_przedmiotu FROM przedmioty WHERE id=?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, subjectId);
            ResultSet rs = stmt.executeQuery();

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

    private void handleGetSubjectId(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String subjectName = (String) in.readObject();
        logger.info("handleGetSubjectId(" + subjectName + ")");
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT id FROM przedmioty WHERE nazwa_przedmiotu=?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, subjectName);
            ResultSet rs = stmt.executeQuery();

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

    private void handleGetSubjects(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        logger.info("handleGetSubjects()");
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "SELECT nazwa_przedmiotu FROM przedmioty";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql);

            List<String> subjects = new ArrayList<>();
            while (rs.next()) {
                subjects.add(rs.getString("nazwa_przedmiotu"));
            }

            out.writeObject(subjects);
            out.flush();
            logger.info("Zwrócono listę przedmiotów: " + subjects.size());
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleGetSubjects:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // =============================================================
    // 9) GET STUDENT USERS, GET TEACHER USERS
    // =============================================================
    private void handleGetStudentUsers(ObjectOutputStream out) throws IOException {
        logger.info("handleGetStudentUsers()");
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT login, haslo FROM uzytkownicy WHERE typ_uzytkownika='student'";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            List<String[]> students = new ArrayList<>();
            while (rs.next()) {
                students.add(new String[] {
                        rs.getString("login"),
                        rs.getString("haslo")
                });
            }

            out.writeObject(students);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleGetStudentUsers:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    private void handleGetTeacherUsers(ObjectOutputStream out) throws IOException {
        logger.info("handleGetTeacherUsers()");
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "SELECT u.login, u.haslo, p.nazwa_przedmiotu "
                    + "FROM uzytkownicy u "
                    + "LEFT JOIN przedmioty p ON u.id_przedmiotu=p.id "
                    + "WHERE u.typ_uzytkownika='nauczyciel'";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(sql);

            List<String[]> teachers = new ArrayList<>();
            while (rs.next()) {
                String login = rs.getString("login");
                String haslo = rs.getString("haslo");
                String przedmiot = rs.getString("nazwa_przedmiotu");
                if (przedmiot == null) przedmiot = "Brak przedmiotu";
                teachers.add(new String[] { login, haslo, przedmiot });
            }

            out.writeObject(teachers);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleGetTeacherUsers:", e);
            out.writeObject(null);
            out.flush();
        }
    }

    // =============================================================
    // 10) UPDATE USER PASSWORD, DELETE USER
    // =============================================================
    private void handleUpdateUserPassword(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String username = (String) in.readObject();
        String newPass = (String) in.readObject();

        logger.info("handleUpdateUserPassword(username=" + username + ")");

        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "UPDATE uzytkownicy SET haslo=? WHERE login=?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, newPass);
            stmt.setString(2, username);

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                out.writeObject(true);
            } else {
                out.writeObject(false);
            }
            out.flush();

        } catch (SQLException e) {
            logger.error("Błąd SQL w handleUpdateUserPassword:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    private void handleDeleteUser(ObjectInputStream in, ObjectOutputStream out)
            throws IOException, ClassNotFoundException {
        String username = (String) in.readObject();

        logger.info("handleDeleteUser(u=" + username + ")");
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "DELETE FROM uzytkownicy WHERE login=?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, username);

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                out.writeObject(true);
            } else {
                out.writeObject(false);
            }
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd SQL w handleDeleteUser:", e);
            out.writeObject(false);
            out.flush();
        }
    }

    // =============================================================
    // Metoda pomocnicza do weryfikacji loginu/hasła
    // =============================================================
    private User authenticateUser(String username, String password) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sql = "SELECT id, typ_uzytkownika, id_przedmiotu "
                    + "FROM uzytkownicy WHERE login=? AND haslo=?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, username);
            stmt.setString(2, password);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                int id = rs.getInt("id");
                String userType = rs.getString("typ_uzytkownika");
                Integer subjId = (rs.getObject("id_przedmiotu") != null)
                        ? rs.getInt("id_przedmiotu")
                        : null;
                return new User(id, username, userType, subjId);
            }
        } catch (SQLException e) {
            logger.error("Błąd przy autentykacji: ", e);
        }
        return null;
    }
}
