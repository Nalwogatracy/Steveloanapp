
package com.sacco.loanapp.config;

import java.math.BigDecimal;

public final class LoanRates {

    private LoanRates() {}

    public static final BigDecimal INTEREST_RATE = new BigDecimal("12.0"); // %
    public static final BigDecimal PROCESSING_FEE_RATE = new BigDecimal("2.0"); // %
    public static final BigDecimal INSURANCE_FEE_RATE = new BigDecimal("1.0"); // %
}
