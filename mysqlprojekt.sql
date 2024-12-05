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
CREATE USER 'app_user'@'localhost' IDENTIFIED BY 'wpisz,swoje,haslo';
GRANT ALL PRIVILEGES ON system_ocen.* TO 'app_user'@'localhost';
FLUSH PRIVILEGES;
INSERT INTO przedmioty (nazwa_przedmiotu) VALUES ('Matematyka');
INSERT INTO przedmioty (nazwa_przedmiotu) VALUES ('Informatyka');

-- Zakładamy, że 'student1' jest w bazie o id = 1 oraz przedmioty mają id = 1 i 2.
INSERT INTO oceny (id_studenta, id_przedmiotu, ocena) VALUES (1, 1, 4.5);
INSERT INTO oceny (id_studenta, id_przedmiotu, ocena) VALUES (1, 2, 5.0);

SELECT * FROM przedmioty;
SELECT * FROM oceny;
SELECT u.login, p.nazwa_przedmiotu, o.ocena
FROM oceny o
         JOIN przedmioty p ON o.id_przedmiotu = p.id
         JOIN uzytkownicy u ON o.id_studenta = u.id;
INSERT INTO przedmioty (nazwa_przedmiotu) VALUES ('Matematyka');
INSERT INTO przedmioty (nazwa_przedmiotu) VALUES ('Informatyka');

-- Zakładamy, że 'student1' jest w bazie o id = 1 oraz przedmioty mają id = 1 i 2.
INSERT INTO oceny (id_studenta, id_przedmiotu, ocena) VALUES (1, 1, 4.5);
INSERT INTO oceny (id_studenta, id_przedmiotu, ocena) VALUES (1, 2, 5.0);

SELECT * FROM przedmioty;
SELECT * FROM oceny;
SELECT u.login, p.nazwa_przedmiotu, o.ocena 
FROM oceny o 
JOIN przedmioty p ON o.id_przedmiotu = p.id 
JOIN uzytkownicy u ON o.id_studenta = u.id;
