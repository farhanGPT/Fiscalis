package com.fiscalis.payroll;

import static com.fiscalis.payroll.Employee.pkr;

import java.util.ArrayList;
import java.util.List;

/** Supplies the sample employees of Deliverable 4 (used by PayrollDemo and the Form 114 import button). */
public class PayrollService {

    public List<Employee> getEmployees() {
        // One list, three different subclasses
        List<Employee> employees = new ArrayList<>();

        // Faculty(empNo, name, address, city, salary, jobTitle, tax, medical, pension, research)
        employees.add(new Faculty(1001, "Umar Ali", "House 12, Street 4", "Islamabad",
                pkr(450_000), "Professor", pkr(60_000), pkr(95_000), pkr(10_000), pkr(0)));
        employees.add(new Faculty(1002, "Muhammad Ahmad", "Flat 7, Block C", "Rawalpindi",
                pkr(380_000), "Associate Professor", pkr(45_000), pkr(130_000), pkr(8_000), pkr(25_000))); // medical capped

        // Staff(empNo, name, address, city, salary, jobTitle, tax, medical, pension, bonus)
        employees.add(new Staff(2001, "Sana Khan", "House 3, Street 9", "Islamabad",
                pkr(180_000), "Accountant", pkr(12_000), pkr(60_000), pkr(6_000), pkr(55_000))); // bonus capped
        employees.add(new Staff(2002, "Bilal Hussain", "House 18, Lane 2", "Rawalpindi",
                pkr(120_000), "Clerk", pkr(3_000), pkr(30_000), pkr(4_000), pkr(20_000)));

        // ResearchAssistant(empNo, name, address, city, salary, jobTitle, researchFund, overtime)
        employees.add(new ResearchAssistant(3001, "Ayesha Noor", "Hostel 2", "Islamabad",
                pkr(90_000), "Research Assistant", pkr(150_000), pkr(12_000)));
        employees.add(new ResearchAssistant(3002, "Hamza Tariq", "House 5, Street 1", "Islamabad",
                pkr(85_000), "Research Assistant", pkr(100_000), pkr(8_000)));
        employees.add(new ResearchAssistant(3003, "Zainab Iqbal", "Flat 2, Block A", "Rawalpindi",
                pkr(95_000), "Research Assistant", pkr(120_000), pkr(15_000)));
        return employees;
    }
}
