package com.cinenook.service;

import com.cinenook.domain.*;
import com.cinenook.repository.*;
import com.cinenook.web.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;

@Service
public class BookingService {
    private final AccountRepository accounts;private final ShowRepository shows;private final SeatRepository seats;
    private final BookingRepository bookings;private final PricingService pricing;private final PaymentProcessor payments;
    public BookingService(AccountRepository accounts,ShowRepository shows,SeatRepository seats,BookingRepository bookings,PricingService pricing,PaymentProcessor payments){
        this.accounts=accounts;this.shows=shows;this.seats=seats;this.bookings=bookings;this.pricing=pricing;this.payments=payments;
    }
    @Transactional
    public Dto.BookingView book(Long accountId,Dto.BookingInput in){
        if(in.seatIds().isEmpty() || in.seatIds().size()>8 || new HashSet<>(in.seatIds()).size()!=in.seatIds().size())
            throw ApiException.bad("Select 1–8 distinct seats.");
        // Serialize writes for the same show across database connections (not just Java threads).
        MovieShow show=shows.lockById(in.showId()).orElseThrow(()->ApiException.missing("Show not found."));
        if(!show.getMovie().isActive() || !show.getStartsAt().isAfter(ClockUtil.now()))throw ApiException.conflict("This show is no longer available.");
        List<Seat> selected=seats.findByShowIdAndIdIn(show.getId(),in.seatIds());
        if(selected.size()!=in.seatIds().size())throw ApiException.bad("One or more seats do not belong to this show.");
        if(selected.stream().anyMatch(s->s.getStatus()!=Seat.Status.AVAILABLE))
            throw ApiException.conflict("A selected seat has just been booked. Please choose again.");
        var account=accounts.findById(accountId).orElseThrow(()->ApiException.missing("Account not found."));
        Booking booking=new Booking(account,show);
        selected.sort(Comparator.comparing(Seat::getId));
        for(var seat:selected){seat.reserve();booking.addSeat(seat,pricing.price(seat));}
        booking.confirmPayment(payments.charge(booking.getTotal()));
        return Dto.BookingView.from(bookings.saveAndFlush(booking));
    }
    @Transactional(readOnly=true)
    public List<Dto.BookingView> history(Long accountId){
        return bookings.findByAccountIdOrderByBookedAtDesc(accountId).stream().map(Dto.BookingView::from).toList();
    }
    @Transactional
    public Dto.BookingView cancel(Long accountId,String reference){
        Booking booking=bookings.lockOwned(reference,accountId).orElseThrow(()->ApiException.missing("Booking not found."));
        MovieShow show=shows.lockById(booking.getShow().getId()).orElseThrow(()->ApiException.missing("Show not found."));
        if(booking.getStatus()!=Booking.Status.CONFIRMED)throw ApiException.conflict("Booking has already been cancelled.");
        if(!show.getStartsAt().isAfter(ClockUtil.now()))throw ApiException.conflict("A booking cannot be cancelled after the show starts.");
        payments.refund(booking.getPayment().getTransactionId(),booking.getTotal());
        booking.getDetails().forEach(d->d.getSeat().release());
        booking.cancel();
        return Dto.BookingView.from(booking);
    }
}
