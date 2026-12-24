-- Optional sample customers for trying the app on your own computer.
-- Everyone's password is Passbook-2026, which is public. Never load this file on a real server.
USE kdbank;

INSERT INTO users(id, username, full_name, phone, email, password_hash, role, created_at) VALUES
  (1, 'john',  'John Doe',     '9876543210', 'john@example.com',  'pbkdf2$600000$t9496JnUmb66bqlqKuM6lA==$a3dekj2KxmzB2290yZ1TguEK6XU7qqG8DRtyrH1/HdA=', 'CUSTOMER', '2026-01-05 10:00:00'),
  (2, 'priya', 'Priya Raman',  '9876543211', 'priya@example.com', 'pbkdf2$600000$t9496JnUmb66bqlqKuM6lA==$a3dekj2KxmzB2290yZ1TguEK6XU7qqG8DRtyrH1/HdA=', 'CUSTOMER', '2026-01-05 10:00:00'),
  (3, 'staff', 'Branch Staff', '9876543212', NULL,                'pbkdf2$600000$t9496JnUmb66bqlqKuM6lA==$a3dekj2KxmzB2290yZ1TguEK6XU7qqG8DRtyrH1/HdA=', 'ADMIN',    '2026-01-05 10:00:00');

INSERT INTO accounts(id, user_id, account_number, type, balance, created_at) VALUES
  (1, 1, '500000000017', 'SAVINGS', 25650.00, '2026-01-05 10:00:00'),
  (2, 1, '600000000015', 'CURRENT', 2000.00,  '2026-01-05 10:00:00'),
  (3, 2, '500000000025', 'SAVINGS', 7350.00,  '2026-01-05 10:00:00'),
  (4, 3, '600000000023', 'CURRENT', 500.00,   '2026-01-05 10:00:00');

INSERT INTO transactions(account_id, kind, amount, balance_after, counterparty_number, counterparty_name, note, reference, created_at) VALUES
  (1, 'OPENING',      5000.00,  5000.00,  NULL, NULL, NULL, 'KD260105DEMAAAA2', '2026-01-05 10:00:00'),
  (2, 'OPENING',      2000.00,  2000.00,  NULL, NULL, NULL, 'KD260105DEMAAAA3', '2026-01-05 10:00:00'),
  (3, 'OPENING',      5000.00,  5000.00,  NULL, NULL, NULL, 'KD260105DEMAAAA4', '2026-01-05 10:00:00'),
  (4, 'OPENING',      500.00,   500.00,   NULL, NULL, NULL, 'KD260105DEMAAAA5', '2026-01-05 10:00:00'),
  (1, 'DEPOSIT',      25000.00, 30000.00, NULL, NULL, NULL, 'KD260112DEMAAAA6', '2026-01-12 11:20:00'),
  (1, 'WITHDRAWAL',   2000.00,  28000.00, NULL, NULL, NULL, 'KD260114DEMAAAA7', '2026-01-14 17:45:00'),
  (1, 'TRANSFER_OUT', 3500.00,  24500.00, '500000000025', 'Priya Raman', 'Hostel rent share', 'KD260120DEMAAAA8', '2026-01-20 09:05:00'),
  (3, 'TRANSFER_IN',  3500.00,  8500.00,  '500000000017', 'John Doe',    'Hostel rent share', 'KD260120DEMAAAA8', '2026-01-20 09:05:00'),
  (3, 'TRANSFER_OUT', 1150.00,  7350.00,  '500000000017', 'John Doe',    'Train tickets',     'KD260128DEMAAAA9', '2026-01-28 19:30:00'),
  (1, 'TRANSFER_IN',  1150.00,  25650.00, '500000000025', 'Priya Raman', 'Train tickets',     'KD260128DEMAAAA9', '2026-01-28 19:30:00');

INSERT INTO payees(user_id, account_id, nickname, created_at) VALUES
  (1, 3, 'Priya', '2026-01-20 09:00:00'),
  (2, 1, 'John',  '2026-01-28 19:25:00');
