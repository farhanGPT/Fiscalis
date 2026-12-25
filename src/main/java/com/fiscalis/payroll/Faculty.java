package com.fiscalis.payroll;

import java.math.BigDecimal;

public class Faculty extends Employee {

    private final BigDecimal tax;
    private final BigDecimal medicalAllowance;
    private final BigDecimal pension;
    private final BigDecimal researchAllowance;

    public Faculty(int empNo, String name, String address, String city,
                   BigDecimal salary, String jobTitle,
                   BigDecimal tax, BigDecimal medicalAllowance,
                   BigDecimal pension, BigDecimal researchAllowance) {
        super(empNo, name, address, city, salary, jobTitle);
        this.tax = tax;
        this.medicalAllowance = capped(medicalAllowance, MAX_MEDICAL_ALLOWANCE);
        this.pension = pension;
        this.researchAllowance = researchAllowance;
    }

    @Override public String getCategory() { return "Faculty"; }

    @Override public BigDecimal calculateGrossSalary() {
        return getSalary().add(medicalAllowance).add(researchAllowance);
    }

    @Override public BigDecimal getTax()     { return tax; }
    @Override public BigDecimal getPension() { return pension; }

    @Override public void displayDetails() {
        super.displayDetails();
        System.out.println("Medical Allowance: " + money(medicalAllowance));
        System.out.println("Research Allowance: " + money(researchAllowance));
        System.out.println("Gross Salary: " + money(calculateGrossSalary()));
        System.out.println("Net Salary: " + money(calculateNetSalary()));
        System.out.println("Pension: " + money(pension));
        System.out.println("Tax: " + money(tax));
    }
}
