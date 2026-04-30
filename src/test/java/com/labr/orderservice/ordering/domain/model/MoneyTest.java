package com.labr.orderservice.ordering.domain.model;

import com.labr.orderservice.shared.domain.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class MoneyTest {

    @Test
    void add_sumsTwoAmounts() {
        var result = new Money(new BigDecimal("10.00")).add(new Money(new BigDecimal("5.50")));
        assertThat(result.amount()).isEqualByComparingTo("15.50");
    }

    @Test
    void multiply_scalesByFactor() {
        var result = new Money(new BigDecimal("3.00")).multiply(4);
        assertThat(result.amount()).isEqualByComparingTo("12.00");
    }

    @Test
    void isZero_trueWhenAmountIsZero() {
        assertThat(new Money(BigDecimal.ZERO).isZero()).isTrue();
    }

    @Test
    void isZero_falseWhenPositive() {
        assertThat(new Money(new BigDecimal("0.01")).isZero()).isFalse();
    }

    @Test
    void isPositive_trueWhenAboveZero() {
        assertThat(new Money(new BigDecimal("1.00")).isPositive()).isTrue();
    }

    @Test
    void isPositive_falseWhenZero() {
        assertThat(new Money(BigDecimal.ZERO).isPositive()).isFalse();
    }
}
