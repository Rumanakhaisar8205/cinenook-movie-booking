package com.cinenook.service;
import org.springframework.stereotype.Component;
import java.math.BigDecimal;
import java.util.UUID;
@Component
public class DemoPaymentProcessor implements PaymentProcessor {
    public String charge(BigDecimal amount){
        if(amount.signum()<=0)throw new IllegalArgumentException("Payment amount must be positive");
        return "DEMO-"+UUID.randomUUID();
    }
    public void refund(String transactionId,BigDecimal amount){
        if(!transactionId.startsWith("DEMO-") || amount.signum()<=0)throw new IllegalArgumentException("Invalid demo refund");
    }
}
