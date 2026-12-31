package com.provit.dao;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;

/**
 * DB 연결 확인용 DAO
 */
@Repository
public class TestDao extends JpaDaoSupport {

    public TestDao(EntityManager em) {
        super(em);
    }

    public String selectCurrentTime() {
        try {
            return one(String.class, "select format(local datetime as 'yyyy-MM-dd HH:mm:ss')");
        } catch (Exception e) {
            return "DB 연결 대기 중 (미연결 시 기본값 반환)";
        }
    }
}
