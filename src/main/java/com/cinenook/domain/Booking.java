package com.cinenook.domain;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name="bookings")
public class Booking {
    public enum Status { CONFIRMED, CANCELLED }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,unique=true,length=36) private String reference;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="account_id") private Account account;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="show_id") private MovieShow show;
    @Column(nullable=false) private Instant bookedAt;
    @Column(nullable=false,precision=10,scale=2) private BigDecimal total=BigDecimal.ZERO;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private Status status=Status.CONFIRMED;
    @OneToMany(mappedBy="booking",cascade=CascadeType.ALL,orphanRemoval=true) private List<BookingDetail> details=new ArrayList<>();
    @OneToOne(mappedBy="booking",cascade=CascadeType.ALL,optional=false) private Payment payment;
    protected Booking(){}
    public Booking(Account account, MovieShow show){
        this.account=account;this.show=show;this.reference=UUID.randomUUID().toString();this.bookedAt=Instant.now();
    }
    public void addSeat(Seat seat,BigDecimal price){
        if(payment!=null)throw new IllegalStateException("Booking already paid");
        details.add(new BookingDetail(this,seat,price));total=total.add(price);
    }
    public void confirmPayment(String transactionId){ if(payment!=null || details.isEmpty())throw new IllegalStateException("Invalid payment");payment=new Payment(this,total,transactionId); }
    public void cancel(){if(status!=Status.CONFIRMED)throw new IllegalStateException("Booking is already cancelled");
        payment.refund();status=Status.CANCELLED;}
    public Long getId(){return id;} public String getReference(){return reference;}
    public Account getAccount(){return account;} public MovieShow getShow(){return show;}
    public Instant getBookedAt(){return bookedAt;} public BigDecimal getTotal(){return total;}
    public Status getStatus(){return status;} public List<BookingDetail> getDetails(){return Collections.unmodifiableList(details);}
    public Payment getPayment(){return payment;}
}
