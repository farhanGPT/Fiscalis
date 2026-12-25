-- Fiscalis MySQL 8 schema. Copy to src/main/resources/db/schema.sql.
-- SchemaInitializer runs it statement by statement: ignore lines starting with "--", split on ";" at line end.
-- (Do not put semicolons inside statements, no triggers.) The database itself is created by SchemaInitializer
-- (CREATE DATABASE IF NOT EXISTS fiscalis ...) over a connection without a default schema.
-- All money columns DECIMAL(15,2). Everything is IF NOT EXISTS so the app can start repeatedly.

CREATE TABLE IF NOT EXISTS users (
  user_id         CHAR(36)      NOT NULL PRIMARY KEY,
  cnic            CHAR(13)      NOT NULL UNIQUE,
  full_name       VARCHAR(100)  NOT NULL,
  email           VARCHAR(120)  NOT NULL,
  password_hash   VARCHAR(100)  NOT NULL,
  user_role       ENUM('TAXPAYER','CONSULTANT','FBR_OFFICER') NOT NULL,
  failed_attempts INT           NOT NULL DEFAULT 0,
  locked_until    DATETIME      NULL,
  last_login      DATETIME      NULL,
  created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS taxpayers (
  user_id    CHAR(36)    NOT NULL PRIMARY KEY,
  ntn        VARCHAR(9)  NULL UNIQUE,
  category   ENUM('SALARIED','BUSINESS','IT_FREELANCE_EXPORT') NULL,
  atl_status ENUM('NON_FILER','FILER') NOT NULL DEFAULT 'NON_FILER',
  address    VARCHAR(200) NULL,
  mobile     VARCHAR(15)  NULL,
  CONSTRAINT fk_taxpayer_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE IF NOT EXISTS consultants (
  user_id   CHAR(36)     NOT NULL PRIMARY KEY,
  firm_name VARCHAR(120) NOT NULL,
  CONSTRAINT fk_consultant_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE IF NOT EXISTS fbr_officers (
  user_id      CHAR(36)     NOT NULL PRIMARY KEY,
  officer_code VARCHAR(20)  NOT NULL UNIQUE,
  designation  VARCHAR(100) NOT NULL,
  CONSTRAINT fk_officer_user FOREIGN KEY (user_id) REFERENCES users(user_id)
);

CREATE TABLE IF NOT EXISTS consultant_clients (
  consultant_id CHAR(36) NOT NULL,
  client_id     CHAR(36) NOT NULL,
  linked_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (consultant_id, client_id),
  CONSTRAINT fk_cc_consultant FOREIGN KEY (consultant_id) REFERENCES consultants(user_id),
  CONSTRAINT fk_cc_client FOREIGN KEY (client_id) REFERENCES taxpayers(user_id)
);

CREATE TABLE IF NOT EXISTS tax_rate_config (
  tax_year                     INT           NOT NULL PRIMARY KEY,
  export_rate                  DECIMAL(7,4)  NOT NULL,
  surcharge_threshold          DECIMAL(15,2) NOT NULL,
  surcharge_rate_salaried      DECIMAL(5,2)  NOT NULL,
  surcharge_rate_non_salaried  DECIMAL(5,2)  NOT NULL,
  non_filer_surcharge_rate     DECIMAL(5,2)  NOT NULL,
  late_penalty_per_day         DECIMAL(15,2) NOT NULL,
  late_penalty_cap_percent     DECIMAL(5,2)  NOT NULL,
  late_penalty_minimum         DECIMAL(15,2) NOT NULL,
  filing_deadline              DATE          NOT NULL
);

CREATE TABLE IF NOT EXISTS tax_slabs (
  slab_id      INT AUTO_INCREMENT PRIMARY KEY,
  tax_year     INT           NOT NULL,
  slab_type    ENUM('SALARIED','NON_SALARIED') NOT NULL,
  lower_bound  DECIMAL(15,2) NOT NULL,
  upper_bound  DECIMAL(15,2) NULL,
  fixed_amount DECIMAL(15,2) NOT NULL,
  rate_percent DECIMAL(5,2)  NOT NULL,
  UNIQUE KEY uq_slab (tax_year, slab_type, lower_bound),
  CONSTRAINT fk_slab_year FOREIGN KEY (tax_year) REFERENCES tax_rate_config(tax_year)
);

CREATE TABLE IF NOT EXISTS tax_returns (
  return_id               CHAR(36)      NOT NULL PRIMARY KEY,
  user_id                 CHAR(36)      NOT NULL,
  tax_year                INT           NOT NULL,
  income_source_type      ENUM('SALARIED','BUSINESS','IT_FREELANCE_EXPORT') NOT NULL,
  gross_income            DECIMAL(15,2) NOT NULL DEFAULT 0,
  withholding_tax_paid    DECIMAL(15,2) NOT NULL DEFAULT 0,
  tax_credits             DECIMAL(15,2) NOT NULL DEFAULT 0,
  calculated_tax_liability DECIMAL(15,2) NOT NULL DEFAULT 0,
  current_state           ENUM('DRAFT','SUBMITTED','UNDER_AUDIT','NOTICE_ISSUED') NOT NULL DEFAULT 'DRAFT',
  submission_date         DATETIME      NULL,
  filer_at_submission     BOOLEAN       NULL,
  created_at              DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uq_return_year (user_id, tax_year),
  CONSTRAINT fk_return_taxpayer FOREIGN KEY (user_id) REFERENCES taxpayers(user_id)
);

CREATE TABLE IF NOT EXISTS income_entries (
  entry_id    INT AUTO_INCREMENT PRIMARY KEY,
  return_id   CHAR(36)      NOT NULL,
  income_type VARCHAR(40)   NOT NULL,
  description VARCHAR(120)  NULL,
  amount      DECIMAL(15,2) NOT NULL,
  UNIQUE KEY uq_income (return_id, income_type),
  CONSTRAINT fk_income_return FOREIGN KEY (return_id) REFERENCES tax_returns(return_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS withholding_entries (
  entry_id  INT AUTO_INCREMENT PRIMARY KEY,
  return_id CHAR(36)      NOT NULL,
  type      VARCHAR(40)   NOT NULL,
  amount    DECIMAL(15,2) NOT NULL,
  UNIQUE KEY uq_withholding (return_id, type),
  CONSTRAINT fk_wh_return FOREIGN KEY (return_id) REFERENCES tax_returns(return_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS wealth_statements (
  wealth_id                  CHAR(36)      NOT NULL PRIMARY KEY,
  return_id                  CHAR(36)      NOT NULL UNIQUE,
  total_assets_current       DECIMAL(15,2) NOT NULL DEFAULT 0,
  total_assets_previous      DECIMAL(15,2) NOT NULL DEFAULT 0,
  total_liabilities_current  DECIMAL(15,2) NOT NULL DEFAULT 0,
  total_liabilities_previous DECIMAL(15,2) NOT NULL DEFAULT 0,
  personal_expenses          DECIMAL(15,2) NOT NULL DEFAULT 0,
  reconciled_variance        DECIMAL(15,2) NOT NULL DEFAULT 0,
  is_balanced                BOOLEAN       NOT NULL DEFAULT FALSE,
  opening_balances_entered   BOOLEAN       NOT NULL DEFAULT FALSE,
  CONSTRAINT fk_wealth_return FOREIGN KEY (return_id) REFERENCES tax_returns(return_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS asset_ledger (
  asset_id                  CHAR(36)      NOT NULL PRIMARY KEY,
  wealth_id                 CHAR(36)      NOT NULL,
  asset_category            ENUM('PROPERTY','VEHICLE','BANK_ACCOUNT','CASH') NOT NULL,
  description               VARCHAR(150)  NOT NULL,
  purchase_value_historical DECIMAL(15,2) NOT NULL,
  acquisition_date          DATE          NOT NULL,
  CONSTRAINT chk_asset_value CHECK (purchase_value_historical > 0),
  CONSTRAINT fk_asset_wealth FOREIGN KEY (wealth_id) REFERENCES wealth_statements(wealth_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS payment_slips (
  slip_id           CHAR(36)      NOT NULL PRIMARY KEY,
  return_id         CHAR(36)      NOT NULL,
  psid_number       CHAR(17)      NOT NULL UNIQUE,
  amount_due        DECIMAL(15,2) NOT NULL,
  due_date          DATE          NOT NULL,
  payment_status    ENUM('UNPAID','PAID','PENDING_RECONCILIATION') NOT NULL DEFAULT 'UNPAID',
  issued_date       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  payment_date      DATETIME      NULL,
  payment_method    VARCHAR(20)   NULL,
  gateway_reference VARCHAR(30)   NULL,
  cpr_number        VARCHAR(20)   NULL UNIQUE,
  CONSTRAINT chk_psid CHECK (psid_number REGEXP '^[0-9]{17}$'),
  CONSTRAINT fk_slip_return FOREIGN KEY (return_id) REFERENCES tax_returns(return_id)
);

CREATE TABLE IF NOT EXISTS audit_log (
  log_id     CHAR(36)     NOT NULL PRIMARY KEY,
  return_id  CHAR(36)     NOT NULL,
  officer_id CHAR(36)     NOT NULL,
  reason     VARCHAR(500) NOT NULL,
  line_item  VARCHAR(200) NULL,
  logged_at  DATETIME     NOT NULL,
  CONSTRAINT fk_log_return FOREIGN KEY (return_id) REFERENCES tax_returns(return_id),
  CONSTRAINT fk_log_officer FOREIGN KEY (officer_id) REFERENCES fbr_officers(user_id)
);

CREATE TABLE IF NOT EXISTS audit_notices (
  notice_id         VARCHAR(30)   NOT NULL PRIMARY KEY,
  return_id         CHAR(36)      NOT NULL,
  section_code      ENUM('SECTION_177','SECTION_122') NOT NULL,
  notice_reason     VARCHAR(1000) NOT NULL,
  line_item         VARCHAR(500)  NOT NULL,
  response_deadline DATE          NOT NULL,
  issued_date       DATETIME      NOT NULL,
  issued_by         CHAR(36)      NOT NULL,
  notice_text       TEXT          NOT NULL,
  CONSTRAINT fk_notice_return FOREIGN KEY (return_id) REFERENCES tax_returns(return_id),
  CONSTRAINT fk_notice_officer FOREIGN KEY (issued_by) REFERENCES fbr_officers(user_id)
);

CREATE TABLE IF NOT EXISTS action_log (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  user_id       CHAR(36)     NOT NULL,
  acting_for_id CHAR(36)     NULL,
  action        VARCHAR(100) NOT NULL,
  logged_at     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ===== Finance Act configuration (static reference data; see TAX_RULES.md) =====
INSERT IGNORE INTO tax_rate_config VALUES
 (2026, 0.2500, 10000000.00, 9.00, 10.00, 20.00, 1000.00, 25.00, 5000.00, '2026-09-30'),
 (2027, 0.2500, 10000000.00, 0.00, 10.00, 20.00, 1000.00, 25.00, 5000.00, '2027-09-30');

-- Salaried, tax year 2026 (Finance Act 2025)
INSERT IGNORE INTO tax_slabs (tax_year, slab_type, lower_bound, upper_bound, fixed_amount, rate_percent) VALUES
 (2026,'SALARIED',       0.00,  600000.00,      0.00,  0.00),
 (2026,'SALARIED',  600000.00, 1200000.00,      0.00,  1.00),
 (2026,'SALARIED', 1200000.00, 2200000.00,   6000.00, 11.00),
 (2026,'SALARIED', 2200000.00, 3200000.00, 116000.00, 23.00),
 (2026,'SALARIED', 3200000.00, 4100000.00, 346000.00, 30.00),
 (2026,'SALARIED', 4100000.00,       NULL, 616000.00, 35.00);

-- Salaried, tax year 2027 (Finance Act 2026, eight slabs)
INSERT IGNORE INTO tax_slabs (tax_year, slab_type, lower_bound, upper_bound, fixed_amount, rate_percent) VALUES
 (2027,'SALARIED',       0.00,  600000.00,       0.00,  0.00),
 (2027,'SALARIED',  600000.00, 1200000.00,       0.00,  1.00),
 (2027,'SALARIED', 1200000.00, 2200000.00,    6000.00, 11.00),
 (2027,'SALARIED', 2200000.00, 3200000.00,  116000.00, 20.00),
 (2027,'SALARIED', 3200000.00, 4100000.00,  316000.00, 25.00),
 (2027,'SALARIED', 4100000.00, 5600000.00,  541000.00, 29.00),
 (2027,'SALARIED', 5600000.00, 7000000.00,  976000.00, 32.00),
 (2027,'SALARIED', 7000000.00,       NULL, 1424000.00, 35.00);

-- Non-salaried individuals and AOPs (business), same table for 2026 and 2027 (verify rows 3-6 for 2027)
INSERT IGNORE INTO tax_slabs (tax_year, slab_type, lower_bound, upper_bound, fixed_amount, rate_percent) VALUES
 (2026,'NON_SALARIED',       0.00,  600000.00,       0.00,  0.00),
 (2026,'NON_SALARIED',  600000.00, 1200000.00,       0.00, 15.00),
 (2026,'NON_SALARIED', 1200000.00, 1600000.00,   90000.00, 20.00),
 (2026,'NON_SALARIED', 1600000.00, 3200000.00,  170000.00, 30.00),
 (2026,'NON_SALARIED', 3200000.00, 5600000.00,  650000.00, 40.00),
 (2026,'NON_SALARIED', 5600000.00,       NULL, 1610000.00, 45.00),
 (2027,'NON_SALARIED',       0.00,  600000.00,       0.00,  0.00),
 (2027,'NON_SALARIED',  600000.00, 1200000.00,       0.00, 15.00),
 (2027,'NON_SALARIED', 1200000.00, 1600000.00,   90000.00, 20.00),
 (2027,'NON_SALARIED', 1600000.00, 3200000.00,  170000.00, 30.00),
 (2027,'NON_SALARIED', 3200000.00, 5600000.00,  650000.00, 40.00),
 (2027,'NON_SALARIED', 5600000.00,       NULL, 1610000.00, 45.00);
