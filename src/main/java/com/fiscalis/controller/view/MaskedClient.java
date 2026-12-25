package com.fiscalis.controller.view;

/** A taxpayer found by CNIC/NTN, with the CNIC partly hidden until the link is confirmed. */
public record MaskedClient(String clientId,
                           String name,
                           String partlyMaskedCnic,
                           String ntn) { }
