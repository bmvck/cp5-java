-- Hibernate 6 persiste UUID da entidade OutboxEvent como BINARY(16) no MySQL.
-- CHAR(36) provoca SQL 1366 ao inserir; limpa linhas de teste e alinha o tipo da PK.
DELETE FROM outbox_event;
ALTER TABLE outbox_event MODIFY COLUMN id BINARY(16) NOT NULL;
