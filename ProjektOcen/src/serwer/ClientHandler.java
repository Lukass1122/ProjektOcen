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
                    case "addSubject":
                        handleAddSubject(in, out);
                        break;
                    case "editGrade":
                        handleEditGrade(in, out);
                        break;
                    case "editGradeDescription":
                        handleEditGradeDescription(in, out);
                        break;
                    case "getGradeDescription":
                        handleGetGradeDescription(in, out);
                        break;
                    case "editGradeAndDescription":
                        handleEditGradeAndDescription(in, out);
                        break;
                    case "deleteGrade":
                        handleDeleteGrade(in, out);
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
                        logger.warn("Otrzymano nieznane żądanie: " + action);
                        break;
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            logger.error("Błąd podczas obsługi klienta: ", e);
        }
    }

    private void handleDeleteSpecificGrade(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        String studentLogin = (String) in.readObject();
        int subjectId = in.readInt();
        double grade = (Double) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String studentQuery = "SELECT id FROM uzytkownicy WHERE login = ? AND typ_uzytkownika = 'student'";
            PreparedStatement studentStmt = conn.prepareStatement(studentQuery);
            studentStmt.setString(1, studentLogin);
            ResultSet studentRs = studentStmt.executeQuery();

            if (studentRs.next()) {
                int studentId = studentRs.getInt("id");

                String deleteQuery = "DELETE FROM oceny WHERE id_studenta = ? AND id_przedmiotu = ? AND ocena = ? LIMIT 1";
                PreparedStatement deleteStmt = conn.prepareStatement(deleteQuery);
                deleteStmt.setInt(1, studentId);
                deleteStmt.setInt(2, subjectId);
                deleteStmt.setDouble(3, grade);

                int rowsDeleted = deleteStmt.executeUpdate();
                if (rowsDeleted > 0) {
                    out.writeObject(true);
                    out.flush();
                    logger.info("Usunięto ocenę " + grade + " dla studenta " + studentLogin + " z przedmiotu " + subjectId);
                } else {
                    out.writeObject(false);
                    out.flush();
                    logger.warn("Nie znaleziono oceny do usunięcia.");
                }
            } else {
                out.writeObject(false);
                out.flush();
                logger.warn("Nie znaleziono studenta: " + studentLogin);
            }
        } catch (SQLException e) {
            logger.error("Błąd podczas usuwania oceny: ", e);
            out.writeObject(false);
            out.flush();
        }
    }

