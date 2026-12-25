package com.fiscalis.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Outcome of a controller call. The UI checks isOk(); on failure it switches on getCode()
 * (codes listed in docs/ARCHITECTURE.md section 6) and shows getMessage().
 * A failed result may still carry a value (e.g. NTN_EXISTS carries the existing NTN).
 */
public class Result<T> {

    private final boolean ok;
    private final T value;
    private final List<String> errors;
    private final String code;

    private Result(boolean ok, T value, String code, List<String> errors) {
        this.ok = ok;
        this.value = value;
        this.code = code;
        this.errors = errors;
    }

    public static <T> Result<T> ok(T value) {
        return new Result<>(true, value, null, new ArrayList<>());
    }

    public static <T> Result<T> fail(String code, String... errors) {
        return new Result<>(false, null, code, new ArrayList<>(Arrays.asList(errors)));
    }

    public static <T> Result<T> fail(String code, List<String> errors) {
        return new Result<>(false, null, code, new ArrayList<>(errors));
    }

    /** A failure that still hands something back to the UI (existing NTN, existing slip, existing CPR). */
    public static <T> Result<T> failWithValue(String code, T value, String... errors) {
        return new Result<>(false, value, code, new ArrayList<>(Arrays.asList(errors)));
    }

    public boolean isOk() { return ok; }
    public T getValue() { return value; }
    public List<String> getErrors() { return errors; }
    public String getCode() { return code; }

    /** First error, or a generic text if none was given. */
    public String getMessage() {
        if (errors.isEmpty()) {
            return ok ? "" : "Something went wrong (" + code + ")";
        }
        return errors.get(0);
    }

    /** Re-types a failure so it can be returned from a method with another value type. */
    public <U> Result<U> asFailure() {
        return new Result<>(false, null, code, errors);
    }

    @Override
    public String toString() {
        return ok ? "OK(" + value + ")" : "FAIL(" + code + ": " + errors + ")";
    }
}
