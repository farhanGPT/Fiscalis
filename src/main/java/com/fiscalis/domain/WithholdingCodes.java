package com.fiscalis.domain;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Fixed catalog of withholding (advance tax already deducted) codes and labels. */
public final class WithholdingCodes {

    public static final String SALARY_TAX_DEDUCTED = "SALARY_TAX_DEDUCTED";
    public static final String UTILITY_BILLS = "UTILITY_BILLS";
    public static final String BANK_PROFIT = "BANK_PROFIT";
    public static final String VEHICLE_REGISTRATION = "VEHICLE_REGISTRATION";
    public static final String CASH_WITHDRAWAL = "CASH_WITHDRAWAL";
    public static final String OTHER_WITHHOLDING = "OTHER_WITHHOLDING";

    private static final Map<String, String> LABELS = new LinkedHashMap<>();

    static {
        LABELS.put(SALARY_TAX_DEDUCTED, "Salary tax deducted");
        LABELS.put(UTILITY_BILLS, "Utility bills");
        LABELS.put(BANK_PROFIT, "Bank profit");
        LABELS.put(VEHICLE_REGISTRATION, "Vehicle registration");
        LABELS.put(CASH_WITHDRAWAL, "Cash withdrawal");
        LABELS.put(OTHER_WITHHOLDING, "Other withholding");
    }

    private WithholdingCodes() { }

    public static List<String> all() {
        return new ArrayList<>(LABELS.keySet());
    }

    public static boolean isKnown(String code) {
        return LABELS.containsKey(code);
    }

    public static String label(String code) {
        return LABELS.getOrDefault(code, code);
    }
}
