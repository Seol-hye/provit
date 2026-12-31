package com.provit.security;

import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.provit.dao.auth.UserDAO;
import com.provit.dto.auth.UserDTO;

/** 로그인할 때 이메일로 회원을 찾는다. */
@Service
public class ProvitUserDetailsService implements UserDetailsService {

    private final UserDAO userDAO;

    public ProvitUserDetailsService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    @Override
    public ProvitUserDetails loadUserByUsername(String email) {
        UserDTO user = userDAO.selectByEmail(email);
        if (user == null || Integer.valueOf(1).equals(user.getUserIsDeleted())) {
            throw new UsernameNotFoundException("존재하지 않거나 탈퇴한 회원입니다.");
        }
        return new ProvitUserDetails(user);
    }
}
