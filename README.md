# Clinic System

A Java 17 desktop application for managing doctors, patients, appointments and invoices. See the [project overview](../README.md) for the interface and architecture.

## First launch

1. Install a JDK with both `java` and `javac` on your PATH. Start MySQL 8.4 or a compatible server.
2. As the database administrator, execute [sql/db_clinic.sql](sql/db_clinic.sql) in a MySQL client. The script creates missing tables and the initial admin slot. Existing constraints keep their current behavior. If upgrading an earlier admin schema, run [sql/login_accounts.sql](sql/login_accounts.sql) after reviewing the migration.
3. For a demo, load [sql/demo.sql](sql/demo.sql) once into an **empty** clinic database. It inserts fictional records with fixed IDs.
4. Create a local application user in MySQL. Replace the example password.

```sql
CREATE USER 'clinic'@'localhost' IDENTIFIED BY 'choose-a-local-password';
GRANT SELECT, INSERT, UPDATE, DELETE ON db_clinic.* TO 'clinic'@'localhost';
```

5. Copy [config.example.properties](config.example.properties) to `%USERPROFILE%\.clinic-system.properties` on Windows or `~/.clinic-system.properties` on Linux and macOS. Set the password to match your MySQL user. Environment variables `CLINIC_DB_URL`, `CLINIC_DB_USER` and `CLINIC_DB_PASSWORD` override file values.
6. From this folder, run `run.bat` on Windows or `bash run.sh` on Linux and macOS. The launchers fetch FlatLaf 3.5.4 and MySQL Connector/J 8.4.0 from Maven Central and verify both SHA-256 checksums. The first launch needs network access. The Unix launcher uses curl and shasum.
7. Choose **Register administrator** on first launch. Enter a positive ID and confirm a password of at least eight characters. Registration closes once the account is created.

## Try a visit

Open **Appointments**, select a row and edit the status or notes. Choose **Save changes**. Use **New** to book a separate visit. Each doctor can have one booking per date and time, including cancelled records. Each appointment has at most one invoice.

**Cancelled** preserves the appointment and its invoice. **Delete** checks the invoice link. A restrictive database blocks deletion. On a new installation the schema uses `ON DELETE CASCADE`, so confirming deletion also removes the linked invoice, including a paid invoice. The confirmation identifies the invoice and payment state.

**Patients** exports the whole patient list. **Appointments** exports totals by doctor and status. **Billing** exports the selected invoice. Files are UTF-8 text. Keep exported records outside your repository.

## Run tests

Run `run.bat test` or `bash run.sh test` with a desktop session and a local test MySQL account that can create and drop temporary test databases. The configured starting database must exist. The test suite creates a unique schema, seeds it, runs the Swing forms and database checks, then drops that schema. On a headless Linux machine, run `xvfb-run -a bash run.sh test`.

## Troubleshooting

| Symptom | What to check |
| --- | --- |
| Cannot sign in | Check MySQL, your local properties file and the admin account. Your admin ID is separate from the MySQL username. |
| Missing table or database | Run the schema script and confirm the database name in your JDBC URL. |
| Checksum mismatch | Remove the named incomplete JAR from `lib` and relaunch. |
| Java version error | Check that both `java -version` and `javac -version` use JDK 17 or newer. |
