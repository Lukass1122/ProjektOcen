package serwer;

// Klasa User - reprezentuje użytkownika systemu ocen
public class User implements java.io.Serializable {
    private int id; // Identyfikator użytkownika
    private String login; // Nazwa użytkownika
    private String userType; // Typ użytkownika (np. student, nauczyciel)

    // Konstruktor klasy User - inicjuje obiekt użytkownika z podanymi parametrami
    public User(int id, String login, String userType) {
        this.id = id; // Przypisanie identyfikatora użytkownika
        this.login = login; // Przypisanie nazwy użytkownika
        this.userType = userType; // Przypisanie typu użytkownika
    }

    // Getter dla identyfikatora użytkownika
    public int getId() {
        return id;
    }

    // Getter dla nazwy użytkownika
    public String getLogin() {
        return login;
    }

    // Getter dla typu użytkownika
    public String getUserType() {
        return userType;
    }
}
