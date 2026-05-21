CREATE TABLE produto (
    id          BINARY(16)   NOT NULL,
    nome        VARCHAR(255) NOT NULL,
    descricao   VARCHAR(1024),
    preco       DECIMAL(19, 2) NOT NULL,
    categoria   VARCHAR(255) NOT NULL,
    PRIMARY KEY (id)
);
