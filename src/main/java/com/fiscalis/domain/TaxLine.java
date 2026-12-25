package com.fiscalis.domain;

import java.math.BigDecimal;

/** One row of the tax breakdown (base tax, a surcharge, the penalty, credits). Amount may be negative. */
public record TaxLine(String label, BigDecimal amount) { }
