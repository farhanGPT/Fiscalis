package com.fiscalis.payroll;

import java.math.BigDecimal;

public class ResearchAssistant extends Employee {

    private final BigDecimal researchFund; // project fund, not personal income
    private final BigDecimal overtime;

    public ResearchAssistant(int empNo, String name, String address, String city,
                             BigDecimal salary, String jobTitle,
                             BigDecimal researchFund, BigDecimal overtime) {
        super(empNo, name, address, city, salary, jobTitle);
        this.researchFund = researchFund;
        this.overtime = overtime;
    }

    @Override public String getCategory() { return "Research Assistant"; }

    // Only salary + overtime count as pay. getTax()/getPension() are inherited (0).
    @Override public BigDecimal calculateGrossSalary() {
        return getSalary().add(overtime);
    }

    @Override public void displayDetails() {
        super.displayDetails();
        System.out.println("Research Fund: " + money(researchFund));
        System.out.println("Overtime: " + money(overtime));
        System.out.println("Gross Salary: " + money(calculateGrossSalary()));
        System.out.println("Net Salary: " + money(calculateNetSalary()));
    }
}
