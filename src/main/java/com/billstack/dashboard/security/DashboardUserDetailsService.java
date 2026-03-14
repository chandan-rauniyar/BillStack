package com.billstack.dashboard.security;

import com.billstack.common.entity.BusinessUser;
import com.billstack.common.repository.BusinessUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

// Spring Security calls this automatically during login
// to load user by email and verify password

@Service
@RequiredArgsConstructor
public class DashboardUserDetailsService implements UserDetailsService {

    private final BusinessUserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        BusinessUser businessUser = userRepository
                .findByEmail(email).
                orElseThrow(()->
                        new UsernameNotFoundException(
                                "User Not found: " +email
                        )
                );

        // Build Spring Security UserDetails from our entity
        return User.builder()
                .username(businessUser.getEmail())
                // OAuth users have no password
                // empty string prevents null pointer in Spring Security
                .password(
                        businessUser.getPasswordHash() != null
                                ? businessUser.getPasswordHash()
                                : ""
                )
                .authorities(List.of(
                        new SimpleGrantedAuthority(
                                "ROLE_" + businessUser.getRole().name()
                        )
                ))
                // locked = not active
                .accountLocked(!businessUser.getIsActive())
                .build();
    }

}
