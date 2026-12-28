import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

final class Validation {
    static boolean money(String value, boolean positive) {
        return value.matches("[0-9]{1,8}(\\.[0-9]{1,2})?")
                && (!positive || new java.math.BigDecimal(value).signum() > 0);
    }

    static boolean date(String value) {
        try {
            LocalDate date = LocalDate.parse(value);
            return date.getYear() >= 1000 && date.getYear() <= 9999;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    static boolean time(String value) {
        if (!value.matches("[0-9]{2}:[0-9]{2}(:[0-9]{2})?")) return false;
        try {
            LocalTime.parse(value);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    static boolean positiveId(String value) {
        try {
            return Integer.parseInt(value) > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
