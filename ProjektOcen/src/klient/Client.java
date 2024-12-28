package klient;

import common.AuthenticationResponse;
import java.io.*;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Klasa Client: obsługa komunikacji z serwerem (ClientHandler).
 *
 * Najważniejsze NOWE metody:
 *  - editGradeAndDescriptionById(gradeId, newGrade, newDesc)
 *  - deleteGradeById(gradeId)
 */
public class Client {
    private static final Logger logger = LogManager.getLogger(Client.class);

    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    public Client(String host, int port) throws IOException {
        socket = new Socket(host, port);
        // Timeout 10 sek. – można usunąć lub zmienić
        socket.setSoTimeout(10000);
        out = new ObjectOutputStream(socket.getOutputStream());
        in = new ObjectInputStream(socket.getInputStream());
        logger.info("Połączono z serwerem " + host + ":" + port);
    }

    // ---------------- LOGIN ----------------
    public AuthenticationResponse login(String username, String password)
            throws IOException, ClassNotFoundException {
        out.writeObject("login");
        out.flush();

        out.writeObject(username);
        out.flush();

        out.writeObject(password);
        out.flush();

        return (AuthenticationResponse) in.readObject();
    }

    public int getUserId() throws IOException {
        return in.readInt();
    }

    public Integer getSubjectId() throws IOException, ClassNotFoundException {
        Object resp = in.readObject();
        if (resp instanceof Integer) {
            return (Integer) resp;
        }
        return null;
    }

    // ---------------- GET TEACHER GRADES ----------------
    /**
     * Zwraca tablicę 2D, gdzie każdy wiersz ma 19 elementów:
     *  [ studentLogin,
     *    grade1, desc1, id1,
     *    grade2, desc2, id2,
     *    ...,
     *    grade6, desc6, id6 ]
     */
    public Object[][] getTeacherGrades(int teacherId, int subjectId)
            throws IOException, ClassNotFoundException {
        out.writeObject("getTeacherGrades");
        out.flush();

        out.writeInt(teacherId);
        out.flush();

        out.writeInt(subjectId);
        out.flush();

        Object resp = in.readObject();
        if (resp instanceof Object[][]) {
            return (Object[][]) resp;
        }
        return new Object[0][0];
    }

    // ---------------- GET GRADES (STUDENT) ----------------
    /**
     * Zwraca tablicę 2D, gdzie każdy wiersz ma 19 elementów:
     *  [ subjectName,
     *    grade1, desc1, id1,
     *    grade2, desc2, id2,
     *    ...,
     *    grade6, desc6, id6 ]
     */
    public Object[][] getGrades(String username)
            throws IOException, ClassNotFoundException {
        out.writeObject("getGrades");
        out.flush();

        out.writeObject(username);
        out.flush();

        Object response = in.readObject();
        if (response instanceof Object[][]) {
            return (Object[][]) response;
        }
        return new Object[0][0];
    }

    // ---------------- ADD GRADE (bez opisu) ----------------
    public boolean addGrade(String studentLogin, int subjectId, int gradeValue)
            throws IOException, ClassNotFoundException {
        out.writeObject("addGrade");
        out.flush();

        out.writeObject(studentLogin);
        out.flush();

        out.writeInt(subjectId);
        out.flush();

        out.writeObject((double) gradeValue);
        out.flush();

        Object resp = in.readObject();
        if (resp instanceof Boolean) {
            return (Boolean) resp;
        }
        return false;
    }

    // ---------------- EDIT GRADE BY ID (NOWE) ----------------
    public boolean editGradeAndDescriptionById(int gradeId, int newGrade, String newDesc)
            throws IOException, ClassNotFoundException {
        out.writeObject("editGradeAndDescriptionById");
        out.flush();

        out.writeInt(gradeId);
        out.flush();

        out.writeInt(newGrade);
        out.flush();

        out.writeObject(newDesc);
        out.flush();

        Object response = in.readObject();
        if (response instanceof Boolean) {
            return (Boolean) response;
        }
        return false;
    }

    // ---------------- DELETE GRADE BY ID (NOWE) ----------------
    public boolean deleteGradeById(int gradeId)
            throws IOException, ClassNotFoundException {
        out.writeObject("deleteGradeById");
        out.flush();

        out.writeInt(gradeId);
        out.flush();

        Object resp = in.readObject();
        if (resp instanceof Boolean) {
            return (Boolean) resp;
        }
        return false;
    }

    // ---------------- REGISTER USER (opcjonalnie) ----------------
    public boolean registerUser(String username, String password, String userType, Integer subjectId)
            throws IOException, ClassNotFoundException {
        out.writeObject("register");
        out.flush();

        out.writeObject(username);
        out.flush();

        out.writeObject(password);
        out.flush();

        out.writeObject(userType);
        out.flush();

        if ("nauczyciel".equals(userType) && subjectId != null) {
            out.writeObject(subjectId);
            out.flush();
        }

        Object resp = in.readObject();
        if (resp instanceof Boolean) {
            return (Boolean) resp;
        }
        return false;
    }

    // ---------------- GET SUBJECT / USER LISTS ----------------
    public String getSubjectName(int subjectId)
            throws IOException, ClassNotFoundException {
        out.writeObject("getSubjectName");
        out.flush();

        out.writeInt(subjectId);
        out.flush();

        Object r = in.readObject();
        if (r instanceof String) {
            return (String) r;
        }
        return null;
    }

    public Integer getSubjectIdByName(String subjName)
            throws IOException, ClassNotFoundException {
        out.writeObject("getSubjectId");
        out.flush();

        out.writeObject(subjName);
        out.flush();

        Object resp = in.readObject();
        if (resp instanceof Integer) {
            return (Integer) resp;
        }
        return null;
    }

    public List<String> getSubjects()
            throws IOException, ClassNotFoundException {
        out.writeObject("getSubjects");
        out.flush();

        Object r = in.readObject();
        if (r instanceof List) {
            List<?> l = (List<?>) r;
            List<String> subjects = new ArrayList<>();
            for (Object o : l) {
                subjects.add(o.toString());
            }
            return subjects;
        }
        return new ArrayList<>();
    }

    public List<String[]> getStudentUsers()
            throws IOException, ClassNotFoundException {
        out.writeObject("getStudentUsers");
        out.flush();

        Object r = in.readObject();
        if (r instanceof List) {
            return (List<String[]>) r;
        }
        return new ArrayList<>();
    }

    public List<String[]> getTeacherUsers()
            throws IOException, ClassNotFoundException {
        out.writeObject("getTeacherUsers");
        out.flush();

        Object r = in.readObject();
        if (r instanceof List) {
            return (List<String[]>) r;
        }
        return new ArrayList<>();
    }

    // ---------------- UPDATE / DELETE USER ----------------
    public boolean updateUserPassword(String username, String newPass)
            throws IOException, ClassNotFoundException {
        out.writeObject("updateUserPassword");
        out.flush();

        out.writeObject(username);
        out.flush();

        out.writeObject(newPass);
        out.flush();

        Object r = in.readObject();
        if (r instanceof Boolean) {
            return (Boolean) r;
        }
        return false;
    }

    public boolean deleteUser(String username)
            throws IOException, ClassNotFoundException {
        out.writeObject("deleteUser");
        out.flush();

        out.writeObject(username);
        out.flush();

        Object r = in.readObject();
        if (r instanceof Boolean) {
            return (Boolean) r;
        }
        return false;
    }

    // ---------------- CLOSE ----------------
    public void close() throws IOException {
        socket.close();
        logger.info("Połączenie z serwerem zamknięte.");
    }
}
