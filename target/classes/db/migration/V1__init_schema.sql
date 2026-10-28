-- Персональный финансовый трекер: начальная схема (PostgreSQL)

CREATE TABLE users (
    id            SERIAL PRIMARY KEY,
    name          VARCHAR(100) NOT NULL,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER' CHECK (role IN ('USER','ADMIN')),
    base_currency VARCHAR(3)   NOT NULL DEFAULT 'RUB' CHECK (base_currency IN ('RUB','USD')),
    monthly_limit NUMERIC(15,2) CHECK (monthly_limit IS NULL OR monthly_limit > 0),
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE accounts (
    id         SERIAL PRIMARY KEY,
    user_id    INT          NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name       VARCHAR(100) NOT NULL,
    type       VARCHAR(20)  NOT NULL CHECK (type IN ('CASH','CARD','E_WALLET','SAVINGS')),
    currency   VARCHAR(3)   NOT NULL DEFAULT 'RUB' CHECK (currency IN ('RUB','USD')),
    balance    NUMERIC(15,2) NOT NULL DEFAULT 0,
    is_active  BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE categories (
    id        SERIAL PRIMARY KEY,
    user_id   INT REFERENCES users(id) ON DELETE CASCADE,       -- NULL = системная
    name      VARCHAR(100) NOT NULL,
    type      VARCHAR(10)  NOT NULL CHECK (type IN ('INCOME','EXPENSE')),
    is_system BOOLEAN      NOT NULL DEFAULT FALSE,
    parent_id INT REFERENCES categories(id) ON DELETE SET NULL,
    icon      VARCHAR(50),
    -- БП6/БП7: системная категория без владельца, пользовательская с владельцем
    CHECK ((is_system AND user_id IS NULL) OR (NOT is_system AND user_id IS NOT NULL))
);

CREATE TABLE transactions (
    id            SERIAL PRIMARY KEY,
    user_id       INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    account_id    INT NOT NULL REFERENCES accounts(id),
    category_id   INT REFERENCES categories(id),
    type          VARCHAR(10) NOT NULL CHECK (type IN ('INCOME','EXPENSE','TRANSFER')),
    amount        NUMERIC(15,2) NOT NULL CHECK (amount > 0),
    currency      VARCHAR(3)  NOT NULL CHECK (currency IN ('RUB','USD')),
    amount_base   NUMERIC(15,2) NOT NULL CHECK (amount_base > 0),
    exchange_rate NUMERIC(10,4) NOT NULL DEFAULT 1.0,
    description   TEXT,
    date          DATE NOT NULL,
    created_at    TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE transfers (
    id                SERIAL PRIMARY KEY,
    user_id           INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    source_account_id INT REFERENCES accounts(id),
    target_account_id INT REFERENCES accounts(id),
    amount            NUMERIC(15,2) NOT NULL CHECK (amount > 0),
    currency          VARCHAR(3)  NOT NULL CHECK (currency IN ('RUB','USD')),
    direction         VARCHAR(10) NOT NULL CHECK (direction IN ('INTERNAL','INCOMING','OUTGOING')),
    description       TEXT,
    date              DATE NOT NULL,
    created_at        TIMESTAMP NOT NULL DEFAULT NOW(),
    CHECK (
        (direction = 'INTERNAL' AND source_account_id IS NOT NULL AND target_account_id IS NOT NULL
                                AND source_account_id <> target_account_id) OR
        (direction = 'INCOMING' AND target_account_id IS NOT NULL AND source_account_id IS NULL) OR
        (direction = 'OUTGOING' AND source_account_id IS NOT NULL AND target_account_id IS NULL)
    )
);

CREATE TABLE budgets (
    id           SERIAL PRIMARY KEY,
    user_id      INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    category_id  INT NOT NULL REFERENCES categories(id),
    limit_amount NUMERIC(15,2) NOT NULL CHECK (limit_amount > 0),
    currency     VARCHAR(3)  NOT NULL CHECK (currency IN ('RUB','USD')),
    period       VARCHAR(10) NOT NULL DEFAULT 'MONTHLY' CHECK (period IN ('MONTHLY')),
    is_active    BOOLEAN NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMP NOT NULL DEFAULT NOW()
);
-- не больше одного активного бюджета на категорию у пользователя
CREATE UNIQUE INDEX uq_budget_active ON budgets(user_id, category_id) WHERE is_active;

CREATE TABLE goals (
    id             SERIAL PRIMARY KEY,
    user_id        INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name           VARCHAR(200) NOT NULL,
    target_amount  NUMERIC(15,2) NOT NULL CHECK (target_amount > 0),
    currency       VARCHAR(3) NOT NULL CHECK (currency IN ('RUB','USD')),
    current_amount NUMERIC(15,2) NOT NULL DEFAULT 0 CHECK (current_amount >= 0),
    deadline       DATE,
    is_active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE recurring_payments (
    id          SERIAL PRIMARY KEY,
    user_id     INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    account_id  INT NOT NULL REFERENCES accounts(id),
    category_id INT REFERENCES categories(id),
    type        VARCHAR(10) NOT NULL CHECK (type IN ('INCOME','EXPENSE')),
    amount      NUMERIC(15,2) NOT NULL CHECK (amount > 0),
    currency    VARCHAR(3)  NOT NULL CHECK (currency IN ('RUB','USD')),
    frequency   VARCHAR(10) NOT NULL CHECK (frequency IN ('DAILY','WEEKLY','MONTHLY','YEARLY')),
    next_date   DATE NOT NULL,
    description TEXT,
    is_active   BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE tags (
    id      SERIAL PRIMARY KEY,
    user_id INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name    VARCHAR(50) NOT NULL,
    color   VARCHAR(7) DEFAULT '#808080' CHECK (color ~ '^#[0-9A-Fa-f]{6}$'),
    UNIQUE (user_id, name)
);

CREATE TABLE transaction_tags (
    transaction_id INT NOT NULL REFERENCES transactions(id) ON DELETE CASCADE,
    tag_id         INT NOT NULL REFERENCES tags(id) ON DELETE CASCADE,
    PRIMARY KEY (transaction_id, tag_id)
);

CREATE TABLE notifications (
    id                SERIAL PRIMARY KEY,
    user_id           INT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    type              VARCHAR(30) NOT NULL CHECK (type IN ('BUDGET_EXCEEDED','MONTHLY_LIMIT_REACHED','GOAL_REACHED')),
    message           TEXT NOT NULL,
    related_entity_id INT,
    is_read           BOOLEAN NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMP NOT NULL DEFAULT NOW()
);

CREATE TABLE exchange_rates (
    id            SERIAL PRIMARY KEY,
    from_currency VARCHAR(3) NOT NULL CHECK (from_currency IN ('RUB','USD')),
    to_currency   VARCHAR(3) NOT NULL CHECK (to_currency IN ('RUB','USD')),
    rate          NUMERIC(10,4) NOT NULL CHECK (rate > 0),
    date          DATE NOT NULL,
    UNIQUE (from_currency, to_currency, date)
);

-- Индексы
CREATE INDEX idx_accounts_user          ON accounts(user_id);
CREATE INDEX idx_categories_user        ON categories(user_id);
CREATE INDEX idx_transactions_user_date ON transactions(user_id, date);
CREATE INDEX idx_transactions_account   ON transactions(account_id);
CREATE INDEX idx_transactions_category  ON transactions(category_id);
CREATE INDEX idx_transfers_user_date    ON transfers(user_id, date);
CREATE INDEX idx_notifications_user     ON notifications(user_id, is_read);
CREATE INDEX idx_recurring_next_date    ON recurring_payments(next_date) WHERE is_active;
