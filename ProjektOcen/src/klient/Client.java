package klient;

import common.AuthenticationResponse;
import java.io.*;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Client {
    private static final Logger logger = LogManager.getLogger(Client.class);

    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    public Client(String host, int port) throws IOException {
        socket = new Socket(host, port);
        socket.setSoTimeout(10000);
        out = new ObjectOutputStream(socket.getOutputStream());
        in = new ObjectInputStream(socket.getInputStream());
        logger.info("Połączono z serwerem " + host + ":" + port);
    }

    // =======================
    // 1) LOGIN
    // =======================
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
        Object o = in.readObject();
        if (o instanceof Integer) {
            return (Integer) o;
        }
        return null;
    }

    // =======================
    // 2) REJESTRACJA
    // =======================
    public boolean registerUser(String username,
                                String password,
                                String userType,
                                String imie,
                                String nazwisko,
                                String miejsce,
                                String telefon,
                                String pesel,
                                Integer subjectId)
            throws IOException, ClassNotFoundException {
        out.writeObject("register");
        out.flush();

        out.writeObject(username);
        out.flush();
        out.writeObject(password);
        out.flush();
        out.writeObject(userType);
        out.flush();

        // Nowe pola
        out.writeObject(imie);
        out.flush();
        out.writeObject(nazwisko);
        out.flush();
        out.writeObject(miejsce);
        out.flush();
        out.writeObject(telefon);
        out.flush();
        out.writeObject(pesel);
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

    // =======================
    // 3) Oceny (Teacher/Student)
    // =======================
    public Object[][] getTeacherGrades(int teacherId, int subjectId)
            throws IOException, ClassNotFoundException {
        out.writeObject("getTeacherGrades");
        out.flush();

        out.writeInt(teacherId);
        out.flush();
        out.writeInt(subjectId);
        out.flush();

        Object r = in.readObject();
        if (r instanceof Object[][]) {
            return (Object[][]) r;
        }
        return new Object[0][0];
    }

    public Object[][] getGrades(String username)
            throws IOException, ClassNotFoundException {
        out.writeObject("getGrades");
        out.flush();

        out.writeObject(username);
        out.flush();

        Object r = in.readObject();
        if (r instanceof Object[][]) {
            return (Object[][]) r;
        }
        return new Object[0][0];
    }

    public boolean addGrade(String studentLogin, int subjectId, int gradeVal)
            throws IOException, ClassNotFoundException {
        out.writeObject("addGrade");
        out.flush();

        out.writeObject(studentLogin);
        out.flush();
        out.writeInt(subjectId);
        out.flush();
        out.writeObject((double) gradeVal);
        out.flush();

        Object resp = in.readObject();
        if (resp instanceof Boolean) {
            return (Boolean) resp;
        }
        return false;
    }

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

        Object r = in.readObject();
        if (r instanceof Boolean) {
            return (Boolean) r;
        }
        return false;
    }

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

    // =======================
    // 4) Pobieranie/edycja danych usera
    // =======================
    public Object[] getUserDetails(String login)
            throws IOException, ClassNotFoundException {
        out.writeObject("getUserDetails");
        out.flush();

        out.writeObject(login);
        out.flush();

        Object r = in.readObject();
        if (r instanceof Object[]) {
            return (Object[]) r;
        }
        return null;
    }

    /**
     * Edycja danych usera (imię, nazwisko, miejsce, telefon, pesel).
     * Bez sprawdzania, czy to on sam – bo tak chciałeś.
     */
    public boolean updateUserDetails(String login,
                                     String imie,
                                     String nazwisko,
                                     String miejsce,
                                     String telefon,
                                     String pesel)
            throws IOException, ClassNotFoundException {

        out.writeObject("updateUserDetails");
        out.flush();

        out.writeObject(login);
        out.flush();

        out.writeObject(imie);
        out.flush();
        out.writeObject(nazwisko);
        out.flush();
        out.writeObject(miejsce);
        out.flush();
        out.writeObject(telefon);
        out.flush();
        out.writeObject(pesel);
        out.flush();

        Object resp = in.readObject();
        if (resp instanceof Boolean) {
            return (Boolean) resp;
        }
        return false;
    }

    // =======================
    // 5) getSubjects, getSubjectId, getSubjectName
    // =======================
    public List<String> getSubjects()
            throws IOException, ClassNotFoundException {
        out.writeObject("getSubjects");
        out.flush();

        Object r = in.readObject();
        if (r instanceof List) {
            List<?> al = (List<?>) r;
            List<String> list = new ArrayList<>();
            for (Object o: al) {
                list.add(o.toString());
            }
            return list;
        }
        return new ArrayList<>();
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

    // =======================
    // 6) getStudentUsers, getTeacherUsers, deleteUser, updatePass
    // =======================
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

    public boolean deleteUser(String username)
            throws IOException, ClassNotFoundException {
        out.writeObject("deleteUser");
        out.flush();

        out.writeObject(username);
        out.flush();

        Object resp = in.readObject();
        if (resp instanceof Boolean) {
            return (Boolean) resp;
        }
        return false;
    }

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

    // =======================
    // 7) close()
    // =======================
    public void close() throws IOException {
        socket.close();
        logger.info("Połączenie z serwerem zamknięte.");
    }
}
