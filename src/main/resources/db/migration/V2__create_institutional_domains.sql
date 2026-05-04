CREATE TABLE institutional_domains (
    id BIGSERIAL PRIMARY KEY,
    domain VARCHAR(255) NOT NULL UNIQUE
);
INSERT INTO institutional_domains (domain) VALUES ('ufmg.br'), ('usp.br'), ('gmail.com');
