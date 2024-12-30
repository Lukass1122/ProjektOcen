package common;

import java.io.Serializable;

/**
 * Klasa AuthenticationResponse reprezentuje odpowiedź serwera na próbę logowania.
 */
public class AuthenticationResponse implements Serializable {
    private static final long serialVersionUID = 1L;
    private boolean success;
    private String userType;
    private int userId;
    private Integer subjectId; // Może być null dla studentów i adminów

    public AuthenticationResponse(boolean success, String userType, int userId, Integer subjectId) {
        this.success = success;
        this.userType = userType;
        this.userId = userId;
        this.subjectId = subjectId;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getUserType() {
        return userType;
    }

    public int getUserId() {
        return userId;
    }

    public Integer getSubjectId() {
        return subjectId;
    }
}
