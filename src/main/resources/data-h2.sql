-- Демо-пользователи (только для разработки):
-- demo@mail.ru / demo123, admin@mail.ru / admin123
INSERT INTO users (name, email, password_hash, role, base_currency, enabled, created_at) VALUES
    ('Демо', 'demo@mail.ru', '$2a$10$90dvudG8YPGrhMw0TjwNWOXKQP4yD/lZafCMqUj/PbDMWpIX/CGfa', 'USER', 'RUB', TRUE, CURRENT_TIMESTAMP),
    ('Администратор', 'admin@mail.ru', '$2a$10$.rkcf3oQ7Ap.KaCrhv6Rbu9Jb2yD3uBGrKizaf/P4yLL9heuW2TjO', 'ADMIN', 'RUB', TRUE, CURRENT_TIMESTAMP);
-- Системные категории (БП6)
INSERT INTO categories (user_id, name, type, is_system, icon) VALUES
    (NULL, 'Продукты',    'EXPENSE', TRUE, '🛒'),
    (NULL, 'ЖКХ',         'EXPENSE', TRUE, '🏠'),
    (NULL, 'Лекарства',   'EXPENSE', TRUE, '💊'),
    (NULL, 'Налоги',      'EXPENSE', TRUE, '🧾'),
    (NULL, 'Транспорт',   'EXPENSE', TRUE, '🚌'),
    (NULL, 'Развлечения', 'EXPENSE', TRUE, '🎬'),
    (NULL, 'Зарплата',    'INCOME',  TRUE, '💼'),
    (NULL, 'Переводы',    'INCOME',  TRUE, '🔁'),
    (NULL, 'Подработка',  'INCOME',  TRUE, '🛠');

-- Демо-счёт и операции, чтобы кабинет не был пустым (баланс 46000 = 50000 - 2500 - 1500)
INSERT INTO accounts (user_id, name, type, currency, balance, is_active, created_at) VALUES
    (1, 'Основная карта', 'CARD', 'RUB', 46000.00, TRUE, CURRENT_TIMESTAMP);

INSERT INTO transactions (user_id, account_id, category_id, type, amount, currency, amount_base, exchange_rate, description, date, created_at) VALUES
    (1, 1, (SELECT id FROM categories WHERE name = 'Зарплата'),  'INCOME',  50000.00, 'RUB', 50000.00, 1.0, 'Зарплата за месяц', CURRENT_DATE, CURRENT_TIMESTAMP),
    (1, 1, (SELECT id FROM categories WHERE name = 'Продукты'),  'EXPENSE',  2500.00, 'RUB',  2500.00, 1.0, 'Продукты на неделю', CURRENT_DATE, CURRENT_TIMESTAMP),
    (1, 1, (SELECT id FROM categories WHERE name = 'Транспорт'), 'EXPENSE',  1500.00, 'RUB',  1500.00, 1.0, 'Проездной', CURRENT_DATE, CURRENT_TIMESTAMP);

-- Начальный курс (заглушка)
INSERT INTO exchange_rates (from_currency, to_currency, rate, date) VALUES
    ('USD', 'RUB', 90.0000, CURRENT_DATE),
    ('RUB', 'USD', 0.0111,  CURRENT_DATE);
