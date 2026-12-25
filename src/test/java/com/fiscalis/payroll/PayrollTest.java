package com.fiscalis.payroll;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PayrollTest {

    @Test
    void umarAli() {
        List<Employee> employees = new PayrollService().getEmployees();
        assertEquals(7, employees.size());
        Employee umar = employees.get(0);
        assertEquals("Umar Ali", umar.getName());
        assertEquals(0, new BigDecimal("545000").compareTo(umar.calculateGrossSalary()));
        assertEquals(0, new BigDecimal("475000").compareTo(umar.calculateNetSalary()));
        SalaryIncomeSource source = umar;
        assertEquals(0, new BigDecimal("60000").compareTo(source.getWithholdingTax()));
    }

    @Test
    void capsApply() {
        List<Employee> e = new PayrollService().getEmployees();
        assertEquals(0, new BigDecimal("520000").compareTo(e.get(1).calculateGrossSalary())); // medical capped
        assertEquals(0, new BigDecimal("280000").compareTo(e.get(2).calculateGrossSalary())); // bonus capped
        assertEquals(0, new BigDecimal("102000").compareTo(e.get(4).calculateGrossSalary())); // fund not income
    }

    @Test
    void demoPrintsSampleOutput() {
        PrintStream original = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer));
        try {
            PayrollDemo.main(new String[0]);
        } finally {
            System.setOut(original);
        }
        String out = buffer.toString();
        assertTrue(out.startsWith("Category: Faculty"));
        assertTrue(out.contains("Category: Research Assistant"));
        assertTrue(out.contains("Net Salary: 467,000"));
        assertTrue(out.contains("Form 114 hand-off -> enterIncome(\"Salary\", 545,000), enterWithholdingTax(\"Salary\", 60,000)"));
    }
}
