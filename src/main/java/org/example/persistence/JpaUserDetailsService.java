package org.example.persistence;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class JpaUserDetailsService implements UserDetailsService {

    private final UserJpaRepository users;

    public JpaUserDetailsService(UserJpaRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UserEntity entity = users.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("user not found: " + username));
        List<SimpleGrantedAuthority> authorities = entity.getRoles().stream()
                .map(r -> new SimpleGrantedAuthority(r.startsWith("ROLE_") ? r : "ROLE_" + r))
                .toList();
        return User.withUsername(entity.getUsername())
                .password(entity.getPassword())
                .disabled(!entity.isEnabled())
                .authorities(authorities)
                .build();
    }
}
