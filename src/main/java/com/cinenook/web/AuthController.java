package com.cinenook.web;
import com.cinenook.service.*;
import com.cinenook.config.SecurityConfig;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.http.HttpStatus;
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService auth;private final TokenService tokens;
    public AuthController(AuthService auth,TokenService tokens){this.auth=auth;this.tokens=tokens;}
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED) public Dto.Auth register(@Valid @RequestBody Dto.Register in){return auth.register(in);}
    @PostMapping("/login") public Dto.Auth login(@Valid @RequestBody Dto.Login in){return auth.login(in);}
    @GetMapping("/me") public Dto.Profile me(@AuthenticationPrincipal TokenService.Identity identity){return auth.profile(identity.accountId());}
    @PostMapping("/logout") @ResponseStatus(HttpStatus.NO_CONTENT) public void logout(@RequestHeader("Authorization") String header){tokens.revoke(SecurityConfig.token(header));}
}
