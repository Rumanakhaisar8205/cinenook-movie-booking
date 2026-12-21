package com.cinenook.service;
import java.math.BigDecimal;
import java.math.RoundingMode;
// Abstraction: subclasses decide the surcharge; the parent implements common rounding.
public abstract class TicketPricing {
    protected abstract BigDecimal surcharge();
    public final BigDecimal price(BigDecimal base){return base.add(surcharge()).setScale(2,RoundingMode.HALF_UP);}
}
