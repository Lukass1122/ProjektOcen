package serwer;

import java.io.Serializable;

/**
 * Klasa User reprezentuje użytkownika systemu.
 */
public class User implements Serializable {
    private int id;
    private String login;
    private String userType; // "student", "nauczyciel", "admin"
    private Integer subjectId;
    private String imie;
    private String nazwisko;
    private String miejsceZamieszkania;
    private String telefon;
    private String pesel;
    private String albumNr;

    // Konstruktor zgodny z danymi pobranymi z bazy
    public User(int id, String login, String userType, Integer subjectId,
                String imie, String nazwisko, String miejsceZamieszkania,
                String telefon, String pesel, String albumNr) {
        this.id = id;
        this.login = login;
        this.userType = userType;
        this.subjectId = subjectId;
        this.imie = imie;
        this.nazwisko = nazwisko;
        this.miejsceZamieszkania = miejsceZamieszkania;
        this.telefon = telefon;
        this.pesel = pesel;
        this.albumNr = albumNr;
    }

    // Gettery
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

    public String getImie() {
        return imie;
    }

    public String getNazwisko() {
        return nazwisko;
    }

    public String getMiejsceZamieszkania() {
        return miejsceZamieszkania;
    }

    public String getTelefon() {
        return telefon;
    }

    public String getPesel() {
        return pesel;
    }

    public String getAlbumNr() {
        return albumNr;
    }

    // Settery (opcjonalne, w zależności od potrzeb)
    public void setPassword(String newPassword) {
        // Implementacja zmiany hasła
    }

    public void setUserType(String newUserType) {
        this.userType = newUserType;
    }

    public void setImie(String imie) {
        this.imie = imie;
    }

    public void setNazwisko(String nazwisko) {
        this.nazwisko = nazwisko;
    }

    public void setMiejsceZamieszkania(String miejsceZamieszkania) {
        this.miejsceZamieszkania = miejsceZamieszkania;
    }

    public void setTelefon(String telefon) {
        this.telefon = telefon;
    }

    public void setPesel(String pesel) {
        this.pesel = pesel;
    }

    public void setAlbumNr(String albumNr) {
        this.albumNr = albumNr;
    }
}
