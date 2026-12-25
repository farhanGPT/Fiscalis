package com.fiscalis;

import com.fiscalis.tax.TaxRateConfig;
import com.fiscalis.tax.TaxSlab;

import java.math.BigDecimal;
import java.time.LocalDate;

/** The TY2026 / TY2027 configuration exactly as seeded in schema.sql, built in memory for tests. */
public final class TestConfigs {

    private TestConfigs() { }

    public static BigDecimal pkr(String v) {
        return new BigDecimal(v).setScale(2);
    }

    public static TaxRateConfig ty2026() {
        TaxRateConfig c = new TaxRateConfig(2026, new BigDecimal("0.2500"), pkr("10000000"), new BigDecimal("9.00"),
                new BigDecimal("10.00"), new BigDecimal("20.00"), pkr("1000"), new BigDecimal("25.00"), pkr("5000"),
                LocalDate.of(2026, 9, 30));
        slab(c, "SALARIED", "0", "600000", "0", "0");
        slab(c, "SALARIED", "600000", "1200000", "0", "1");
        slab(c, "SALARIED", "1200000", "2200000", "6000", "11");
        slab(c, "SALARIED", "2200000", "3200000", "116000", "23");
        slab(c, "SALARIED", "3200000", "4100000", "346000", "30");
        slab(c, "SALARIED", "4100000", null, "616000", "35");
        business(c);
        return c;
    }

    public static TaxRateConfig ty2027() {
        TaxRateConfig c = new TaxRateConfig(2027, new BigDecimal("0.2500"), pkr("10000000"), new BigDecimal("0.00"),
                new BigDecimal("10.00"), new BigDecimal("20.00"), pkr("1000"), new BigDecimal("25.00"), pkr("5000"),
                LocalDate.of(2027, 9, 30));
        slab(c, "SALARIED", "0", "600000", "0", "0");
        slab(c, "SALARIED", "600000", "1200000", "0", "1");
        slab(c, "SALARIED", "1200000", "2200000", "6000", "11");
        slab(c, "SALARIED", "2200000", "3200000", "116000", "20");
        slab(c, "SALARIED", "3200000", "4100000", "316000", "25");
        slab(c, "SALARIED", "4100000", "5600000", "541000", "29");
        slab(c, "SALARIED", "5600000", "7000000", "976000", "32");
        slab(c, "SALARIED", "7000000", null, "1424000", "35");
        business(c);
        return c;
    }

    private static void business(TaxRateConfig c) {
        slab(c, "NON_SALARIED", "0", "600000", "0", "0");
        slab(c, "NON_SALARIED", "600000", "1200000", "0", "15");
        slab(c, "NON_SALARIED", "1200000", "1600000", "90000", "20");
        slab(c, "NON_SALARIED", "1600000", "3200000", "170000", "30");
        slab(c, "NON_SALARIED", "3200000", "5600000", "650000", "40");
        slab(c, "NON_SALARIED", "5600000", null, "1610000", "45");
    }

    private static void slab(TaxRateConfig c, String type, String lo, String hi, String fixed, String rate) {
        c.addSlab(type, new TaxSlab(pkr(lo), hi == null ? null : pkr(hi), pkr(fixed), new BigDecimal(rate)));
    }
}
