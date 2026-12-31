package com.provit.dao.auth.impl;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.provit.dao.JpaDaoSupport;
import com.provit.dao.auth.RefreshTokenDAO;
import com.provit.dto.auth.RefreshTokenDTO;
import com.provit.entity.RefreshToken;

import jakarta.persistence.EntityManager;

@Repository
public class RefreshTokenDAOImpl extends JpaDaoSupport implements RefreshTokenDAO {

    public RefreshTokenDAOImpl(EntityManager em) {
        super(em);
    }

    @Override
    @Transactional
    public int insert(RefreshTokenDTO refreshToken) {
        RefreshToken token = new RefreshToken();
        token.setTokenId(refreshToken.getTokenId());
        token.setUserNum(refreshToken.getUserNum());
        token.setExpiresAt(refreshToken.getExpiresAt());
        return insert((Object) token);
    }

    @Override
    public RefreshTokenDTO selectByTokenId(String tokenId) {
        return one(RefreshTokenDTO.class, """
                select new com.provit.dto.auth.RefreshTokenDTO(
                    t.tokenId as tokenId, t.userNum as userNum, t.expiresAt as expiresAt)
                from RefreshToken t where t.tokenId = :tokenId
                """, "tokenId", tokenId);
    }

    @Override
    @Transactional
    public int deleteByTokenId(String tokenId) {
        return execute("delete from RefreshToken t where t.tokenId = :tokenId", "tokenId", tokenId);
    }

    @Override
    @Transactional
    public int deleteExpired() {
        return execute("delete from RefreshToken t where t.expiresAt <= local datetime");
    }
}
