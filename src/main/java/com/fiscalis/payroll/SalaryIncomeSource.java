package com.fiscalis.payroll;

import java.math.BigDecimal;

/**
  * Anything that can feed the "Salary" section of Form 114 (UC3).
  * Employee implements it, so payroll figures plug straight into
  * enterIncome("Salary", ...) and enterWithholdingTax("Salary", ...).
  */
public interface SalaryIncomeSource {
     BigDecimal getAnnualGrossIncome();
     BigDecimal getWithholdingTax();
}
