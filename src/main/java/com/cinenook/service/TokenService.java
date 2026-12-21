package com.cinenook.service;
import org.springframework.stereotype.Service;
import java.security.SecureRandom;
import java.time.*;
import java.util.Base64;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Optional;
import com.cinenook.domain.Account;
@Service
public class TokenService {
    public record Identity(Long accountId,String role){}
    private record Session(Identity identity,Instant expires){}
    private final ConcurrentHashMap<String,Session> sessions=new ConcurrentHashMap<>();
    private final SecureRandom random=new SecureRandom();
    public String issue(Account account){
        Instant now=Instant.now();
        sessions.entrySet().removeIf(e->!e.getValue().expires().isAfter(now));
        byte[] bytes=new byte[32];random.nextBytes(bytes);
        String token=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token,new Session(new Identity(account.getId(),account.getRole().name()),now.plus(Duration.ofHours(12))));
        return token;
    }
    public Optional<Identity> resolve(String token){
        if(token==null)return Optional.empty();
        Session session=sessions.get(token);
        if(session==null)return Optional.empty();
        if(!session.expires().isAfter(Instant.now())){sessions.remove(token,session);return Optional.empty();}
        return Optional.of(session.identity());
    }
    public void revoke(String token){if(token!=null)sessions.remove(token);}
}
