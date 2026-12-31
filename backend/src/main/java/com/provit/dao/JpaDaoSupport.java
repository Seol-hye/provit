package com.provit.dao;

import java.util.List;

import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DuplicateKeyException;

import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;

/**
 * JPA DAO 공통 기능.
 * 조회는 DTO로 바로 받고, 저장·수정은 즉시 DB에 반영한 뒤 영속성 컨텍스트를 비운다.
 * 그래서 같은 트랜잭션에서 수정 후 다시 조회해도 항상 DB의 최신 값을 읽는다.
 */
public abstract class JpaDaoSupport {

    protected final EntityManager em;

    protected JpaDaoSupport(EntityManager em) {
        this.em = em;
    }

    /** params는 이름, 값 순서로 전달한다. */
    protected <T> TypedQuery<T> query(Class<T> type, String jpql, Object... params) {
        TypedQuery<T> query = em.createQuery(jpql, type);
        for (int i = 0; i < params.length; i += 2) {
            query.setParameter((String) params[i], emptyToNull(params[i + 1]));
        }
        return query;
    }

    protected <T> List<T> list(Class<T> type, String jpql, Object... params) {
        return query(type, jpql, params).getResultList();
    }

    /** 결과가 없으면 null을 반환한다. */
    protected <T> T one(Class<T> type, String jpql, Object... params) {
        List<T> rows = list(type, jpql, params);
        return rows.isEmpty() ? null : rows.get(0);
    }

    protected int count(String jpql, Object... params) {
        return one(Long.class, jpql, params).intValue();
    }

    /** UPDATE/DELETE를 실행하고 변경된 행 수를 반환한다. */
    protected int execute(String jpql, Object... params) {
        var query = em.createQuery(jpql);
        for (int i = 0; i < params.length; i += 2) {
            query.setParameter((String) params[i], emptyToNull(params[i + 1]));
        }
        int rows = query.executeUpdate();
        em.clear();
        return rows;
    }

    /**
     * 제약 조건 위반을 호출한 자리에서 바로 알 수 있도록 즉시 INSERT한다.
     * 기본 예외 변환은 중복 키와 다른 위반을 구분하지 않으므로 중복 키만 DuplicateKeyException으로 알린다.
     */
    protected int insert(Object entity) {
        clearEmptyStrings(entity);
        try {
            em.persist(entity);
            em.flush();
            return 1;
        } catch (ConstraintViolationException exception) {
            if ("23505".equals(exception.getSQLState())) {
                throw new DuplicateKeyException("이미 저장된 데이터입니다.", exception);
            }
            throw exception;
        } finally {
            em.clear();
        }
    }

    /** 빈 문자열을 NULL로 다루던 Oracle과 같은 결과가 나오도록 저장·검색 값의 빈 문자열을 NULL로 바꾼다. */
    private static Object emptyToNull(Object value) {
        return "".equals(value) ? null : value;
    }

    private void clearEmptyStrings(Object entity) {
        var persister = sessionFactory().getMappingMetamodel().getEntityDescriptor(entity.getClass());
        Object[] values = persister.getPropertyValues(entity);
        for (int i = 0; i < values.length; i++) {
            if ("".equals(values[i])) {
                persister.setPropertyValue(entity, i, null);
            }
        }
    }

    private SessionFactoryImplementor sessionFactory() {
        return em.getEntityManagerFactory().unwrap(SessionFactoryImplementor.class);
    }

    /** 조회 없이 외래 키만 연결한다. */
    protected <T> T ref(Class<T> type, Object id) {
        return id == null ? null : em.getReference(type, id);
    }

    /** 저장하기 전에 번호가 먼저 필요할 때 사용한다. SQL은 연결된 DB에 맞게 Hibernate가 만든다. */
    protected int nextValue(String sequence) {
        String sql = sessionFactory().getJdbcServices()
                .getDialect().getSequenceSupport().getSequenceNextValString(sequence);
        return ((Number) em.createNativeQuery(sql).getSingleResult()).intValue();
    }
}
