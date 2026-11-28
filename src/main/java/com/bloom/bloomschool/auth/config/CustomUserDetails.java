package com.bloom.bloomschool.auth.config;

import com.bloom.bloomschool.users.entity.Permissions;
import com.bloom.bloomschool.users.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collections;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class CustomUserDetails implements UserDetails {
    private final User user;

    @Override
    public Set<? extends GrantedAuthority> getAuthorities() {
        if (user.getRoles() == null) {
            return Collections.emptySet();
        }
        return user.getRoles().stream()
                .filter(role -> role.getPermissions() != null)
                .flatMap(role -> role.getPermissions().stream())
                .map(Permissions::getName)
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toSet());
    }

    @Override public String getPassword()  { return user.getPassword(); }

    @Override public String getUsername()  { return user.getUsername(); }

    @Override public boolean isEnabled()   { return user.isActive() || user.isFirstLogin(); }

    @Override public boolean isAccountNonExpired()     { return true; }

    @Override public boolean isAccountNonLocked()      { return !user.isAccountLocked(); }
    
    @Override public boolean isCredentialsNonExpired() { return true; }

    public User getUser() { return user; }
}