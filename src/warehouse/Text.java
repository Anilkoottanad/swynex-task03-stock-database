package warehouse;

/** Shared check for required text values: nothing is trimmed or filled in. */
final class Text {
    private Text() { }

    static String require(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is missing");
        }
        if (!value.equals(value.strip())) {
            throw new IllegalArgumentException(field + " has leading or trailing spaces");
        }
        return value;
    }
}
