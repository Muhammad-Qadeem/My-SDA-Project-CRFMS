package com.driveeasy.config;
import com.driveeasy.repo.UserRepo;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration @EnableWebSecurity
public class SecurityConfig {
  @Bean PasswordEncoder passwordEncoder(){ return new BCryptPasswordEncoder(); }
  @Bean UserDetailsService uds(UserRepo r){
    return email->{ var u=r.findByEmail(email.toLowerCase().trim()).orElseThrow(()->new UsernameNotFoundException(email));
      return User.withUsername(u.email).password(u.password).roles(u.role.name()).disabled(!u.active).build(); };
  }
  @Bean SecurityFilterChain chain(HttpSecurity http) throws Exception {
    http.authorizeHttpRequests(a->a
      .requestMatchers("/login","/signup").permitAll()
      .requestMatchers("/admin/**").hasRole("ADMIN")
      .requestMatchers("/manage/**").hasAnyRole("FLEET","ADMIN")
      .requestMatchers("/staff/**").hasAnyRole("STAFF","ADMIN")
      .requestMatchers("/driver/**").hasRole("DRIVER")
      .requestMatchers("/customer/**").hasRole("CUSTOMER")
      .anyRequest().authenticated())
     .formLogin(f->f.loginPage("/login").defaultSuccessUrl("/",true).permitAll())
     .logout(l->l.logoutUrl("/logout").logoutSuccessUrl("/login?logout").permitAll());
    return http.build();
  }
}
