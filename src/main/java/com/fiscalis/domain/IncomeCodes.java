package com.fiscalis.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fixed catalog of Form 114 income codes, their labels, and which codes belong to which category.
 * Codes starting with "DEDUCTION_" reduce taxable income and are not inflows.
 */
public final class IncomeCodes {

    public static final String SALARY_BASIC = "SALARY_BASIC";
    public static final String SALARY_ALLOWANCES = "SALARY_ALLOWANCES";
    public static final String DEDUCTION_SALARY_EXEMPTIONS = "DEDUCTION_SALARY_EXEMPTIONS";
    public static final String BUSINESS_RECEIPTS = "BUSINESS_RECEIPTS";
    public static final String DEDUCTION_BUSINESS_EXPENSES = "DEDUCTION_BUSINESS_EXPENSES";
    public static final String EXPORT_RECEIPTS = "EXPORT_RECEIPTS";
    public static final String RENTAL_INCOME = "RENTAL_INCOME";
    public static final String CAPITAL_GAINS = "CAPITAL_GAINS";

    private static final String DEDUCTION_PREFIX = "DEDUCTION_";
    private static final Map<String, String> LABELS = new LinkedHashMap<>();
    private static final Map<String, String> HELP = new LinkedHashMap<>();
    private static final Map<TaxpayerCategory, List<String>> BY_CATEGORY = new EnumMap<>(TaxpayerCategory.class);

    static {
        add(SALARY_BASIC, "Basic pay", "Annual basic salary from your employer(s)");
        add(SALARY_ALLOWANCES, "Allowances", "House rent, conveyance, medical and other taxable allowances");
        add(DEDUCTION_SALARY_EXEMPTIONS, "Exemptions (deduction)", "Exempt salary portions; reduces taxable income");
        add(BUSINESS_RECEIPTS, "Business receipts", "Total sales / receipts of the business");
        add(DEDUCTION_BUSINESS_EXPENSES, "Business expenses (deduction)", "Admissible business expenses; reduces taxable income");
        add(EXPORT_RECEIPTS, "Export receipts", "IT / freelance export proceeds received through banks");
        add(RENTAL_INCOME, "Rental income", "Rent received from property");
        add(CAPITAL_GAINS, "Capital gains", "Gains on sale of property or securities");

        BY_CATEGORY.put(TaxpayerCategory.SALARIED, Arrays.asList(
                SALARY_BASIC, SALARY_ALLOWANCES, DEDUCTION_SALARY_EXEMPTIONS, RENTAL_INCOME, CAPITAL_GAINS));
        BY_CATEGORY.put(TaxpayerCategory.BUSINESS, Arrays.asList(
                BUSINESS_RECEIPTS, DEDUCTION_BUSINESS_EXPENSES, RENTAL_INCOME, CAPITAL_GAINS));
        BY_CATEGORY.put(TaxpayerCategory.IT_FREELANCE_EXPORT, Arrays.asList(
                EXPORT_RECEIPTS, RENTAL_INCOME, CAPITAL_GAINS));
    }

    private IncomeCodes() { }

    private static void add(String code, String label, String help) {
        LABELS.put(code, label);
        HELP.put(code, help);
    }

    public static List<String> codesFor(TaxpayerCategory category) {
        if (category == null) {
            return new ArrayList<>();
        }
        return BY_CATEGORY.get(category);
    }

    public static boolean isKnown(String code) {
        return LABELS.containsKey(code);
    }

    public static boolean isDeduction(String code) {
        return code.startsWith(DEDUCTION_PREFIX);
    }

    public static String label(String code) {
        return LABELS.getOrDefault(code, code);
    }

    public static String help(String code) {
        return HELP.getOrDefault(code, "");
    }
}
