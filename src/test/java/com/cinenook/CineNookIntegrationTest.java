package com.cinenook;

import com.cinenook.domain.Seat;
import com.cinenook.service.*;
import com.cinenook.web.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import java.util.*;
import java.util.concurrent.*;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties={
    "spring.datasource.url=jdbc:h2:mem:cinenook_test;DB_CLOSE_DELAY=-1",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "app.demo.seed=true","app.demo.admin-password=LocalAdmin123!"
})
@AutoConfigureMockMvc
class CineNookIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired AuthService auth;
    @Autowired CatalogService catalog;
    @Autowired BookingService bookings;

    private Dto.Auth user(){
        return auth.register(new Dto.Register("Test User",UUID.randomUUID()+"@example.test","TestPass123!"));
    }
    private Dto.SeatMap seatMap(){
        return catalog.seats(catalog.shows(catalog.movies().get(0).id()).get(0).id());
    }
    private static long available(Dto.SeatMap map){
        return map.seats().stream().filter(s->s.status().equals("AVAILABLE")).findFirst().orElseThrow().id();
    }

    @Test void publicCatalogAndHealth() throws Exception {
        mvc.perform(get("/api/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get("/api/movies")).andExpect(status().isOk()).andExpect(jsonPath("$[0].title").exists());
        var map=seatMap();assertEquals(84,map.seats().size());
        assertEquals(24,map.seats().stream().filter(s->s.category().equals("PREMIUM")).count());
        mvc.perform(get("/api/shows/"+map.show().id()+"/seats")).andExpect(status().isOk()).andExpect(jsonPath("$.seats.length()").value(84));
    }

    @Test void staticFrontendCorsIsRestricted() throws Exception {
        mvc.perform(options("/api/bookings")
            .header("Origin","https://cinenook-live-demo.onrender.com")
            .header("Access-Control-Request-Method","POST")
            .header("Access-Control-Request-Headers","authorization,content-type"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin","https://cinenook-live-demo.onrender.com"));
        mvc.perform(get("/api/movies").header("Origin","https://cinenook-live-demo.onrender.com"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin","https://cinenook-live-demo.onrender.com"));
        mvc.perform(options("/api/bookings")
            .header("Origin","https://untrusted.example")
            .header("Access-Control-Request-Method","POST"))
            .andExpect(status().isForbidden());
    }

    @Test void authPermissionsAndValidation()throws Exception{
        mvc.perform(get("/api/bookings")).andExpect(status().isUnauthorized());
        var u=user();
        mvc.perform(get("/api/admin/movies").header("Authorization","Bearer "+u.token())).andExpect(status().isForbidden());
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+u.token())).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(u.user().email()));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(new Dto.Login(u.user().email(),"wrong-pass")))).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(new Dto.Register("Dup",u.user().email(),"Password123!")))).andExpect(status().isConflict());
        mvc.perform(post("/api/auth/logout").header("Authorization","Bearer "+u.token())).andExpect(status().isNoContent());
        mvc.perform(get("/api/auth/me").header("Authorization","Bearer "+u.token())).andExpect(status().isUnauthorized());
    }
    @Test void bookingLifecycleAndOwnership()throws Exception{
        var u=user();var other=user();var map=seatMap();
        var chosen=map.seats().stream().filter(s->s.status().equals("AVAILABLE")).filter(s->s.category().equals("STANDARD")).findFirst().orElseThrow();
        var premium=map.seats().stream().filter(s->s.status().equals("AVAILABLE")).filter(s->s.category().equals("PREMIUM")).findFirst().orElseThrow();
        var input=new Dto.BookingInput(map.show().id(),List.of(chosen.id(),premium.id()),"DEMO");
        var res=mvc.perform(post("/api/bookings").header("Authorization","Bearer "+u.token()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(input)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("CONFIRMED")).andReturn();
        var ticket=json.readValue(res.getResponse().getContentAsString(),Dto.BookingView.class);
        assertEquals(0,ticket.total().compareTo(chosen.price().add(premium.price())));
        assertEquals("BOOKED",catalog.seats(map.show().id()).seats().stream().filter(s->s.id().equals(chosen.id())).findFirst().orElseThrow().status());
        mvc.perform(post("/api/bookings/"+ticket.reference()+"/cancel").header("Authorization","Bearer "+other.token())).andExpect(status().isNotFound());
        mvc.perform(post("/api/bookings").header("Authorization","Bearer "+other.token()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(input))).andExpect(status().isConflict());
        mvc.perform(get("/api/bookings").header("Authorization","Bearer "+u.token())).andExpect(status().isOk()).andExpect(jsonPath("$[0].reference").value(ticket.reference()));
        mvc.perform(post("/api/bookings/"+ticket.reference()+"/cancel").header("Authorization","Bearer "+u.token())).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED")).andExpect(jsonPath("$.paymentStatus").value("REFUNDED"));
        assertEquals("AVAILABLE",catalog.seats(map.show().id()).seats().stream().filter(s->s.id().equals(chosen.id())).findFirst().orElseThrow().status());
        mvc.perform(post("/api/bookings/"+ticket.reference()+"/cancel").header("Authorization","Bearer "+u.token())).andExpect(status().isConflict());
    }
    @Test void duplicateSeatAndWrongShowRejected(){
        var u=user();var m=seatMap();var id=available(m);
        var ex=assertThrows(ApiException.class,()->bookings.book(u.user().id(),new Dto.BookingInput(m.show().id(),List.of(id,id),"DEMO")));
        assertEquals(400,ex.getStatus().value());
        var another=catalog.shows(catalog.movies().get(1).id()).get(0);
        var wrong=available(catalog.seats(another.id()));
        assertEquals(400,assertThrows(ApiException.class,()->bookings.book(u.user().id(),new Dto.BookingInput(m.show().id(),List.of(wrong),"DEMO"))).getStatus().value());
    }
    @Test void concurrentBookingExactlyOneSucceeds() throws Exception{
        var u=user();var v=user();var map=seatMap();long seat=available(map);
        var input=new Dto.BookingInput(map.show().id(),List.of(seat),"DEMO");
        var pool=Executors.newFixedThreadPool(2);var start=new CountDownLatch(1);
        try{
            Callable<Integer> one=()->attempt(start,u.user().id(),input);
            Callable<Integer> two=()->attempt(start,v.user().id(),input);
            var a=pool.submit(one);var b=pool.submit(two);start.countDown();
            assertEquals(Set.of(201,409),new HashSet<>(List.of(a.get(20,TimeUnit.SECONDS),b.get(20,TimeUnit.SECONDS))));
            var tickets=new ArrayList<Dto.BookingView>();tickets.addAll(bookings.history(u.user().id()));tickets.addAll(bookings.history(v.user().id()));
            assertEquals(1,tickets.size());
        }finally{pool.shutdownNow();}
    }
    private int attempt(CountDownLatch start,Long id,Dto.BookingInput input)throws InterruptedException{
        start.await();try{bookings.book(id,input);return 201;}catch(ApiException ex){return ex.getStatus().value();}
    }
    @Test void adminCanManageCatalogueAndSchedule() throws Exception{
        var admin=auth.login(new Dto.Login("admin@cinenook.local","LocalAdmin123!"));
        String bearer="Bearer "+admin.token();
        var data=new Dto.MovieInput("Test premiere","Drama",90,"English","U","A test film.","forest");
        var result=mvc.perform(post("/api/admin/movies").header("Authorization",bearer).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)))
            .andExpect(status().isCreated()).andReturn();
        Long movieId=json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        var show=new Dto.ShowInput(movieId,catalog.theatres().get(0).id(),"Test Screen",ClockUtil.now().plusDays(3).withNano(0),new BigDecimal("180.00"));
        mvc.perform(post("/api/admin/shows").header("Authorization",bearer).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(show))).andExpect(status().isCreated()).andExpect(jsonPath("$.available").value(84));
        mvc.perform(post("/api/admin/shows").header("Authorization",bearer).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(show))).andExpect(status().isConflict());
        mvc.perform(put("/api/admin/movies/"+movieId).header("Authorization",bearer).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(new Dto.MovieInput("Edited film","Drama",90,"English","U","Edited.","forest"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Edited film"));
        mvc.perform(delete("/api/admin/movies/"+movieId).header("Authorization",bearer)).andExpect(status().isNoContent());
        assertTrue(catalog.movies().stream().noneMatch(m->m.id().equals(movieId)));
    }
    @Test void polymorphicPricing(){
        TicketPricing standard=new StandardPricing(),premium=new PremiumPricing();
        assertEquals(new BigDecimal("200.00"),standard.price(new BigDecimal("200")));
        assertEquals(new BigDecimal("280.00"),premium.price(new BigDecimal("200")));
    }
}
