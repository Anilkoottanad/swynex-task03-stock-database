package warehouse;

/** Direction of a stock movement. The CSV values are exactly "in" and "out". */
public enum Direction {
    IN("in"), OUT("out");

    private final String code;

    Direction(String code) { this.code = code; }

    public String code() { return code; }

    public static Direction fromCode(String value) {
        for (Direction d : values()) {
            if (d.code.equals(value)) return d;
        }
        throw new IllegalArgumentException("direction must be 'in' or 'out', got '" + value + "'");
    }
}
