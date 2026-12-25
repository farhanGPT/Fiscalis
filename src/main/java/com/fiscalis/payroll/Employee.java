package com.fiscalis.payroll;

import java.math.BigDecimal;

public abstract class Employee implements SalaryIncomeSource {

    // Money is BigDecimal everywhere (no floating point), as required in UC3
    public static final BigDecimal MAX_MEDICAL_ALLOWANCE = pkr(115_000); // per year

    private final int empNo;
    private final String name;
    private final String address;
    private final String city;
    private final BigDecimal salary;
    private final String jobTitle;

    protected Employee(int empNo, String name, String address, String city,
                       BigDecimal salary, String jobTitle) {
        if (salary.signum() < 0) throw new IllegalArgumentException("Salary cannot be negative");
        this.empNo = empNo;
        this.name = name;
        this.address = address;
        this.city = city;
        this.salary = salary;
        this.jobTitle = jobTitle;
    }

    public int getEmpNo()        { return empNo; }
    public String getName()      { return name; }
    public String getAddress()   { return address; }
    public String getCity()      { return city; }
    public BigDecimal getSalary(){ return salary; }
    public String getJobTitle() { return jobTitle; }

    // Each category must define its own category name and gross pay
    public abstract String getCategory();
    public abstract BigDecimal calculateGrossSalary();

    // Default: no tax / pension. Faculty and Staff override these.
    public BigDecimal getTax()     { return BigDecimal.ZERO; }
    public BigDecimal getPension() { return BigDecimal.ZERO; }

    // Shared rule, inherited as-is. It calls the overridden methods above,
    // so the right category logic runs at runtime.
    public BigDecimal calculateNetSalary() {
        return calculateGrossSalary().subtract(getTax()).subtract(getPension());
    }

    // SalaryIncomeSource (hand-off to Form 114)
    @Override public BigDecimal getAnnualGrossIncome() { return calculateGrossSalary(); }
    @Override public BigDecimal getWithholdingTax()    { return getTax(); }

    // Common part of the display; subclasses extend it via super.displayDetails()
    public void displayDetails() {
        System.out.println("Employee name: " + name);
        System.out.println("Job Title: " + jobTitle);
        System.out.println("Salary: " + money(salary));
    }

    // Caps an allowance at its yearly maximum, rejects negatives
    protected static BigDecimal capped(BigDecimal value, BigDecimal max) {
        if (value.signum() < 0) throw new IllegalArgumentException("Amount cannot be negative");
        return value.min(max);
    }

    public static BigDecimal pkr(long rupees) { return BigDecimal.valueOf(rupees); }

    protected static String money(BigDecimal value) {
        return String.format("%,.0f", value);
    }
}
