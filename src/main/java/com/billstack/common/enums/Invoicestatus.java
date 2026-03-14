package com.billstack.common.enums;

public enum Invoicestatus {

    DRAFT,  // just created, not sent yet
    SENT,   // sent to business
    PAID,   // payment confirmed
    VOID    // cancelled/invalid invoice

}
