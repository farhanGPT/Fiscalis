package com.fiscalis.controller.view;

import com.fiscalis.domain.AtlStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Acknowledgement shown after a successful submission. */
public record SubmissionAck(String returnId,
                            int taxYear,
                            LocalDateTime submissionDateTime,
                            AtlStatus newAtlStatus,
                            BigDecimal netPayable,
                            boolean canGeneratePsid,
                            String taxpayerName,
                            String ntn) { }
