package com.fiscalis.payroll;

import java.math.BigDecimal;

public class Staff extends Employee {

    public static final BigDecimal MAX_BONUS = pkr(40_000); // per year

    private final BigDecimal tax;
    private final BigDecimal medicalAllowance;
    private final BigDecimal pension;
    private final BigDecimal bonus;

    public Staff(int empNo, String name, String address, String city,
                 BigDecimal salary, String jobTitle,
                 BigDecimal tax, BigDecimal medicalAllowance,
                 BigDecimal pension, BigDecimal bonus) {
        super(empNo, name, address, city, salary, jobTitle);
        this.tax = tax;
        this.medicalAllowance = capped(medicalAllowance, MAX_MEDICAL_ALLOWANCE);
        this.pension = pension;
        this.bonus = capped(bonus, MAX_BONUS);
    }

    @Override public String getCategory() { return "Staff"; }

    @Override public BigDecimal calculateGrossSalary() {
        return getSalary().add(medicalAllowance).add(bonus);
    }

    @Override public BigDecimal getTax()     { return tax; }
    @Override public BigDecimal getPension() { return pension; }

    @Override public void displayDetails() {
        super.displayDetails();
        System.out.println("Medical Allowance: " + money(medicalAllowance));
        System.out.println("Bonus: " + money(bonus));
        System.out.println("Gross Salary: " + money(calculateGrossSalary()));
        System.out.println("Net Salary: " + money(calculateNetSalary()));
        System.out.println("Pension: " + money(pension));
        System.out.println("Tax: " + money(tax));
    }
}
