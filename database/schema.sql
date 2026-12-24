-- KDBank schema for MySQL 8.0.16 or newer.
-- Coming from version 1? Its tables are different, so run this first:
--   DROP DATABASE kdbank;

CREATE DATABASE IF NOT EXISTS kdbank CHARACTER SET utf8mb4;
USE kdbank;

CREATE TABLE users (
  id              INT AUTO_INCREMENT PRIMARY KEY,
  username        VARCHAR(30)  NOT NULL UNIQUE,
  full_name       VARCHAR(80)  NOT NULL,
  phone           VARCHAR(10)  NOT NULL UNIQUE,
  email           VARCHAR(100) NULL,
  password_hash   VARCHAR(200) NOT NULL,
  role            VARCHAR(10)  NOT NULL DEFAULT 'CUSTOMER',
  failed_logins   INT          NOT NULL DEFAULT 0,
  locked_until    DATETIME     NULL,
  session_version INT          NOT NULL DEFAULT 1,   -- raised to sign out every device
  created_at      DATETIME     NOT NULL,
  CONSTRAINT chk_role CHECK (role IN ('CUSTOMER', 'ADMIN'))
);

CREATE TABLE accounts (
  id             INT AUTO_INCREMENT PRIMARY KEY,
  user_id        INT           NOT NULL,
  account_number CHAR(12)      NOT NULL UNIQUE,
  type           VARCHAR(10)   NOT NULL,
  balance        DECIMAL(15,2) NOT NULL,
  status         VARCHAR(10)   NOT NULL DEFAULT 'ACTIVE',
  created_at     DATETIME      NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id),
  CONSTRAINT chk_balance CHECK (balance >= 0),        -- last line of defence against overdrafts
  CONSTRAINT chk_type CHECK (type IN ('SAVINGS', 'CURRENT')),
  CONSTRAINT chk_status CHECK (status IN ('ACTIVE', 'FROZEN'))
);

CREATE TABLE transactions (
  id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
  account_id           INT           NOT NULL,
  kind                 VARCHAR(12)   NOT NULL,
  amount               DECIMAL(15,2) NOT NULL,
  balance_after        DECIMAL(15,2) NOT NULL,
  counterparty_number  CHAR(12)      NULL,
  counterparty_name    VARCHAR(80)   NULL,
  note                 VARCHAR(80)   NULL,
  reference            VARCHAR(20)   NOT NULL,        -- same value on both sides of a transfer
  request_id           CHAR(36)      NULL,            -- one per form, stops a double click paying twice
  created_at           DATETIME      NOT NULL,
  FOREIGN KEY (account_id) REFERENCES accounts(id),
  UNIQUE KEY uq_request (account_id, request_id),
  KEY ix_statement (account_id, created_at, id),
  CONSTRAINT chk_amount CHECK (amount > 0),
  CONSTRAINT chk_kind CHECK (kind IN ('OPENING', 'DEPOSIT', 'WITHDRAWAL', 'TRANSFER_OUT', 'TRANSFER_IN'))
);

CREATE TABLE payees (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  user_id    INT         NOT NULL,
  account_id INT         NOT NULL,
  nickname   VARCHAR(40) NOT NULL,
  created_at DATETIME    NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id),
  FOREIGN KEY (account_id) REFERENCES accounts(id),
  UNIQUE KEY uq_payee (user_id, account_id)
);

-- Logins, when the app runs in Docker or the cloud. Tomcat reads and writes this table itself.
CREATE TABLE tomcat_sessions (
  session_id    VARCHAR(100) NOT NULL PRIMARY KEY,
  app_name      VARCHAR(255) NULL,
  session_data  MEDIUMBLOB   NULL,
  valid_session CHAR(1)      NOT NULL,
  max_inactive  INT          NOT NULL,
  last_access   BIGINT       NOT NULL,
  KEY ix_app (app_name)
);

CREATE TABLE audit_log (
  id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id    INT          NULL,
  event      VARCHAR(30)  NOT NULL,
  detail     VARCHAR(200) NULL,
  ip         VARCHAR(45)  NULL,
  created_at DATETIME     NOT NULL,
  FOREIGN KEY (user_id) REFERENCES users(id),
  KEY ix_audit_user (user_id, id)
);
