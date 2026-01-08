-- Settlement Service Database Schema
-- V1: Initial settlement tables

-- Settlement Instruction Table
CREATE TABLE settlement_instruction (
    instruction_id BIGINT IDENTITY(1,1) PRIMARY KEY,
    account_code VARCHAR(50) NOT NULL,
    counterparty_code VARCHAR(50) NOT NULL,
    custody_account VARCHAR(100) NOT NULL,
    depository_code VARCHAR(50) NULL,
    agent_bank_bic VARCHAR(11) NULL,
    beneficiary_bic VARCHAR(11) NULL,
    cash_account VARCHAR(50) NULL,
    instruction_type VARCHAR(20) NOT NULL,
    is_active BIT NOT NULL DEFAULT 1,
    created_at DATETIME2 NOT NULL DEFAULT GETDATE(),
    updated_at DATETIME2 NOT NULL DEFAULT GETDATE(),

    CONSTRAINT uq_settlement_instruction_account_counterparty
        UNIQUE (account_code, counterparty_code)
);

-- Index for settlement instruction lookup
CREATE INDEX idx_settlement_instruction_account ON settlement_instruction(account_code);
CREATE INDEX idx_settlement_instruction_active ON settlement_instruction(is_active);

-- Settlement Table
CREATE TABLE settlement (
    settlement_id BIGINT IDENTITY(1,1) PRIMARY KEY,
    trade_id VARCHAR(50) NOT NULL UNIQUE,
    external_trade_id VARCHAR(100) NULL,
    account_id BIGINT NOT NULL,
    account_code VARCHAR(50) NOT NULL,
    instrument_id BIGINT NOT NULL,
    symbol VARCHAR(20) NOT NULL,
    counterparty_id BIGINT NOT NULL,
    counterparty_code VARCHAR(50) NOT NULL,
    side VARCHAR(10) NOT NULL,
    quantity DECIMAL(18, 8) NOT NULL,
    price DECIMAL(18, 8) NOT NULL,
    gross_amount DECIMAL(18, 4) NOT NULL,
    fees DECIMAL(18, 4) NULL,
    net_amount DECIMAL(18, 4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    trade_date DATE NOT NULL,
    settlement_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    settlement_instruction_id VARCHAR(100) NULL,
    custodian_reference VARCHAR(100) NULL,
    failure_reason VARCHAR(500) NULL,
    created_at DATETIME2 NOT NULL DEFAULT GETDATE(),
    updated_at DATETIME2 NOT NULL DEFAULT GETDATE(),
    settled_at DATETIME2 NULL,
    version BIGINT NOT NULL DEFAULT 0
);

-- Indexes for settlement queries
CREATE INDEX idx_settlement_trade_id ON settlement(trade_id);
CREATE INDEX idx_settlement_account_code ON settlement(account_code);
CREATE INDEX idx_settlement_settlement_date ON settlement(settlement_date);
CREATE INDEX idx_settlement_status ON settlement(status);
CREATE INDEX idx_settlement_counterparty ON settlement(counterparty_code);
CREATE INDEX idx_settlement_date_status ON settlement(settlement_date, status);

-- Trigger to update updated_at timestamp
CREATE TRIGGER trg_settlement_updated_at
ON settlement
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE settlement
    SET updated_at = GETDATE()
    FROM settlement s
    INNER JOIN inserted i ON s.settlement_id = i.settlement_id;
END;
GO

CREATE TRIGGER trg_settlement_instruction_updated_at
ON settlement_instruction
AFTER UPDATE
AS
BEGIN
    SET NOCOUNT ON;
    UPDATE settlement_instruction
    SET updated_at = GETDATE()
    FROM settlement_instruction s
    INNER JOIN inserted i ON s.instruction_id = i.instruction_id;
END;
GO

-- Insert sample settlement instructions
INSERT INTO settlement_instruction (account_code, counterparty_code, custody_account, depository_code, instruction_type)
VALUES
    ('ACC001', 'CP001', 'CUST-001-DTC', 'DTC', 'DVP'),
    ('ACC001', 'CP002', 'CUST-001-EUROCLEAR', 'EUROCLEAR', 'DVP'),
    ('ACC002', 'CP001', 'CUST-002-DTC', 'DTC', 'DVP');
