package com.fiscalis.controller.view;

import com.fiscalis.domain.ReturnSummary;
import com.fiscalis.domain.TaxReturn;
import com.fiscalis.domain.TaxpayerCategory;

import java.util.List;

/** What Form 114 needs to render: the return, its summary and whether it can be edited. */
public record Form114View(TaxReturn taxReturn,
                          ReturnSummary summary,
                          List<TaxpayerCategory> categories,
                          boolean editable,
                          boolean configMissing,
                          boolean filer,
                          boolean isNew) { }
