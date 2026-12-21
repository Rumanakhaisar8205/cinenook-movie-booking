package com.cinenook.service;
import java.math.BigDecimal;
// An abstraction. No real card or bank details are collected.
public interface PaymentProcessor {
    String charge(BigDecimal amount);
    void refund(String transactionId,BigDecimal amount);
}
