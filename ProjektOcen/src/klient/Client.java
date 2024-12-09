package klient;

import common.AuthenticationResponse;
import java.io.*;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.ArrayList;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public class Client {
    private static final Logger logger = LogManager.getLogger(Client.class);

    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    public Client(String host, int port) throws IOException {
        socket = new Socket(host, port);
        socket.setSoTimeout(10000); // Timeout na odpowiedź serwera ustawiony na 10 sekund
        out = new ObjectOutputStream(socket.getOutputStream());
        in = new ObjectInputStream(socket.getInputStream());
        logger.info("Połączono z serwerem na " + host + ":" + port);
    }

    public AuthenticationResponse login(String username, String password) throws IOException, ClassNotFoundException {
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
        Object response = in.readObject();
        if (response instanceof Integer) {
            return (Integer) response;
        }
        return null;
    }

    public String getSubjectName(int subjectId) throws IOException, ClassNotFoundException {
        out.writeObject("getSubjectName");
        out.flush();
        out.writeInt(subjectId);
        out.flush();
        return (String) in.readObject();
    }

    public List<String> getSubjects() throws IOException, ClassNotFoundException {
        out.writeObject("getSubjects");
        out.flush();
        Object response = in.readObject();
        if (response instanceof List<?>) {
            return (List<String>) response;
        }
        return new ArrayList<>();
    }

    public Integer getSubjectIdByName(String subjectName) throws IOException, ClassNotFoundException {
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

    public Object[][] getGrades(String username) throws IOException, ClassNotFoundException {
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

    public Object[][] getTeacherGrades(int teacherId, int subjectId) throws IOException, ClassNotFoundException {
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

    public boolean addGrade(String studentLogin, int subjectId, double grade) throws IOException, ClassNotFoundException {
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

    public boolean addSubject(String subjectName) throws IOException, ClassNotFoundException {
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

    public boolean registerUser(String username, String password, String userType, Integer subjectId) throws IOException, ClassNotFoundException {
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
        Object response = in.readObject();
        if (response instanceof Boolean) {
            return (Boolean) response;
        }
        return false;
    }

    public boolean editGradeDescription(String student, String grade, String description) throws IOException, ClassNotFoundException {
        out.writeObject("editGradeDescription");
        out.flush();
        out.writeObject(student);
        out.flush();
        out.writeObject(grade);
        out.flush();
        out.writeObject(description);
        out.flush();
        return (Boolean) in.readObject();
    }

    public String getGradeDescription(String student, String grade) throws IOException, ClassNotFoundException {
        out.writeObject("getGradeDescription");
        out.flush();
        out.writeObject(student);
        out.flush();
        out.writeObject(grade);
        out.flush();
        return (String) in.readObject();
    }

    public boolean editGradeAndDescription(String student, String oldGrade, String newGrade, String description) throws IOException, ClassNotFoundException {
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
        return (Boolean) in.readObject();
    }

    public boolean deleteGrade(String studentLogin, String subjectName) throws IOException, ClassNotFoundException {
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

    public boolean deleteSpecificGrade(String studentLogin, Integer subjectId, double grade) throws IOException, ClassNotFoundException {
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

    public boolean updateUserPassword(String username, String newPassword) throws IOException, ClassNotFoundException {
        out.writeObject("updateUserPassword");
        out.flush();
        out.writeObject(username);
        out.flush();
        out.writeObject(newPassword);
        out.flush();
        return (Boolean) in.readObject();
    }

    public boolean deleteUser(String username) throws IOException, ClassNotFoundException {
        out.writeObject("deleteUser");
        out.flush();
        out.writeObject(username);
        out.flush();
        return (Boolean) in.readObject();
    }

    public List<String[]> getStudentUsers() throws IOException, ClassNotFoundException {
        out.writeObject("getStudentUsers");
        out.flush();
        return (List<String[]>) in.readObject();
    }

    public List<String[]> getTeacherUsers() throws IOException, ClassNotFoundException {
        out.writeObject("getTeacherUsers");
        out.flush();
        return (List<String[]>) in.readObject();
    }

    public void close() throws IOException {
        socket.close();
        logger.info("Połączenie z serwerem zostało zamknięte.");
    }
}