private void handleLogin(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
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
                out.flush();
            } else {
                out.writeObject(null);
                out.flush();
            }
            logger.info("Użytkownik " + username + " został pomyślnie uwierzytelniony.");
        } else {
            out.writeObject(new AuthenticationResponse(false, null));
            out.flush();
            logger.warn("Nieudane logowanie dla użytkownika " + username);
        }
    }

    private void handleGetGrades(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        String username = (String) in.readObject();
        List<String> subjects = getAllSubjects();
        List<List<Integer>> grades = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Find user id and type
            String userQuery = "SELECT id, typ_uzytkownika FROM uzytkownicy WHERE login = ?";
            PreparedStatement userStmt = conn.prepareStatement(userQuery);
            userStmt.setString(1, username);
            ResultSet userRs = userStmt.executeQuery();

            if (userRs.next()) {
                int userId = userRs.getInt("id");
                String userType = userRs.getString("typ_uzytkownika");

                for (String subject : subjects) {
                    String gradeQuery = "SELECT ocena FROM oceny WHERE id_studenta = ? AND id_przedmiotu = ?";
                    PreparedStatement gradeStmt = conn.prepareStatement(gradeQuery);
                    gradeStmt.setInt(1, userId);
                    gradeStmt.setInt(2, getSubjectId(subject, conn));
                    ResultSet gradeRs = gradeStmt.executeQuery();
                    List<Integer> subjectGrades = new ArrayList<>();
                    while (gradeRs.next()) {
                        subjectGrades.add(gradeRs.getInt("ocena"));
                    }
                    grades.add(subjectGrades);
                }

                // Prepare data to send: array of {subject, grades}
                Object[][] data = new Object[subjects.size()][2];
                for (int i = 0; i < subjects.size(); i++) {
                    data[i][0] = subjects.get(i);
                    data[i][1] = grades.get(i).toString();
                }

                out.writeObject(data);
                out.flush();
                logger.info("Wysyłanie ocen dla użytkownika: " + username);
            } else {
                out.writeObject(null);
                out.flush();
                logger.warn("Nie znaleziono użytkownika: " + username);
            }
        } catch (SQLException e) {
            logger.error("Błąd podczas pobierania ocen: ", e);
            out.writeObject(null);
            out.flush();
        }
    }

    private void handleGetTeacherGrades(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        int teacherId = in.readInt();
        int subjectId = in.readInt();
        List<String> students = new ArrayList<>();
        List<List<Integer>> grades = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Get students
            String studentsQuery = "SELECT u.id, u.login FROM uzytkownicy u WHERE u.typ_uzytkownika = 'student'";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(studentsQuery);

            while (rs.next()) {
                String studentLogin = rs.getString("login");
                int studentId = rs.getInt("id");
                students.add(studentLogin);

                // Get grades for subject
                String gradeQuery = "SELECT ocena FROM oceny WHERE id_studenta = ? AND id_przedmiotu = ?";
                PreparedStatement gradeStmt = conn.prepareStatement(gradeQuery);
                gradeStmt.setInt(1, studentId);
                gradeStmt.setInt(2, subjectId);
                ResultSet gradeRs = gradeStmt.executeQuery();

                List<Integer> studentGrades = new ArrayList<>();
                while (gradeRs.next()) {
                    studentGrades.add(gradeRs.getInt("ocena"));
                }
                grades.add(studentGrades);
            }

            // Prepare data to send: array of {student, grades}
            Object[][] data = new Object[students.size()][2];
            for (int i = 0; i < students.size(); i++) {
                data[i][0] = students.get(i);
                data[i][1] = grades.get(i).toString(); // or another format
            }

            out.writeObject(data);
            out.flush();
            logger.info("Wysyłanie ocen nauczyciela: " + teacherId + " dla przedmiotu: " + subjectId);
        } catch (SQLException e) {
            logger.error("Błąd podczas pobierania ocen nauczyciela: ", e);
            out.writeObject(null);
            out.flush();
        }
    }

    private void handleUpdateUserPassword(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        String username = (String) in.readObject();
        String newPassword = (String) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "UPDATE uzytkownicy SET haslo = ? WHERE login = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, newPassword);
            stmt.setString(2, username);
            int rowsUpdated = stmt.executeUpdate();

            if (rowsUpdated > 0) {
                out.writeObject(true);
                out.flush();
                logger.info("Zaktualizowano hasło dla użytkownika: " + username);
            } else {
                out.writeObject(false);
                out.flush();
                logger.warn("Nie udało się zaktualizować hasła dla użytkownika: " + username);
            }
        } catch (SQLException e) {
            logger.error("Błąd podczas aktualizacji hasła: ", e);
            out.writeObject(false);
            out.flush();
        }
    }

    private void handleAddGrade(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        String studentLogin = (String) in.readObject();
        int subjectId = in.readInt();
        double grade = (Double) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Find student id
            String studentQuery = "SELECT id FROM uzytkownicy WHERE login = ? AND typ_uzytkownika = 'student'";
            PreparedStatement studentStmt = conn.prepareStatement(studentQuery);
            studentStmt.setString(1, studentLogin);
            ResultSet studentRs = studentStmt.executeQuery();

            if (studentRs.next()) {
                int studentId = studentRs.getInt("id");

                // Check number of grades
                String countQuery = "SELECT COUNT(*) FROM oceny WHERE id_studenta = ? AND id_przedmiotu = ?";
                PreparedStatement countStmt = conn.prepareStatement(countQuery);
                countStmt.setInt(1, studentId);
                countStmt.setInt(2, subjectId);
                ResultSet countRs = countStmt.executeQuery();
                if (countRs.next()) {
                    int count = countRs.getInt(1);
                    if (count >= 5) {
                        out.writeObject(false);
                        out.flush();
                        logger.warn("Student " + studentLogin + " ma już 5 ocen z przedmiotu " + subjectId);
                        return;
                    }
                }

                // Add grade
                String insertQuery = "INSERT INTO oceny (id_studenta, id_przedmiotu, ocena) VALUES (?, ?, ?)";
                PreparedStatement insertStmt = conn.prepareStatement(insertQuery);
                insertStmt.setInt(1, studentId);
                insertStmt.setInt(2, subjectId);
                insertStmt.setInt(3, (int) grade); // assuming grade is integer
                insertStmt.executeUpdate();

                out.writeObject(true);
                out.flush();
                logger.info("Dodano ocenę " + grade + " dla studenta " + studentLogin + " z przedmiotu " + subjectId);
            } else {
                out.writeObject(false);
                out.flush();
                logger.warn("Nie znaleziono studenta: " + studentLogin);
            }
        } catch (SQLException e) {
            logger.error("Błąd podczas dodawania oceny: ", e);
            out.writeObject(false);
            out.flush();
        }
    }

    private void handleAddSubject(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        String subjectName = (String) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String insertQuery = "INSERT INTO przedmioty (nazwa_przedmiotu) VALUES (?)";
            PreparedStatement insertStmt = conn.prepareStatement(insertQuery);
            insertStmt.setString(1, subjectName);
            insertStmt.executeUpdate();
            out.writeObject(true);
            out.flush();
            logger.info("Dodano przedmiot: " + subjectName);
        } catch (SQLException e) {
            logger.error("Błąd podczas dodawania przedmiotu: ", e);
            out.writeObject(false);
            out.flush();
        }
    }

    private void handleEditGrade(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        String studentLogin = (String) in.readObject();
        String subjectName = (String) in.readObject();
        double newGrade = (Double) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Find student id
            String studentQuery = "SELECT id FROM uzytkownicy WHERE login = ? AND typ_uzytkownika = 'student'";
            PreparedStatement studentStmt = conn.prepareStatement(studentQuery);
            studentStmt.setString(1, studentLogin);
            ResultSet studentRs = studentStmt.executeQuery();

            if (studentRs.next()) {
                int studentId = studentRs.getInt("id");
                int subjectId = getSubjectId(subjectName, conn);
                if (subjectId == -1) {
                    out.writeObject(false);
                    out.flush();
                    logger.warn("Nie znaleziono przedmiotu: " + subjectName);
                    return;
                }

                // Check number of grades
                String countQuery = "SELECT COUNT(*) FROM oceny WHERE id_studenta = ? AND id_przedmiotu = ?";
                PreparedStatement countStmt = conn.prepareStatement(countQuery);
                countStmt.setInt(1, studentId);
                countStmt.setInt(2, subjectId);
                ResultSet countRs = countStmt.executeQuery();
                if (countRs.next()) {
                    int count = countRs.getInt(1);
                    if (count >= 5) {
                        out.writeObject(false);
                        out.flush();
                        logger.warn("Student " + studentLogin + " ma już 5 ocen z przedmiotu " + subjectName);
                        return;
                    }
                }

                // Add new grade
                String insertQuery = "INSERT INTO oceny (id_studenta, id_przedmiotu, ocena) VALUES (?, ?, ?)";
                PreparedStatement insertStmt = conn.prepareStatement(insertQuery);
                insertStmt.setInt(1, studentId);
                insertStmt.setInt(2, subjectId);
                insertStmt.setInt(3, (int) newGrade); // assuming integer grades
                insertStmt.executeUpdate();

                out.writeObject(true);
                out.flush();
                logger.info("Dodano nową ocenę " + newGrade + " dla studenta " + studentLogin + " z przedmiotu " + subjectName);
            } else {
                out.writeObject(false);
                out.flush();
                logger.warn("Nie znaleziono studenta: " + studentLogin);
            }
        } catch (SQLException e) {
            logger.error("Błąd podczas edytowania oceny: ", e);
            out.writeObject(false);
            out.flush();
        }
    }

    private void handleEditGradeDescription(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        String studentLogin = (String) in.readObject();
        String grade = (String) in.readObject();
        String description = (String) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Pobierz ID studenta
            String studentQuery = "SELECT id FROM uzytkownicy WHERE login = ? AND typ_uzytkownika = 'student'";
            PreparedStatement studentStmt = conn.prepareStatement(studentQuery);
            studentStmt.setString(1, studentLogin);
            ResultSet studentRs = studentStmt.executeQuery();

            if (studentRs.next()) {
                int studentId = studentRs.getInt("id");

                // Aktualizacja opisu oceny
                String updateQuery = "UPDATE oceny SET opis = ? WHERE id_studenta = ? AND ocena = ? LIMIT 1";
                PreparedStatement updateStmt = conn.prepareStatement(updateQuery);
                updateStmt.setString(1, description);
                updateStmt.setInt(2, studentId);
                updateStmt.setString(3, grade);

                int rowsUpdated = updateStmt.executeUpdate();
                if (rowsUpdated > 0) {
                    out.writeObject(true);
                    out.flush();
                    logger.info("Zaktualizowano opis dla oceny " + grade + " studenta " + studentLogin);
                } else {
                    out.writeObject(false);
                    out.flush();
                    logger.warn("Nie udało się zaktualizować opisu dla oceny " + grade + " studenta " + studentLogin);
                }
            } else {
                out.writeObject(false);
                out.flush();
                logger.warn("Nie znaleziono studenta: " + studentLogin);
            }
        } catch (SQLException e) {
            logger.error("Błąd podczas aktualizacji opisu oceny: ", e);
            out.writeObject(false);
            out.flush();
        }
    }

    private void handleGetGradeDescription(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        String studentLogin = (String) in.readObject();
        String grade = (String) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Pobierz ID studenta
            String studentQuery = "SELECT id FROM uzytkownicy WHERE login = ? AND typ_uzytkownika = 'student'";
            PreparedStatement studentStmt = conn.prepareStatement(studentQuery);
            studentStmt.setString(1, studentLogin);
            ResultSet studentRs = studentStmt.executeQuery();

            if (studentRs.next()) {
                int studentId = studentRs.getInt("id");

                // Pobierz aktualny opis oceny
                String descriptionQuery = "SELECT opis FROM oceny WHERE id_studenta = ? AND ocena = ? LIMIT 1";
                PreparedStatement descriptionStmt = conn.prepareStatement(descriptionQuery);
                descriptionStmt.setInt(1, studentId);
                descriptionStmt.setString(2, grade);
                ResultSet descriptionRs = descriptionStmt.executeQuery();

                if (descriptionRs.next()) {
                    String description = descriptionRs.getString("opis");
                    out.writeObject(description != null ? description : "");
                    out.flush();
                } else {
                    out.writeObject("");
                    out.flush();
                    logger.warn("Nie znaleziono opisu dla oceny " + grade + " studenta " + studentLogin);
                }
            } else {
                out.writeObject("");
                out.flush();
                logger.warn("Nie znaleziono studenta: " + studentLogin);
            }
        } catch (SQLException e) {
            logger.error("Błąd podczas pobierania opisu oceny: ", e);
            out.writeObject("");
            out.flush();
        }
    }

    private void handleEditGradeAndDescription(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        String studentLogin = (String) in.readObject();
        String oldGrade = (String) in.readObject();
        String newGrade = (String) in.readObject();
        String description = (String) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Pobierz ID studenta
            String studentQuery = "SELECT id FROM uzytkownicy WHERE login = ? AND typ_uzytkownika = 'student'";
            PreparedStatement studentStmt = conn.prepareStatement(studentQuery);
            studentStmt.setString(1, studentLogin);
            ResultSet studentRs = studentStmt.executeQuery();

            if (studentRs.next()) {
                int studentId = studentRs.getInt("id");

                // Aktualizacja oceny i opisu
                String updateQuery = "UPDATE oceny SET ocena = ?, opis = ? WHERE id_studenta = ? AND ocena = ? LIMIT 1";
                PreparedStatement updateStmt = conn.prepareStatement(updateQuery);
                updateStmt.setString(1, newGrade);
                updateStmt.setString(2, description);
                updateStmt.setInt(3, studentId);
                updateStmt.setString(4, oldGrade);

                int rowsUpdated = updateStmt.executeUpdate();
                if (rowsUpdated > 0) {
                    out.writeObject(true);
                    out.flush();
                    logger.info("Zaktualizowano ocenę z " + oldGrade + " na " + newGrade + " i opis dla studenta " + studentLogin);
                } else {
                    out.writeObject(false);
                    out.flush();
                    logger.warn("Nie udało się zaktualizować oceny " + oldGrade + " dla studenta " + studentLogin);
                }
            } else {
                out.writeObject(false);
                out.flush();
                logger.warn("Nie znaleziono studenta: " + studentLogin);
            }
        } catch (SQLException e) {
            logger.error("Błąd podczas aktualizacji oceny i opisu: ", e);
            out.writeObject(false);
            out.flush();
        }
    }

    private void handleDeleteGrade(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        String studentLogin = (String) in.readObject();
        String subjectName = (String) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Find student id
            String studentQuery = "SELECT id FROM uzytkownicy WHERE login = ? AND typ_uzytkownika = 'student'";
            PreparedStatement studentStmt = conn.prepareStatement(studentQuery);
            studentStmt.setString(1, studentLogin);
            ResultSet studentRs = studentStmt.executeQuery();

            if (studentRs.next()) {
                int studentId = studentRs.getInt("id");
                int subjectId = getSubjectId(subjectName, conn);
                if (subjectId == -1) {
                    out.writeObject(false);
                    out.flush();
                    logger.warn("Nie znaleziono przedmiotu: " + subjectName);
                    return;
                }

                // Delete grades
                String deleteQuery = "DELETE FROM oceny WHERE id_studenta = ? AND id_przedmiotu = ?";
                PreparedStatement deleteStmt = conn.prepareStatement(deleteQuery);
                deleteStmt.setInt(1, studentId);
                deleteStmt.setInt(2, subjectId);
                int rowsDeleted = deleteStmt.executeUpdate();

                if (rowsDeleted > 0) {
                    out.writeObject(true);
                    out.flush();
                    logger.info("Usunięto " + rowsDeleted + " ocen dla studenta " + studentLogin + " z przedmiotu " + subjectName);
                } else {
                    out.writeObject(false);
                    out.flush();
                    logger.warn("Nie znaleziono ocen do usunięcia dla studenta " + studentLogin + " z przedmiotu " + subjectName);
                }
            } else {
                out.writeObject(false);
                out.flush();
                logger.warn("Nie znaleziono studenta: " + studentLogin);
            }
        } catch (SQLException e) {
            logger.error("Błąd podczas usuwania oceny: ", e);
            out.writeObject(false);
            out.flush();
        }
    }

    private void handleRegister(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        String username = (String) in.readObject();
        String password = (String) in.readObject();
        String userType = (String) in.readObject();
        Integer subjectId = null;

        if ("nauczyciel".equals(userType)) {
            subjectId = (Integer) in.readObject();
        }

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Check if username exists
            String checkQuery = "SELECT id FROM uzytkownicy WHERE login = ?";
            PreparedStatement checkStmt = conn.prepareStatement(checkQuery);
            checkStmt.setString(1, username);
            ResultSet rs = checkStmt.executeQuery();
            if (rs.next()) {
                out.writeObject(false); // Username already exists
                out.flush();
                logger.warn("Rejestracja nieudana: login już istnieje - " + username);
                return;
            }

            // Insert new user
            String insertQuery = "INSERT INTO uzytkownicy (login, haslo, typ_uzytkownika, id_przedmiotu) VALUES (?, ?, ?, ?)";
            PreparedStatement insertStmt = conn.prepareStatement(insertQuery);
            insertStmt.setString(1, username);
            insertStmt.setString(2, password); // Hasło powinno być haszowane
            insertStmt.setString(3, userType);
            if ("nauczyciel".equals(userType)) {
                insertStmt.setInt(4, subjectId);
            } else {
                insertStmt.setNull(4, java.sql.Types.INTEGER);
            }
            insertStmt.executeUpdate();

            out.writeObject(true); // Registration successful
            out.flush();
            logger.info("Użytkownik zarejestrowany: " + username + " jako " + userType);
        } catch (SQLException e) {
            logger.error("Błąd podczas rejestracji: ", e);
            out.writeObject(false);
            out.flush();
        }
    }

    private void handleGetSubjectName(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        int subjectId = in.readInt();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT nazwa_przedmiotu FROM przedmioty WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setInt(1, subjectId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                String subjectName = rs.getString("nazwa_przedmiotu");
                out.writeObject(subjectName);
                out.flush();
                logger.info("Zwrócono nazwę przedmiotu: " + subjectName + " dla id: " + subjectId);
            } else {
                out.writeObject(null);
                out.flush();
                logger.warn("Nie znaleziono przedmiotu dla id: " + subjectId);
            }
        } catch (SQLException e) {
            logger.error("Błąd podczas pobierania nazwy przedmiotu: ", e);
            out.writeObject(null);
            out.flush();
        }
    }

    private void handleGetSubjectId(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        String subjectName = (String) in.readObject();
        int subjectId = getSubjectId(subjectName, null); // Connection will be handled inside
        if (subjectId != -1) {
            out.writeObject(subjectId);
            out.flush();
            logger.info("Zwrócono id przedmiotu: " + subjectId + " dla nazwy: " + subjectName);
        } else {
            out.writeObject(null);
            out.flush();
            logger.warn("Nie znaleziono przedmiotu dla nazwy: " + subjectName);
        }
    }

    private void handleGetSubjects(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        List<String> subjects = new ArrayList<>();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT nazwa_przedmiotu FROM przedmioty";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            while (rs.next()) {
                subjects.add(rs.getString("nazwa_przedmiotu"));
            }

            out.writeObject(subjects);
            out.flush();
            logger.info("Zwrócono listę przedmiotów.");
        } catch (SQLException e) {
            logger.error("Błąd podczas pobierania przedmiotów: ", e);
            out.writeObject(null);
            out.flush();
        }
    }

    private void handleGetStudentUsers(ObjectOutputStream out) throws IOException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT login, haslo FROM uzytkownicy WHERE typ_uzytkownika = 'student'";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            List<String[]> studentUsers = new ArrayList<>();
            while (rs.next()) {
                studentUsers.add(new String[]{rs.getString("login"), rs.getString("haslo")});
            }
            out.writeObject(studentUsers);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd podczas pobierania użytkowników typu student: ", e);
            out.writeObject(null);
            out.flush();
        }
    }

    private void handleGetTeacherUsers(ObjectOutputStream out) throws IOException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT u.login, u.haslo, p.nazwa_przedmiotu " +
                    "FROM uzytkownicy u " +
                    "LEFT JOIN przedmioty p ON u.id_przedmiotu = p.id " +
                    "WHERE u.typ_uzytkownika = 'nauczyciel'";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);

            List<String[]> teacherUsers = new ArrayList<>();
            while (rs.next()) {
                teacherUsers.add(new String[]{
                        rs.getString("login"),
                        rs.getString("haslo"),
                        rs.getString("nazwa_przedmiotu") == null ? "Brak przedmiotu" : rs.getString("nazwa_przedmiotu")
                });
            }
            out.writeObject(teacherUsers);
            out.flush();
        } catch (SQLException e) {
            logger.error("Błąd podczas pobierania użytkowników typu nauczyciel: ", e);
            out.writeObject(null);
            out.flush();
        }
    }


    private void handleDeleteUser(ObjectInputStream in, ObjectOutputStream out) throws IOException, ClassNotFoundException {
        String username = (String) in.readObject();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "DELETE FROM uzytkownicy WHERE login = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, username);
            int rowsDeleted = stmt.executeUpdate();

            if (rowsDeleted > 0) {
                out.writeObject(true);
                out.flush();
                logger.info("Użytkownik " + username + " został usunięty.");
            } else {
                out.writeObject(false);
                out.flush();
                logger.warn("Nie udało się usunąć użytkownika: " + username);
            }
        } catch (SQLException e) {
            logger.error("Błąd podczas usuwania użytkownika: ", e);
            out.writeObject(false);
            out.flush();
        }
    }

    private User authenticateUser(String username, String password) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT id, typ_uzytkownika, id_przedmiotu FROM uzytkownicy WHERE login = ? AND haslo = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, username);
            stmt.setString(2, password); // Hasło powinno być haszowane
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                int id = rs.getInt("id");
                String userType = rs.getString("typ_uzytkownika");
                Integer subjectId = rs.getObject("id_przedmiotu") != null ? rs.getInt("id_przedmiotu") : null;
                return new User(id, username, userType, subjectId);
            }
        } catch (SQLException e) {
            logger.error("Błąd podczas uwierzytelniania użytkownika: ", e);
        }
        return null;
    }

    private List<String> getAllSubjects() {
        List<String> subjects = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection()) {
            String query = "SELECT nazwa_przedmiotu FROM przedmioty";
            Statement stmt = conn.createStatement();
            ResultSet rs = stmt.executeQuery(query);
            while (rs.next()) {
                subjects.add(rs.getString("nazwa_przedmiotu"));
            }
        } catch (SQLException e) {
            logger.error("Błąd podczas pobierania przedmiotów: ", e);
        }
        return subjects;
    }

    private int getSubjectId(String subjectName, Connection externalConn) {
        Connection conn = externalConn;
        boolean closeConn = false;
        if (conn == null) {
            try {
                conn = DatabaseConnection.getConnection();
                closeConn = true;
            } catch (SQLException e) {
                logger.error("Błąd podczas nawiązywania połączenia z bazą danych: ", e);
                return -1;
            }
        }

        try {
            String query = "SELECT id FROM przedmioty WHERE nazwa_przedmiotu = ?";
            PreparedStatement stmt = conn.prepareStatement(query);
            stmt.setString(1, subjectName);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("id");
            }
        } catch (SQLException e) {
            logger.error("Błąd podczas pobierania id przedmiotu: ", e);
        } finally {
            if (closeConn) {
                try {
                    conn.close();
                } catch (SQLException e) {
                    logger.error("Błąd podczas zamykania połączenia z bazą danych: ", e);
                }
            }
        }
        return -1;
    }
}
