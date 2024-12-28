package klient;

import common.AuthenticationResponse;
import java.io.*;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.ArrayList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Klasa Client obsługuje komunikację z serwerem (ClientHandler).
 * Wszelkie metody typu "addGrade", "getTeacherGrades", "registerUser" itp.
 * wysyłają najpierw "akcję" (np. "addGrade"), a następnie potrzebne parametry.
 * Odpowiedzi są odbierane z serwera i zwracane do wywołującego.
 */
public class Client {
    private static final Logger logger = LogManager.getLogger(Client.class);

    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    /**
     * Konstruktor: łączy się z serwerem na dany host i port.
     * Ustawia timeout 10 sekund (socket.setSoTimeout(10000)).
     */
    public Client(String host, int port) throws IOException {
        socket = new Socket(host, port);
        // Timeout na odpowiedź serwera – możesz usunąć lub zmienić
        socket.setSoTimeout(10000);
        out = new ObjectOutputStream(socket.getOutputStream());
        in = new ObjectInputStream(socket.getInputStream());
        logger.info("Połączono z serwerem " + host + ":" + port);
    }

    // =====================
    // 1) Logowanie
    // =====================
    public AuthenticationResponse login(String username, String password)
            throws IOException, ClassNotFoundException {
        out.writeObject("login");
        out.flush();

        out.writeObject(username);
        out.flush();

        out.writeObject(password);
        out.flush();

        // Serwer zwraca obiekt AuthenticationResponse
        return (AuthenticationResponse) in.readObject();
    }

    // =====================
    // 2) Pobranie ID użytkownika (serwer odczytuje to zaraz po login)
    //    i ewentualnie subjectId (dla nauczyciela).
    // =====================
    public int getUserId() throws IOException {
        return in.readInt();
    }

    public Integer getSubjectId() throws IOException, ClassNotFoundException {
        Object response = in.readObject();
        if (response instanceof Integer) {
            return (Integer) response;
        }
        return null;
    }

    // =====================
    // 3) Metody do obsługi ocen
    // =====================
    /**
     * Zwraca oceny studenta w formacie:
     *   [ [subjectName, grade1, desc1, grade2, desc2, ... grade6, desc6],
     *     [subjectName2, ... ],
     *     ... ]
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

    /**
     * Zwraca oceny dla nauczyciela w formacie:
     *   [ [studentLogin, grade1, desc1, grade2, desc2, ..., grade6, desc6],
     *     [studentLogin2, ... ],
     *     ... ]
     */
    public Object[][] getTeacherGrades(int teacherId, int subjectId)
            throws IOException, ClassNotFoundException {
        out.writeObject("getTeacherGrades");
        out.flush();

        out.writeInt(teacherId);
        out.flush();

        out.writeInt(subjectId);
        out.flush();

        Object response = in.readObject();
        if (response instanceof Object[][]) {
            return (Object[][]) response;
        }
        return new Object[0][0];
    }

    /**
     * Dodaje nową ocenę (bez opisu) danemu studentowi na dany przedmiot.
     */
    public boolean addGrade(String studentLogin, int subjectId, double grade)
            throws IOException, ClassNotFoundException {
        out.writeObject("addGrade");
        out.flush();

        out.writeObject(studentLogin);
        out.flush();

        out.writeInt(subjectId);
        out.flush();

        out.writeObject(grade);
        out.flush();

        Object response = in.readObject();
        if (response instanceof Boolean) {
            return (Boolean) response;
        }
        return false;
    }

    /**
     * Edytuje ocenę: zamienia starą ocenę (oldGrade) na nową (newGrade)
     * i ustawia nowy opis (description).
     * Uwaga: W serwerze jest to dość uproszczone (szuka "pierwszej" oceny o wartości oldGrade).
     */
    public boolean editGradeAndDescription(String student, String oldGrade, String newGrade, String description)
            throws IOException, ClassNotFoundException {
        out.writeObject("editGradeAndDescription");
        out.flush();

        out.writeObject(student);
        out.flush();

        out.writeObject(oldGrade);
        out.flush();

        out.writeObject(newGrade);
        out.flush();

        out.writeObject(description);
        out.flush();

        Object resp = in.readObject();
        if (resp instanceof Boolean) {
            return (Boolean) resp;
        }
        return false;
    }

