package com.meterflow.config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
@Configuration
public class SecurityConfig {
 @Bean PasswordEncoder passwordEncoder(){ return new BCryptPasswordEncoder(); }
 @Bean UserDetailsService users(PasswordEncoder encoder){
  return new InMemoryUserDetailsManager(User.withUsername("admin").password(encoder.encode(
   System.getenv().getOrDefault("METERFLOW_ADMIN_PASSWORD","change-me-now"))).roles("ADMIN").build());
 }
 @Bean SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
  return http.csrf(csrf->csrf.disable()).authorizeHttpRequests(a->a
   .requestMatchers("/", "/index.html", "/css/**", "/js/**", "/actuator/health", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
   .anyRequest().authenticated()).httpBasic(Customizer.withDefaults()).build();
 }
}
