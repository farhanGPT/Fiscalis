package com.fiscalis.domain;

import com.fiscalis.util.Dates;
import com.fiscalis.util.Money;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One asset at its historical purchase value. There is deliberately no revaluation field:
 * the wealth statement must use what was actually paid.
 */
public class Asset {

    private final String assetId;
    private final AssetCategory category;
    private final String description;
    private BigDecimal purchaseValueHistorical;
    private LocalDate acquisitionDate;

    public Asset(String assetId, AssetCategory category, String description,
                 BigDecimal purchaseValueHistorical, LocalDate acquisitionDate) {
        validate(purchaseValueHistorical, acquisitionDate);
        this.assetId = assetId;
        this.category = category;
        this.description = description;
        this.purchaseValueHistorical = Money.scale(purchaseValueHistorical);
        this.acquisitionDate = acquisitionDate;
    }

    /** Value must be above zero and the date cannot be in the future. */
    public static void validate(BigDecimal value, LocalDate acquired) {
        if (value == null || value.signum() <= 0) {
            throw new IllegalArgumentException("Value must be greater than zero");
        }
        if (acquired == null || acquired.isAfter(Dates.today())) {
            throw new IllegalArgumentException("Acquisition date cannot be in the future");
        }
    }

    void change(BigDecimal newValue, LocalDate newDate) {
        validate(newValue, newDate);
        this.purchaseValueHistorical = Money.scale(newValue);
        this.acquisitionDate = newDate;
    }

    public String getAssetId() { return assetId; }
    public AssetCategory getCategory() { return category; }
    public String getDescription() { return description; }
    public BigDecimal getPurchaseValueHistorical() { return purchaseValueHistorical; }
    public LocalDate getAcquisitionDate() { return acquisitionDate; }
}
