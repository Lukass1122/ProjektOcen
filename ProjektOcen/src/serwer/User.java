package serwer;

public class User implements java.io.Serializable {
    private int id;
    private String login;
    private String userType;

    public User(int id, String login, String userType) {
        this.id = id;
        this.login = login;
        this.userType = userType;
    }

    // Gettery i ewentualnie settery
    public int getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public String getUserType() {
        return userType;
    }
}
