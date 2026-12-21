package com.cinenook.web;
import com.cinenook.service.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import java.util.*;
@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService bookings;
    public BookingController(BookingService bookings){this.bookings=bookings;}
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Dto.BookingView book(@AuthenticationPrincipal TokenService.Identity id,@Valid @RequestBody Dto.BookingInput in){return bookings.book(id.accountId(),in);}
    @GetMapping public List<Dto.BookingView> history(@AuthenticationPrincipal TokenService.Identity id){return bookings.history(id.accountId());}
    @PostMapping("/{reference}/cancel")
    public Dto.BookingView cancel(@AuthenticationPrincipal TokenService.Identity id,@PathVariable String reference){return bookings.cancel(id.accountId(),reference);}
}
