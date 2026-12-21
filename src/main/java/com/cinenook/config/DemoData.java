package com.cinenook.config;

import com.cinenook.domain.*;
import com.cinenook.repository.*;
import com.cinenook.service.*;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
public class DemoData {
    @Bean ApplicationRunner seed(MovieRepository movies,TheatreRepository theatres,ShowRepository shows,AccountRepository accounts,
            AdminService admin,PasswordEncoder encoder,TransactionTemplate tx,
            @Value("${app.demo.seed}") boolean seed,@Value("${app.demo.admin-password:}") String adminPassword){
        return args->tx.executeWithoutResult(status->{
            if(!adminPassword.isBlank() && !accounts.existsByEmail("admin@cinenook.local")){
                if(adminPassword.length()<12 || adminPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>72)
                    throw new IllegalArgumentException("ADMIN_PASSWORD must have 12–72 UTF-8 bytes.");
                accounts.save(new Account("Cinema Admin","admin@cinenook.local",encoder.encode(adminPassword),Account.Role.ADMIN));
            }
            if(!seed)return;
            if(theatres.count()==0)theatres.saveAll(List.of(new Theatre("CineNook Central","Vidyanagar, Hubballi"),new Theatre("CineNook Pavilion","Gokul Road, Hubballi")));
            if(movies.count()==0)movies.saveAll(List.of(
                new Movie("Beyond the Orbit","Sci-fi",128,"English","U/A","When a lost transmission reaches a solitary space station, an astronaut must decide how far to go for a second chance.","orbit"),
                new Movie("Neon Hour","Thriller",116,"English","U/A","One city, one night, and a mysterious message that turns a quiet evening into a race against time.","neon"),
                new Movie("The Quiet Woods","Mystery",105,"Kannada","U/A","Returning to her childhood village, a young journalist discovers that the forest holds a forgotten secret.","forest"),
                new Movie("Sand & Sun","Adventure",142,"Hindi","U","A reluctant traveller follows an old map across the dunes and finds an unexpected companion along the way.","dunes")
            ));
            var venues=theatres.findAll();var catalog=movies.findByActiveTrueOrderByIdAsc();
            LocalDate today=ClockUtil.now().toLocalDate();
            for(int index=0;index<catalog.size();index++){
                Movie movie=catalog.get(index);
                if(!Set.of("Beyond the Orbit","Neon Hour","The Quiet Woods","Sand & Sun").contains(movie.getTitle()))continue;
                // Regenerate only when no upcoming sessions remain; archived titles stay archived.
                if(!shows.findByMovieIdAndStartsAtAfterOrderByStartsAtAsc(movie.getId(),ClockUtil.now()).isEmpty())continue;
                Theatre theatre=venues.get(index%venues.size());
                for(int day=0;day<4;day++)for(int hour:new int[]{11,15,19}){
                    LocalDateTime time=today.plusDays(day).atTime(hour,30);
                    if(time.isAfter(ClockUtil.now()))admin.createShow(movie,theatre,"Screen "+(movie.getId()),time,new BigDecimal(index==0?"240.00":"200.00"));
                }
            }
        });
    }
}
