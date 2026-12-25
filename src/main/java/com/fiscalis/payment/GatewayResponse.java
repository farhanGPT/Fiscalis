package com.fiscalis.payment;

/** What the bank answered: success with a reference, or a decline reason. */
public record GatewayResponse(boolean success, String reference, String reason) { }
