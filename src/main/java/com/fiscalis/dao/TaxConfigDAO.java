package com.fiscalis.dao;

import com.fiscalis.tax.TaxRateConfig;

import java.util.List;

/** Finance Act rates per tax year (rates live only in the database). */
public interface TaxConfigDAO {

    /** Config row plus both slab tables; null if the year is not configured. */
    TaxRateConfig getConfig(int taxYear);

    List<Integer> getAvailableYears();
}
