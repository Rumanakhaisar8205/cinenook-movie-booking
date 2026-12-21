package com.cinenook.service;
import com.cinenook.domain.Seat;
import java.math.BigDecimal;
import java.util.Map;
import org.springframework.stereotype.Service;
@Service
public class PricingService {
    private final Map<Seat.Category,TicketPricing> rules=Map.of(Seat.Category.STANDARD,new StandardPricing(),
            Seat.Category.PREMIUM,new PremiumPricing());
    public BigDecimal price(Seat seat){return rules.get(seat.getCategory()).price(seat.getShow().getBasePrice());}
}
