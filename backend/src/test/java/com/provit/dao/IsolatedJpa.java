package com.provit.dao;

import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

import javax.sql.DataSource;

import org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy;
import org.hibernate.boot.model.naming.Identifier;
import org.hibernate.engine.jdbc.env.spi.JdbcEnvironment;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.dao.support.PersistenceExceptionTranslationInterceptor;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

/** 실제 테이블 대신 이름을 바꾼 임시 테이블에 연결하는 테스트용 JPA 환경 */
public class IsolatedJpa implements AutoCloseable {

    private final LocalContainerEntityManagerFactoryBean factoryBean = new LocalContainerEntityManagerFactoryBean();
    private final EntityManagerFactory factory;
    private final JpaTransactionManager transactionManager;

    /** names: 원래 테이블·시퀀스 이름(대문자)과 임시 이름 */
    public IsolatedJpa(DataSource dataSource, String dialect, Map<String, String> names) {
        var adapter = new HibernateJpaVendorAdapter();
        adapter.setDatabasePlatform(dialect);
        factoryBean.setDataSource(dataSource);
        factoryBean.setJpaVendorAdapter(adapter);
        factoryBean.setPackagesToScan("com.provit.entity");
        factoryBean.getJpaPropertyMap().put("hibernate.physical_naming_strategy", new CamelCaseToUnderscoresNamingStrategy() {
            @Override
            public Identifier toPhysicalTableName(Identifier name, JdbcEnvironment environment) {
                return rename(name);
            }

            @Override
            public Identifier toPhysicalSequenceName(Identifier name, JdbcEnvironment environment) {
                return rename(name);
            }

            private Identifier rename(Identifier name) {
                String original = name.getText().toUpperCase(Locale.ROOT);
                return Identifier.toIdentifier(names.getOrDefault(original, original));
            }
        });
        factoryBean.afterPropertiesSet();
        factory = factoryBean.getObject();
        transactionManager = new JpaTransactionManager(factory);
        transactionManager.setDataSource(dataSource);
    }

    public JpaTransactionManager transactionManager() {
        return transactionManager;
    }

    /** 실제 서비스와 같이 트랜잭션과 예외 변환이 적용된 DAO를 만든다. */
    public <T> T dao(Class<T> type, Function<EntityManager, ? extends T> constructor) {
        var proxy = new ProxyFactory(constructor.apply(SharedEntityManagerCreator.createSharedEntityManager(factory)));
        proxy.addAdvice(new PersistenceExceptionTranslationInterceptor(factoryBean));
        proxy.addAdvice(new TransactionInterceptor(transactionManager, new AnnotationTransactionAttributeSource()));
        return type.cast(proxy.getProxy());
    }

    @Override
    public void close() {
        factoryBean.destroy();
    }
}
