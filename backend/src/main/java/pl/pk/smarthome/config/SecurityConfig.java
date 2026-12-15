package pl.pk.smarthome.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

	// TYMCZASOWO (etap 2): całe API bez logowania, żeby dało się testować sterowanie.
	// Etap 3 zastępuje to logowaniem JWT.
	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		return http
				.csrf(csrf -> csrf.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
				.build();
	}

	// TODO: /api/auth/** bez logowania, reszta wymaga JWT (oauth2ResourceServer)
	// TODO: PasswordEncoder (BCrypt)
	// TODO: JwtEncoder i JwtDecoder (HMAC, klucz z JwtProperties.secret)
	// TODO: CORS dla frontendu

}
