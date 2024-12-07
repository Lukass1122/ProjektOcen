package serwer;

public class User {
    private int id;
    private String login;
    private String userType;
    private Integer subjectId;

    public User(int id, String login, String userType, Integer subjectId) {
        this.id = id;
        this.login = login;
        this.userType = userType;
        this.subjectId = subjectId;
    }

    public int getId() {
        return id;
    }

    public String getLogin() {
        return login;
    }

    public String getUserType() {
        return userType;
    }

    public Integer getSubjectId() {
        return subjectId;
    }
}
