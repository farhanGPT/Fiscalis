package com.fiscalis.controller.view;

import com.fiscalis.domain.AtlStatus;

/** One client in the consultant's portfolio table. */
public record ClientRow(String clientId,
                        String name,
                        String maskedCnic,
                        String ntn,
                        AtlStatus atlStatus,
                        String returnStatusForSelectedYear) { }
