package com.fiscalis.controller.view;

import java.math.BigDecimal;
import java.util.List;

/** One return in a list (PSID screen, audit search). warnings are short chips for officers. */
public record ReturnRow(String returnId,
                        int taxYear,
                        String stateName,
                        BigDecimal netPayable,
                        List<String> warnings) { }
