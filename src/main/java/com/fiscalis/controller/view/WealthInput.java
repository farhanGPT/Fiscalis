package com.fiscalis.controller.view;

import java.math.BigDecimal;

/** Figures typed on Form 116 (opening balances are used only for first-time filers). */
public record WealthInput(BigDecimal prevAssets,
                          BigDecimal prevLiabilities,
                          BigDecimal currentLiabilities,
                          BigDecimal personalExpenses) { }
