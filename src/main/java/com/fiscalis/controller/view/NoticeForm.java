package com.fiscalis.controller.view;

import com.fiscalis.domain.NoticeSection;

/** Pre-filled, read-only header of the Issue Notice dialog. */
public record NoticeForm(String returnId,
                         String taxpayerName,
                         String ntn,
                         int taxYear,
                         NoticeSection section) { }
