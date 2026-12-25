package com.fiscalis.controller.view;

import com.fiscalis.domain.ReturnSummary;

import java.math.BigDecimal;

/** Pre-submit checklist for the selected year (S6). */
public record SubmitChecklist(String returnId,
                              int taxYear,
                              String stateName,
                              boolean form114Complete,
                              boolean form116Saved,
                              boolean balanced,
                              BigDecimal variance,
                              ReturnSummary summary) { }
