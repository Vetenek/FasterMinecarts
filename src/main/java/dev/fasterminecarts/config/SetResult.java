package dev.fasterminecarts.config;

public record SetResult(Status status, String detail) {

    public enum Status {
        SUCCESS,
        UNKNOWN_PATH,
        INVALID_VALUE
    }

    public static SetResult success(String storedValue) {
        return new SetResult(Status.SUCCESS, storedValue);
    }

    public static SetResult unknownPath() {
        return new SetResult(Status.UNKNOWN_PATH, "");
    }

    public static SetResult invalidValue(String expectationKey) {
        return new SetResult(Status.INVALID_VALUE, expectationKey);
    }
}
