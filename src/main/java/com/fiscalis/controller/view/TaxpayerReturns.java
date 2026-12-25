package com.fiscalis.controller.view;

import com.fiscalis.domain.AtlStatus;

import java.util.List;

/** Officer search result: the taxpayer header and their submitted returns. */
public record TaxpayerReturns(String taxpayerId,
                              String name,
                              String ntn,
                              String maskedCnic,
                              AtlStatus atlStatus,
                              List<ReturnRow> returns) { }
