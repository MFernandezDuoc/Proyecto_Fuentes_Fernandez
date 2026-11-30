-- Base de datos y usuario del microservicio PanalSuite.
-- Las tablas (app_users, tickets, ticket_comments, ticket_evidences, ticket_history)
-- las crea automaticamente Spring Boot con hibernate.ddl-auto=update.
-- Ejecutar con: mysql -u root -p < setup-db.sql

CREATE DATABASE IF NOT EXISTS panalsuite
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'panalsuite'@'localhost' IDENTIFIED BY 'panalsuite';
GRANT ALL PRIVILEGES ON panalsuite.* TO 'panalsuite'@'localhost';
FLUSH PRIVILEGES;
