-- Optional fictional data for an empty demo database only.
USE db_clinic;
START TRANSACTION;

INSERT INTO doctors (id, name, specialty, salary, full_time, telemedicine) VALUES
(101, 'Dr. Ahmad Saleh',  'General Medicine', 1200.00, TRUE,  FALSE),
(102, 'Dr. Lina Haddad',  'Pediatrics',       1400.00, TRUE,  TRUE),
(103, 'Dr. Omar Khalil',  'Dermatology',      1100.00, FALSE, TRUE);

INSERT INTO patients (id, name, phone, age, gender, insured, first_visit, notes) VALUES
(1, 'Sami Nasser',   '0791234567', 34, 'Male',   TRUE,  FALSE, 'Allergic to penicillin'),
(2, 'Rana Odeh',     '0782345678', 27, 'Female', FALSE, TRUE,  ''),
(3, 'Yousef Haddad', '0773456789',  8, 'Male',   TRUE,  TRUE,  'Accompanied by his mother'),
(4, 'Maha Qasem',    '0795678901', 52, 'Female', TRUE,  FALSE, 'Regular blood pressure follow-up');

INSERT INTO appointments (id, patient_id, doctor_id, `date`, `time`, status, notes) VALUES
(1, 1, 101, '2026-12-20', '09:00:00', 'Done',      'General check-up'),
(2, 2, 103, '2026-12-21', '10:30:00', 'Pending',   'Skin rash'),
(3, 3, 102, '2026-12-21', '11:00:00', 'Pending',   'Child vaccination'),
(4, 4, 101, '2026-12-22', '12:15:00', 'Cancelled', 'Patient called to cancel');

INSERT INTO invoices (appointment_id, amount, payment_method, paid, invoice_date, notes) VALUES
(1, 25.00, 'Cash', TRUE,  '2026-12-20', 'Paid at the reception'),
(3, 30.00, 'Card', FALSE, '2026-12-21', 'To be paid after the visit');

COMMIT;
