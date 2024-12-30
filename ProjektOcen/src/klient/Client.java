package klient;

import common.AuthenticationResponse;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.swing.*;
import java.io.*;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

/**
 * Klasa Client zarządza komunikacją z serwerem.
 */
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
    /**
     * Metoda logowania użytkownika.
     *
     * @param username Nazwa użytkownika.
     * @param password Hasło użytkownika.
     * @return Obiekt AuthenticationResponse zawierający status logowania oraz informacje o użytkowniku.
     * @throws IOException
     * @throws ClassNotFoundException
     */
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

    // =======================
    // 2) REJESTRACJA
    // =======================
    /**
     * Metoda rejestracji nowego użytkownika.
     *
     * @param username  Nazwa użytkownika.
     * @param password  Hasło użytkownika.
     * @param userType  Typ użytkownika ("student", "nauczyciel").
     * @param imie      Imię użytkownika.
     * @param nazwisko  Nazwisko użytkownika.
     * @param miejsce   Miejsce zamieszkania.
     * @param telefon   Numer telefonu.
     * @param pesel     Numer PESEL.
     * @param subjectId ID przedmiotu (dla nauczyciela).
     * @return Status powodzenia rejestracji.
     * @throws IOException
     * @throws ClassNotFoundException
     */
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
    /**
     * Pobiera oceny przyznane przez nauczyciela dla danego przedmiotu.
     *
     * @param teacherId ID nauczyciela.
     * @param subjectId ID przedmiotu.
     * @return Tablica obiektów z ocenami.
     * @throws IOException
     * @throws ClassNotFoundException
     */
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

    /**
     * Pobiera oceny studenta.
     *
     * @param username Nazwa użytkownika studenta.
     * @return Tablica obiektów z ocenami.
     * @throws IOException
     * @throws ClassNotFoundException
     */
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

    /**
     * Dodaje nową ocenę dla studenta.
     *
     * @param studentLogin Nazwa użytkownika studenta.
     * @param subjectId    ID przedmiotu.
     * @param gradeVal     Wartość oceny.
     * @param teacherId    ID nauczyciela.
     * @return Status powodzenia operacji.
     * @throws IOException
     * @throws ClassNotFoundException
     */
    public boolean addGrade(String studentLogin, int subjectId, int gradeVal, int teacherId)
            throws IOException, ClassNotFoundException {
        out.writeObject("addGrade");
        out.flush();

        out.writeObject(studentLogin);
        out.flush();
        out.writeInt(subjectId);
        out.flush();
        out.writeInt(gradeVal);
        out.flush();
        out.writeInt(teacherId);
        out.flush();

        Object resp = in.readObject();
        if (resp instanceof Boolean) {
            return (Boolean) resp;
        }
        return false;
    }

    /**
     * Edytuje istniejącą ocenę.
     *
     * @param gradeId ID oceny.
     * @param newGrade Nowa wartość oceny.
     * @param newDesc Nowy opis oceny.
     * @return Status powodzenia operacji.
     * @throws IOException
     * @throws ClassNotFoundException
     */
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

    /**
     * Usuwa ocenę na podstawie ID.
     *
     * @param gradeId ID oceny.
     * @return Status powodzenia operacji.
     * @throws IOException
     * @throws ClassNotFoundException
     */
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
    /**
     * Pobiera szczegółowe dane użytkownika.
     *
     * @param login Nazwa użytkownika.
     * @return Tablica obiektów z danymi użytkownika.
     * @throws IOException
     * @throws ClassNotFoundException
     */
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
     * Aktualizuje dane użytkownika.
     *
     * @param login     Nazwa użytkownika.
     * @param imie      Nowe imię.
     * @param nazwisko  Nowe nazwisko.
     * @param miejsce   Nowe miejsce zamieszkania.
     * @param telefon   Nowy numer telefonu.
     * @param pesel     Nowy PESEL.
     * @return Status powodzenia operacji.
     * @throws IOException
     * @throws ClassNotFoundException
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
    /**
     * Pobiera listę wszystkich przedmiotów.
     *
     * @return Lista nazw przedmiotów.
     * @throws IOException
     * @throws ClassNotFoundException
     */
    public List<String> getSubjects()
            throws IOException, ClassNotFoundException {
        out.writeObject("getSubjects");
        out.flush();

        Object r = in.readObject();
        if (r instanceof List<?>) {
            List<?> al = (List<?>) r;
            List<String> list = new ArrayList<>();
            for (Object o: al) {
                list.add(o.toString());
            }
            return list;
        }
        return new ArrayList<>();
    }

    /**
     * Pobiera ID przedmiotu na podstawie jego nazwy.
     *
     * @param subjName Nazwa przedmiotu.
     * @return ID przedmiotu lub null jeśli nie znaleziono.
     * @throws IOException
     * @throws ClassNotFoundException
     */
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

    /**
     * Pobiera nazwę przedmiotu na podstawie jego ID.
     *
     * @param subjectId ID przedmiotu.
     * @return Nazwa przedmiotu lub null jeśli nie znaleziono.
     * @throws IOException
     * @throws ClassNotFoundException
     */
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
    /**
     * Pobiera listę studentów.
     *
     * @return Lista tablic stringów z danymi studentów.
     * @throws IOException
     * @throws ClassNotFoundException
     */
    @SuppressWarnings("unchecked") // Dodana adnotacja, aby uniknąć ostrzeżeń
    public List<String[]> getStudentUsers()
            throws IOException, ClassNotFoundException {
        out.writeObject("getStudentUsers");
        out.flush();

        Object r = in.readObject();
        if (r instanceof List<?>) {
            return (List<String[]>) r;
        }
        return new ArrayList<>();
    }

    /**
     * Pobiera listę nauczycieli.
     *
     * @return Lista tablic stringów z danymi nauczycieli.
     * @throws IOException
     * @throws ClassNotFoundException
     */
    @SuppressWarnings("unchecked") // Dodana adnotacja, aby uniknąć ostrzeżeń
    public List<String[]> getTeacherUsers()
            throws IOException, ClassNotFoundException {
        out.writeObject("getTeacherUsers");
        out.flush();

        Object r = in.readObject();
        if (r instanceof List<?>) {
            return (List<String[]>) r;
        }
        return new ArrayList<>();
    }

    /**
     * Usuwa użytkownika na podstawie nazwy.
     *
     * @param username Nazwa użytkownika do usunięcia.
     * @return Status powodzenia operacji.
     * @throws IOException
     * @throws ClassNotFoundException
     */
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

    /**
     * Aktualizuje hasło użytkownika.
     *
     * @param username Nazwa użytkownika.
     * @param newPass  Nowe hasło.
     * @return Status powodzenia operacji.
     * @throws IOException
     * @throws ClassNotFoundException
     */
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
    /**
     * Zamyka połączenie z serwerem.
     *
     * @throws IOException
     */
    public void close() throws IOException {
        socket.close();
        logger.info("Połączenie z serwerem zamknięte.");
    }
}
