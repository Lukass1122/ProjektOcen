-- ===============================================
-- 1. Usunięcie istniejącej bazy danych i użytkownika
-- ===============================================

DROP DATABASE IF EXISTS system_ocen;
DROP USER IF EXISTS 'app_user'@'localhost';

-- ===============================================
-- 2. Tworzenie nowej bazy danych i użytkownika aplikacji
-- ===============================================

CREATE DATABASE system_ocen;
USE system_ocen;

-- Tworzenie użytkownika aplikacji z odpowiednimi uprawnieniami
CREATE USER 'app_user'@'localhost' IDENTIFIED BY 'baza_danych_mysql1';
GRANT ALL PRIVILEGES ON system_ocen.* TO 'app_user'@'localhost';
FLUSH PRIVILEGES;

-- ===============================================
-- 3. Tworzenie tabeli przedmiotów
-- ===============================================

CREATE TABLE przedmioty (
                            id INT AUTO_INCREMENT PRIMARY KEY,
                            nazwa_przedmiotu VARCHAR(100) NOT NULL UNIQUE
);

-- ===============================================
-- 4. Tworzenie tabeli użytkowników
-- ===============================================

CREATE TABLE uzytkownicy (
                             id INT AUTO_INCREMENT PRIMARY KEY,
                             login VARCHAR(50) NOT NULL UNIQUE,
                             haslo VARCHAR(255) NOT NULL,
                             typ_uzytkownika ENUM('student', 'nauczyciel', 'admin') NOT NULL,
                             id_przedmiotu INT NULL,
                             imie VARCHAR(50) NULL,
                             nazwisko VARCHAR(50) NULL,
                             miejsce_zamieszkania VARCHAR(100) NULL,
                             telefon VARCHAR(20) NULL,
                             pesel VARCHAR(11) NULL,
                             album_nr VARCHAR(6) UNIQUE NULL,
                             FOREIGN KEY (id_przedmiotu) REFERENCES przedmioty(id)
                                 ON DELETE SET NULL
                                 ON UPDATE CASCADE
);

-- ===============================================
-- 5. Tworzenie tabeli ocen
-- ===============================================

CREATE TABLE oceny (
                       id INT AUTO_INCREMENT PRIMARY KEY,
                       id_studenta INT NOT NULL,
                       id_przedmiotu INT NOT NULL,
                       id_nauczyciela INT NOT NULL,
                       ocena TINYINT NOT NULL,
                       opis TEXT NULL,
                       FOREIGN KEY (id_studenta) REFERENCES uzytkownicy(id)
                           ON DELETE CASCADE
                           ON UPDATE CASCADE,
                       FOREIGN KEY (id_przedmiotu) REFERENCES przedmioty(id)
                           ON DELETE CASCADE
                           ON UPDATE CASCADE,
                       FOREIGN KEY (id_nauczyciela) REFERENCES uzytkownicy(id)
                           ON DELETE CASCADE
                           ON UPDATE CASCADE
);

-- ===============================================
-- 6. Dodawanie przedmiotów
-- ===============================================

INSERT INTO przedmioty (nazwa_przedmiotu) VALUES
                                              ('Matematyka'),
                                              ('Fizyka'),
                                              ('Chemia'),
                                              ('WF'),
                                              ('Biologia'),
                                              ('Informatyka');

-- ===============================================
-- 7. Dodawanie użytkowników
-- ===============================================

-- Dodawanie nauczyciela: adamowicz przypisany do WF (id_przedmiotu=4)
INSERT INTO uzytkownicy (login, haslo, typ_uzytkownika, id_przedmiotu, imie, nazwisko, miejsce_zamieszkania, telefon, pesel, album_nr)
VALUES
    ('adamowicz', 'password123', 'nauczyciel', 4, 'Adam', 'Adamowicz', 'Warszawa', '123456789', '12345678901', NULL);

-- Dodawanie studenta: lukasz
INSERT INTO uzytkownicy (login, haslo, typ_uzytkownika, id_przedmiotu, imie, nazwisko, miejsce_zamieszkania, telefon, pesel, album_nr)
VALUES
    ('lukasz', 'studentpass', 'student', NULL, 'Łukasz', 'Kowalski', 'Kraków', '987654321', '10987654321', '000001');

-- Dodawanie admina
INSERT INTO uzytkownicy (login, haslo, typ_uzytkownika, id_przedmiotu, imie, nazwisko, miejsce_zamieszkania, telefon, pesel, album_nr)
VALUES
    ('admin', 'admin', 'admin', NULL, 'Admin', 'Adminowski', 'Gdańsk', '555555555', '55555555555', NULL);

-- ===============================================
-- 8. Dodawanie przykładowych ocen
-- ===============================================

-- Przykładowe oceny dla studenta 'lukasz' przez nauczyciela 'adamowicz'
-- Zakładając, że 'lukasz' ma id=2, 'adamowicz' ma id=1, przedmiot WF ma id=4
INSERT INTO oceny (id_studenta, id_przedmiotu, id_nauczyciela, ocena, opis)
VALUES
    (2, 4, 1, 5, 'Dobry semestr'),
    (2, 4, 1, 4, 'Dobrze radzi sobie z materiałem');

-- ===============================================
-- 9. Sprawdzenie dodanych użytkowników
-- ===============================================

SELECT login, haslo, typ_uzytkownika, id_przedmiotu, imie, nazwisko, album_nr FROM uzytkownicy;
