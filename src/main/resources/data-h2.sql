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

-- Начальный курс (заглушка)
INSERT INTO exchange_rates (from_currency, to_currency, rate, date) VALUES
    ('USD', 'RUB', 90.0000, CURRENT_DATE),
    ('RUB', 'USD', 0.0111,  CURRENT_DATE);
