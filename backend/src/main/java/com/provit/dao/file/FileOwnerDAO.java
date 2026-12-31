package com.provit.dao.file;

import org.springframework.stereotype.Repository;

import com.provit.dao.JpaDaoSupport;

import jakarta.persistence.EntityManager;

/** 파일을 올리거나 지우기 전에 소유자를 확인한다. */
@Repository
public class FileOwnerDAO extends JpaDaoSupport {

    public FileOwnerDAO(EntityManager em) {
        super(em);
    }

    public Integer selectPortfolioOwner(long portfolioNum) {
        return one(Integer.class, "select p.userNum from Portfolio p where p.portfolioNum = :portfolioNum",
                "portfolioNum", Math.toIntExact(portfolioNum));
    }

    public Long selectPostOwner(long postNum) {
        return one(Long.class, "select p.user.userNum from Post p where p.postNum = :postNum", "postNum", postNum);
    }

    public boolean existsActiveUser(long userNum) {
        return count("""
                select count(u) from User u
                where u.userNum = :userNum and (u.userIsDeleted is null or u.userIsDeleted = 0)
                """, "userNum", userNum) > 0;
    }
}
