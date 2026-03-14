package com.billstack.common.enums;

public enum Billflowsubscriptionstatus {

    TRIAL,      // free trial period, no payment yet
    ACTIVE,     // payment successful, full access
    PAST_DUE,   // payment failed, grace period active
    CANCELLED,  // canceled, access till period end
    EXPIRED,    // access ended completely
    PAUSED      // billing paused temporarily

}
