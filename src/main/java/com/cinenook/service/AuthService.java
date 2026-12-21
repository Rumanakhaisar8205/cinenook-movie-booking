package com.cinenook.service;
import com.cinenook.domain.Account;
import com.cinenook.repository.AccountRepository;
import com.cinenook.web.*;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import java.util.Locale;
import java.nio.charset.StandardCharsets;
@Service
public class AuthService {
    private final AccountRepository accounts;private final PasswordEncoder encoder;private final TokenService tokens;
    public AuthService(AccountRepository accounts,PasswordEncoder encoder,TokenService tokens){this.accounts=accounts;this.encoder=encoder;this.tokens=tokens;}
    private String normalize(String email){return email.trim().toLowerCase(Locale.ROOT);}
    @Transactional
    public Dto.Auth register(Dto.Register in){
        String email=normalize(in.email());
        if(in.password().getBytes(StandardCharsets.UTF_8).length>72)throw ApiException.bad("Password must be at most 72 UTF-8 bytes.");
        if(accounts.existsByEmail(email))throw ApiException.conflict("Email is already registered.");
        var account=accounts.saveAndFlush(new Account(in.name().trim(),email,encoder.encode(in.password()),Account.Role.CUSTOMER));
        return new Dto.Auth(tokens.issue(account),Dto.Profile.from(account));
    }
    @Transactional(readOnly=true)
    public Dto.Auth login(Dto.Login in){
        var a=accounts.findByEmail(normalize(in.email())).orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"Incorrect email or password."));
        if(in.password().getBytes(StandardCharsets.UTF_8).length>72 || !encoder.matches(in.password(),a.getPasswordHash()))
            throw new ApiException(HttpStatus.UNAUTHORIZED,"Incorrect email or password.");
        return new Dto.Auth(tokens.issue(a),Dto.Profile.from(a));
    }
    @Transactional(readOnly=true)
    public Dto.Profile profile(Long id){return Dto.Profile.from(accounts.findById(id).orElseThrow(()->ApiException.missing("Account not found.")));}
}
