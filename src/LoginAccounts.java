import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.*;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class LoginAccounts {
    record Session(int id) { }

    private static final int ITERATIONS = 600_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    static Session authenticate(int id, char[] password)
            throws SQLException, GeneralSecurityException {
        String query = "SELECT password_hash FROM admin_accounts WHERE id = ?";
        try (Connection connection = DB.open();
             PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, id);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next() && matches(password, result.getString("password_hash"))) {
                    return new Session(id);
                }
                return null;
            }
        }
    }

    static boolean registrationAvailable() throws SQLException {
        String query = "SELECT 1 FROM admin_accounts WHERE password_hash IS NULL";
        try (Connection connection = DB.open();
             Statement statement = connection.createStatement();
             ResultSet result = statement.executeQuery(query)) {
            return result.next();
        }
    }

    static boolean register(int id, char[] password)
            throws SQLException, GeneralSecurityException {
        if (id <= 0 || password.length < 8) return false;
        // The first registration fills the single empty account, even with concurrent windows.
        String query = "UPDATE admin_accounts SET id = ?, password_hash = ? WHERE password_hash IS NULL";
        try (Connection connection = DB.open();
             PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setInt(1, id);
            statement.setString(2, hash(password));
            return statement.executeUpdate() == 1;
        }
    }

    private static String hash(char[] password) throws GeneralSecurityException {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        Base64.Encoder encoder = Base64.getEncoder();
        return ITERATIONS + ":" + encoder.encodeToString(salt) + ":"
                + encoder.encodeToString(derive(password, salt, ITERATIONS));
    }

    private static boolean matches(char[] password, String stored) throws GeneralSecurityException {
        try {
            String[] parts = stored.split(":");
            if (parts.length != 3) return false;
            int iterations = Integer.parseInt(parts[0]);
            if (iterations != ITERATIONS) return false;
            Base64.Decoder decoder = Base64.getDecoder();
            byte[] salt = decoder.decode(parts[1]);
            byte[] expected = decoder.decode(parts[2]);
            if (salt.length != 16 || expected.length != 32) return false;
            return MessageDigest.isEqual(expected, derive(password, salt, iterations));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derive(char[] password, byte[] salt, int iterations)
            throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}
