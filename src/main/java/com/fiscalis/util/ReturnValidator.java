package com.fiscalis.util;

import com.fiscalis.domain.TaxReturn;

import java.util.ArrayList;
import java.util.List;

/**
 * Checks a return is complete before submission. Each error is "<field>: message".
 * GRASP: High Cohesion, Pure Fabrication.
 */
public class ReturnValidator {

    public List<String> validate(TaxReturn r) {
        List<String> errors = new ArrayList<>();
        if (r.getIncomeSourceType() == null) {
            errors.add("category: Taxpayer category is not set");
        }
        if (r.getIncomeEntries().isEmpty()) {
            errors.add("income: Enter at least one income amount in Form 114");
        } else if (r.getGrossIncome().signum() <= 0) {
            errors.add("income: Gross income must be greater than zero");
        }
        if (r.getCalculatedTaxLiability() == null) {
            errors.add("liability: Tax has not been calculated; open Form 114 and save it");
        }
        return errors;
    }
}
