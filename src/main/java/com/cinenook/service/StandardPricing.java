package com.cinenook.service;
import java.math.BigDecimal;
public class StandardPricing extends TicketPricing {
    @Override protected BigDecimal surcharge(){return BigDecimal.ZERO;}
}
