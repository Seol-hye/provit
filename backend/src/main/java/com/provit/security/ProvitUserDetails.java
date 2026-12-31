package com.provit.security;

import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.provit.dto.auth.UserDTO;

/** Spring Security가 사용하는 로그인 회원 정보 */
public class ProvitUserDetails implements UserDetails {

    private static final long serialVersionUID = 1L;

    private final transient UserDTO user;

    public ProvitUserDetails(UserDTO user) {
        this.user = user;
    }

    public UserDTO getUser() {
        return user;
    }

    public Long getUserNum() {
        return user.getUserNum();
    }

    /** 회원 권한 (USER, ADMIN) */
    public String getRole() {
        return user.getUserType() == null ? "USER" : user.getUserType().toUpperCase(Locale.ROOT);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + getRole()));
    }

    @Override
    public String getUsername() {
        return user.getUserEmail();
    }

    @Override
    public String getPassword() {
        return user.getUserPw();
    }

    /** 관리자가 정지한 기간에는 로그인할 수 없다. */
    @Override
    public boolean isAccountNonLocked() {
        return user.getBlockedDate() == null || !user.getBlockedDate().after(new Date());
    }
}
