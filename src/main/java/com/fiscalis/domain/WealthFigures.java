package com.fiscalis.domain;

import java.math.BigDecimal;

/** Previous year's closing figures, carried forward as this year's opening balances. */
public record WealthFigures(BigDecimal totalAssets, BigDecimal totalLiabilities) { }
