package com.fiscalis.domain;

import com.fiscalis.util.Money;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The list of assets inside a wealth statement.
 * GRASP: Information Expert (totals, duplicates), Creator (creates Asset).
 */
public class AssetLedger {

    private final List<Asset> assets = new ArrayList<>();

    /** Creator: validates and creates the asset. Throws IllegalArgumentException on bad input. */
    public Asset addAsset(AssetCategory category, String description, BigDecimal value, LocalDate acquired) {
        Asset asset = new Asset(UUID.randomUUID().toString(), category, description.trim(), value, acquired);
        assets.add(asset);
        return asset;
    }

    /** Used by the DAO when rebuilding the ledger from rows. */
    public void restoreAsset(Asset asset) {
        assets.add(asset);
    }

    public void editAsset(String assetId, BigDecimal value, LocalDate acquired) {
        Asset asset = find(assetId);
        if (asset == null) {
            throw new IllegalArgumentException("Asset not found");
        }
        asset.change(value, acquired);
    }

    public void removeAsset(String assetId) {
        assets.removeIf(a -> a.getAssetId().equals(assetId));
    }

    public Asset find(String assetId) {
        for (Asset a : assets) {
            if (a.getAssetId().equals(assetId)) {
                return a;
            }
        }
        return null;
    }

    /** Same description (ignoring case), same date and same value as an existing asset. */
    public boolean isDuplicate(String description, LocalDate acquired, BigDecimal value) {
        for (Asset a : assets) {
            boolean sameDescription = a.getDescription().equalsIgnoreCase(description.trim());
            boolean sameDate = a.getAcquisitionDate().equals(acquired);
            boolean sameValue = a.getPurchaseValueHistorical().compareTo(value) == 0;
            if (sameDescription && sameDate && sameValue) {
                return true;
            }
        }
        return false;
    }

    /** Every category is present (possibly with an empty list) so the UI can show all four sections. */
    public Map<AssetCategory, List<Asset>> groupByCategory() {
        Map<AssetCategory, List<Asset>> groups = new EnumMap<>(AssetCategory.class);
        for (AssetCategory c : AssetCategory.values()) {
            groups.put(c, new ArrayList<>());
        }
        for (Asset a : assets) {
            groups.get(a.getCategory()).add(a);
        }
        return groups;
    }

    public BigDecimal getTotal() {
        BigDecimal total = Money.ZERO;
        for (Asset a : assets) {
            total = total.add(a.getPurchaseValueHistorical());
        }
        return total;
    }

    public List<Asset> getAssets() {
        return new ArrayList<>(assets);
    }
}
