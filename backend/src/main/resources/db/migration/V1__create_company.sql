-- Companies whose occupational health is managed by SST Hub.
-- cnpj: 14 uppercase characters (numeric or alphanumeric format, IN RFB 2.229/2024), no punctuation.
-- Collation utf8mb4_0900_ai_ci makes name searches case- and accent-insensitive.
CREATE TABLE company (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    legal_name  VARCHAR(150) NOT NULL,
    trade_name  VARCHAR(150) NULL,
    cnpj        CHAR(14)     NOT NULL,
    created_at  TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at  TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_company PRIMARY KEY (id),
    CONSTRAINT uk_company_cnpj UNIQUE (cnpj)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE INDEX ix_company_legal_name ON company (legal_name);
