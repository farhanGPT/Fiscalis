package com.fiscalis.payroll;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PayrollDemo {

    public static void main(String[] args) {
        // One list, three different subclasses (built by PayrollService, same 7 employees as Deliverable 4)
        List<Employee> employees = new PayrollService().getEmployees();

         // Group by category, then call displayDetails() on the Employee reference.
         // Java picks Faculty / Staff / ResearchAssistant version at runtime.
         Map<String, List<Employee>> byCategory = new LinkedHashMap<>();
         for (Employee e : employees) {
             byCategory.computeIfAbsent(e.getCategory(), k -> new ArrayList<>()).add(e);
         }
         for (Map.Entry<String, List<Employee>> entry : byCategory.entrySet()) {
             System.out.println("Category: " + entry.getKey());
             for (Employee e : entry.getValue()) {
                 e.displayDetails();
                 System.out.println("------------------------------------");
             }
         }

         // Hand-off to Fiscalis UC3 (Form 114 salary section) through the interface
         SalaryIncomeSource source = employees.get(0);
         System.out.println("Form 114 hand-off -> enterIncome(\"Salary\", "
                 + String.format("%,.0f", source.getAnnualGrossIncome())
                 + "), enterWithholdingTax(\"Salary\", "
                 + String.format("%,.0f", source.getWithholdingTax()) + ")");
    }
}
