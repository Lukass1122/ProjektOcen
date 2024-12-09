!!!!!!!!!!UWAGA!!!!!!!!!! PAMIĘTAJ ABY ZMIENIĆ DANE LOGOWANIA W PONIŻSZYCH POLECENIACH !!!!!!!!!!!


-- Resetowanie bazy danych
DROP DATABASE IF EXISTS system_ocen;
DROP USER IF EXISTS 'app_user'@'localhost';

-- Tworzenie nowej bazy danych
CREATE DATABASE system_ocen;
USE system_ocen;

-- Tworzenie tabeli przedmiotów
CREATE TABLE przedmioty (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nazwa_przedmiotu VARCHAR(100) NOT NULL UNIQUE
);

-- Tworzenie tabeli użytkowników
CREATE TABLE uzytkownicy (
  id INT AUTO_INCREMENT PRIMARY KEY,
  login VARCHAR(50) NOT NULL UNIQUE,
  haslo VARCHAR(255) NOT NULL,
  typ_uzytkownika ENUM('student', 'nauczyciel') NOT NULL,
  id_przedmiotu INT NULL,
  FOREIGN KEY (id_przedmiotu) REFERENCES przedmioty(id)
    ON DELETE SET NULL
    ON UPDATE CASCADE
);

-- Tworzenie tabeli ocen
CREATE TABLE oceny (
  id INT AUTO_INCREMENT PRIMARY KEY,
  id_studenta INT NOT NULL,
  id_przedmiotu INT NOT NULL,
  ocena TINYINT NOT NULL,
  FOREIGN KEY (id_studenta) REFERENCES uzytkownicy(id)
    ON DELETE CASCADE
    ON UPDATE CASCADE,
  FOREIGN KEY (id_przedmiotu) REFERENCES przedmioty(id)
    ON DELETE CASCADE
    ON UPDATE CASCADE
);

-- Tworzenie użytkownika aplikacji
CREATE USER 'app_user'@'localhost' IDENTIFIED BY 'baza_danych_sql1';
GRANT ALL PRIVILEGES ON system_ocen.* TO 'app_user'@'localhost';
FLUSH PRIVILEGES;

-- Dodawanie przedmiotów
INSERT INTO przedmioty (nazwa_przedmiotu) VALUES 
('Matematyka'), 
('Fizyka'), 
('Chemia'), 
('WF'), 
('Biologia'),
('Informatyka');

-- Dodawanie nauczyciela: adamowicz przypisany do WF (id_przedmiotu=4)
INSERT INTO uzytkownicy (login, haslo, typ_uzytkownika, id_przedmiotu) VALUES 
('adamowicz', 'password123', 'nauczyciel', 4);

-- Dodawanie studenta: lukasz
INSERT INTO uzytkownicy (login, haslo, typ_uzytkownika, id_przedmiotu) VALUES 
('lukasz', 'studentpass', 'student', NULL);

-- Dodawanie admina
ALTER TABLE uzytkownicy MODIFY COLUMN typ_uzytkownika ENUM('student', 'nauczyciel', 'admin') NOT NULL;

INSERT INTO uzytkownicy (login, haslo, typ_uzytkownika, id_przedmiotu)
VALUES ('admin', 'admin', 'admin', NULL);

-- Dodawanie tabeli z opisami ocen
ALTER TABLE oceny ADD COLUMN opis TEXT NULL;
