CREATE DATABASE system_ocen;
USE system_ocen;
CREATE TABLE uzytkownicy (
  id INT AUTO_INCREMENT PRIMARY KEY,
  login VARCHAR(50) NOT NULL,
  haslo VARCHAR(255) NOT NULL,
  typ_uzytkownika ENUM('student', 'nauczyciel') NOT NULL
);
CREATE TABLE przedmioty (
  id INT AUTO_INCREMENT PRIMARY KEY,
  nazwa_przedmiotu VARCHAR(100) NOT NULL
);
CREATE TABLE oceny (
  id INT AUTO_INCREMENT PRIMARY KEY,
  id_studenta INT NOT NULL,
  id_przedmiotu INT NOT NULL,
  ocena DECIMAL(3,2) NOT NULL,
  FOREIGN KEY (id_studenta) REFERENCES uzytkownicy(id),
  FOREIGN KEY (id_przedmiotu) REFERENCES przedmioty(id)
);
INSERT INTO uzytkownicy (login, haslo, typ_uzytkownika) VALUES ('student1', 'haslo1', 'student');
INSERT INTO uzytkownicy (login, haslo, typ_uzytkownika) VALUES ('nauczyciel1', 'haslo2', 'nauczyciel');
CREATE USER 'app_user'@'localhost' IDENTIFIED BY 'baza_danych_sql1';
GRANT ALL PRIVILEGES ON system_ocen.* TO 'app_user'@'localhost';
FLUSH PRIVILEGES;
