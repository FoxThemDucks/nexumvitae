-- Utilizador MySQL usado pela aplicação Web (evita usar o root).
-- Correr uma vez, como root, depois do criar.sql.
DROP USER IF EXISTS 'nexum'@'localhost';
CREATE USER 'nexum'@'localhost' IDENTIFIED BY 'nexum123';
GRANT SELECT, INSERT, UPDATE, DELETE, EXECUTE ON nexumvitae.* TO 'nexum'@'localhost';
FLUSH PRIVILEGES;
