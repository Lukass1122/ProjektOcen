package common;

import java.io.Serializable;

public class AuthenticationResponse implements Serializable {
    private static final long serialVersionUID = 1L;
    private boolean success;
    private String userType;

    public AuthenticationResponse(boolean success, String userType) {
        this.success = success;
        this.userType = userType;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getUserType() {
        return userType;
    }
}