    /**
     * Usuwa konkretną ocenę (double grade) dla studenta i przedmiotu.
     */
    public boolean deleteSpecificGrade(String studentLogin, Integer subjectId, double grade)
            throws IOException, ClassNotFoundException {
        out.writeObject("deleteSpecificGrade");
        out.flush();

        out.writeObject(studentLogin);
        out.flush();

        out.writeInt(subjectId);
        out.flush();

        out.writeObject(grade);
        out.flush();

        Object response = in.readObject();
        if (response instanceof Boolean) {
            return (Boolean) response;
        }
        return false;
    }

    /**
     * Usuwa WSZYSTKIE oceny danego studenta z konkretnego przedmiotu.
     * (Jeśli w ogóle masz tę metodę w serwerze.)
     */
    public boolean deleteGrade(String studentLogin, String subjectName)
            throws IOException, ClassNotFoundException {
        out.writeObject("deleteGrade");
        out.flush();

        out.writeObject(studentLogin);
        out.flush();

        out.writeObject(subjectName);
        out.flush();

        Object response = in.readObject();
        if (response instanceof Boolean) {
            return (Boolean) response;
        }
        return false;
    }

    // =====================
    // 4) Obsługa przedmiotów
    // =====================
    public boolean addSubject(String subjectName)
            throws IOException, ClassNotFoundException {
        out.writeObject("addSubject");
        out.flush();

        out.writeObject(subjectName);
        out.flush();

        Object response = in.readObject();
        if (response instanceof Boolean) {
            return (Boolean) response;
        }
        return false;
    }

    /**
     * Pobiera listę wszystkich przedmiotów (List<String>).
     */
    public List<String> getSubjects()
            throws IOException, ClassNotFoundException {
        out.writeObject("getSubjects");
        out.flush();

        Object response = in.readObject();
        if (response instanceof List<?>) {
            // Bezpieczny cast
            List<?> genericList = (List<?>) response;
            List<String> result = new ArrayList<>();
            for (Object obj : genericList) {
                result.add(obj.toString());
            }
            return result;
        }
        return new ArrayList<>();
    }

    /**
     * Pobiera ID przedmiotu na bazie jego nazwy.
     */
    public Integer getSubjectIdByName(String subjectName)
            throws IOException, ClassNotFoundException {
        out.writeObject("getSubjectId");
        out.flush();

        out.writeObject(subjectName);
        out.flush();

        Object response = in.readObject();
        if (response instanceof Integer) {
            return (Integer) response;
        }
        return null;
    }

    /**
     * Pobiera nazwę przedmiotu z serwera na bazie subjectId.
     */
    public String getSubjectName(int subjectId)
            throws IOException, ClassNotFoundException {
        out.writeObject("getSubjectName");
        out.flush();

        out.writeInt(subjectId);
        out.flush();

        Object resp = in.readObject();
        if (resp instanceof String) {
            return (String) resp;
        }
        return null;
    }

    // =====================
    // 5) Rejestracja użytkownika, pobieranie listy users
    // =====================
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

        // Jeśli nauczyciel, wysyłamy subjectId
        if ("nauczyciel".equals(userType) && subjectId != null) {
            out.writeObject(subjectId);
            out.flush();
        }

        Object response = in.readObject();
        if (response instanceof Boolean) {
            return (Boolean) response;
        }
        return false;
    }

    public List<String[]> getStudentUsers()
            throws IOException, ClassNotFoundException {
        out.writeObject("getStudentUsers");
        out.flush();

        Object response = in.readObject();
        if (response instanceof List) {
            return (List<String[]>) response;
        }
        return new ArrayList<>();
    }

    public List<String[]> getTeacherUsers()
            throws IOException, ClassNotFoundException {
        out.writeObject("getTeacherUsers");
        out.flush();

        Object response = in.readObject();
        if (response instanceof List) {
            return (List<String[]>) response;
        }
        return new ArrayList<>();
    }

    // =====================
    // 6) Edycja/usunięcie użytkownika
    // =====================
    public boolean updateUserPassword(String username, String newPassword)
            throws IOException, ClassNotFoundException {
        out.writeObject("updateUserPassword");
        out.flush();

        out.writeObject(username);
        out.flush();

        out.writeObject(newPassword);
        out.flush();

        Object resp = in.readObject();
        if (resp instanceof Boolean) {
            return (Boolean) resp;
        }
        return false;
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

    // =====================
    // 7) Zamknięcie połączenia
    // =====================
    public void close() throws IOException {
        socket.close();
        logger.info("Połączenie z serwerem zamknięte.");
    }
}
