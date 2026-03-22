package klient;

import common.AuthenticationResponse;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

/**
 * Klasa Client zarządza komunikacją sieciową z serwerem.
 * Obsługuje przesyłanie obiektów przez ObjectStreams.
 */
public class Client {
    private static final Logger logger = LogManager.getLogger(Client.class);

    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    public Client(String host, int port) throws IOException {
        socket = new Socket(host, port);
        socket.setSoTimeout(10000); // 10 sekund na odpowiedź
        out = new ObjectOutputStream(socket.getOutputStream());
        in = new ObjectInputStream(socket.getInputStream());
        logger.info("Połączono z serwerem " + host + ":" + port);
    }

    // ============================================================
    // 1. AUTENTYKACJA I SESJA
    // ============================================================

    public AuthenticationResponse login(String username, String password) throws IOException, ClassNotFoundException {
        out.writeObject("login");
        out.flush();

        out.writeObject(username);
        out.flush();

        out.writeObject(password);
        out.flush();

        // Odbieramy obiekt odpowiedzi (zawiera success, type, userId, subjectId)
        return (AuthenticationResponse) in.readObject();
    }

    // ============================================================
    // 2. REJESTRACJA I ZARZĄDZANIE UŻYTKOWNIKAMI (ADMIN)
    // ============================================================

    public boolean registerUser(String username, String password, String userType, String imie,
                                String nazwisko, String miejsce, String telefon, String pesel, Integer subjectId)
            throws IOException, ClassNotFoundException {
        out.writeObject("register");
        out.flush();

        out.writeObject(username);
        out.writeObject(password);
        out.writeObject(userType);
        out.writeObject(imie);
        out.writeObject(nazwisko);
        out.writeObject(miejsce);
        out.writeObject(telefon);
        out.writeObject(pesel);

        if ("nauczyciel".equals(userType)) {
            out.writeObject(subjectId);
        }
        out.flush();

        Object resp = in.readObject();
        return (resp instanceof Boolean) && (Boolean) resp;
    }

    @SuppressWarnings("unchecked")
    public List<String[]> getStudentUsers() throws IOException, ClassNotFoundException {
        out.writeObject("getStudentUsers");
        out.flush();
        Object r = in.readObject();
        return (r instanceof List<?>) ? (List<String[]>) r : new ArrayList<>();
    }

    @SuppressWarnings("unchecked")
    public List<String[]> getTeacherUsers() throws IOException, ClassNotFoundException {
        out.writeObject("getTeacherUsers");
        out.flush();
        Object r = in.readObject();
        return (r instanceof List<?>) ? (List<String[]>) r : new ArrayList<>();
    }

    public boolean deleteUser(String username) throws IOException, ClassNotFoundException {
        out.writeObject("deleteUser");
        out.flush();
        out.writeObject(username);
        out.flush();
        Object resp = in.readObject();
        return (resp instanceof Boolean) && (Boolean) resp;
    }

    // ============================================================
    // 3. ZARZĄDZANIE OCENAMI (STUDENT / NAUCZYCIEL)
    // ============================================================

    public Object[][] getGrades(String username) throws IOException, ClassNotFoundException {
        out.writeObject("getGrades");
        out.flush();
        out.writeObject(username);
        out.flush();
        Object r = in.readObject();
        return (r instanceof Object[][]) ? (Object[][]) r : new Object[0][0];
    }

    public Object[][] getTeacherGrades(int teacherId, int subjectId) throws IOException, ClassNotFoundException {
        out.writeObject("getTeacherGrades");
        out.flush();
        out.writeInt(teacherId);
        out.writeInt(subjectId);
        out.flush();
        Object r = in.readObject();
        return (r instanceof Object[][]) ? (Object[][]) r : new Object[0][0];
    }

    public boolean addGrade(String studentLogin, int subjectId, int gradeVal, int teacherId) throws IOException, ClassNotFoundException {
        out.writeObject("addGrade");
        out.flush();
        out.writeObject(studentLogin);
        out.writeInt(subjectId);
        out.writeInt(gradeVal);
        out.writeInt(teacherId);
        out.flush();
        Object resp = in.readObject();
        return (resp instanceof Boolean) && (Boolean) resp;
    }

    public boolean editGradeAndDescriptionById(int gradeId, int newGrade, String newDesc) throws IOException, ClassNotFoundException {
        out.writeObject("editGradeAndDescriptionById");
        out.flush();
        out.writeInt(gradeId);
        out.writeInt(newGrade);
        out.writeObject(newDesc);
        out.flush();
        Object r = in.readObject();
        return (r instanceof Boolean) && (Boolean) r;
    }

    public boolean deleteGradeById(int gradeId) throws IOException, ClassNotFoundException {
        out.writeObject("deleteGradeById");
        out.flush();
        out.writeInt(gradeId);
        out.flush();
        Object resp = in.readObject();
        return (resp instanceof Boolean) && (Boolean) resp;
    }

    // ============================================================
    // 4. PRZEDMIOTY I SZCZEGÓŁY
    // ============================================================

    public List<String> getSubjects() throws IOException, ClassNotFoundException {
        out.writeObject("getSubjects");
        out.flush();
        Object r = in.readObject();
        if (r instanceof List<?>) {
            List<String> list = new ArrayList<>();
            for (Object o : (List<?>) r) list.add(o.toString());
            return list;
        }
        return new ArrayList<>();
    }

    public Integer getSubjectIdByName(String subjName) throws IOException, ClassNotFoundException {
        out.writeObject("getSubjectId");
        out.flush();
        out.writeObject(subjName);
        out.flush();
        Object resp = in.readObject();
        return (resp instanceof Integer) ? (Integer) resp : null;
    }

    public String getSubjectName(int subjectId) throws IOException, ClassNotFoundException {
        out.writeObject("getSubjectName");
        out.flush();
        out.writeInt(subjectId);
        out.flush();
        Object r = in.readObject();
        return (r instanceof String) ? (String) r : null;
    }

    public Object[] getUserDetails(String login) throws IOException, ClassNotFoundException {
        out.writeObject("getUserDetails");
        out.flush();
        out.writeObject(login);
        out.flush();
        Object r = in.readObject();
        return (r instanceof Object[]) ? (Object[]) r : null;
    }

    public boolean updateUserDetails(String login, String imie, String nazwisko, String miejsce, String telefon, String pesel) throws IOException, ClassNotFoundException {
        out.writeObject("updateUserDetails");
        out.flush();
        out.writeObject(login);
        out.writeObject(imie);
        out.writeObject(nazwisko);
        out.writeObject(miejsce);
        out.writeObject(telefon);
        out.writeObject(pesel);
        out.flush();
        Object resp = in.readObject();
        return (resp instanceof Boolean) && (Boolean) resp;
    }

    public void close() throws IOException {
        if (socket != null && !socket.isClosed()) {
            socket.close();
            logger.info("Połączenie z serwerem zamknięte.");
        }
    }
}