-- Credencial para a autenticação JWT (Especificação 5.3).
-- Armazena apenas o hash BCrypt; a senha em texto nunca é persistida.
ALTER TABLE users ADD COLUMN password_hash VARCHAR(100) NOT NULL;
