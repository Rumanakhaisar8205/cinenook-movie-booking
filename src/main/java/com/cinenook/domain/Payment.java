package com.cinenook.domain;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name="payments")
public class Payment {
    public enum Status { PAID, REFUNDED }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @OneToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="booking_id",unique=true) private Booking booking;
    @Column(nullable=false,precision=10,scale=2) private BigDecimal amount;
    @Column(nullable=false,unique=true,length=50) private String transactionId;
    @Enumerated(EnumType.STRING) @Column(nullable=false) private Status status=Status.PAID;
    protected Payment(){}
    Payment(Booking booking,BigDecimal amount,String transactionId){this.booking=booking;this.amount=amount;this.transactionId=transactionId;}
    void refund(){if(status!=Status.PAID)throw new IllegalStateException("Payment not paid");status=Status.REFUNDED;}
    public BigDecimal getAmount(){return amount;} public String getTransactionId(){return transactionId;} public Status getStatus(){return status;}
}
