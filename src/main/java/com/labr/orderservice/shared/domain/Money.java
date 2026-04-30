package com.labr.orderservice.shared.domain;

import java.math.BigDecimal;

public record Money (BigDecimal amount) {

    public Money add(Money summand) {
        return new Money(amount.add(summand.amount));
    }

    public Money multiply(int factor) {
        return new Money(amount.multiply(new BigDecimal(factor)));
    }

    public boolean isZero() { return amount.compareTo(BigDecimal.ZERO) == 0; }

    public boolean isPositive() {return amount.compareTo(BigDecimal.ZERO) > 0;}

    public BigDecimal value() {
        return amount;
    }
}
