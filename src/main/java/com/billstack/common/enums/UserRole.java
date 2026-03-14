package com.billstack.common.enums;

public enum UserRole {

    OWNER,      // 1 per business, full control, cannot be removed
    ADMIN,      // manages day to day, cannot delete business
    DEVELOPER,  // only sees API keys, webhooks, logs
    FINANCE     // only sees invoices, payments, analytics

}
