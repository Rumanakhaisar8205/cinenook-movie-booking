package com.cinenook.service;
import java.math.BigDecimal;
public class PremiumPricing extends TicketPricing {
    @Override protected BigDecimal surcharge(){return new BigDecimal("80.00");}
}
