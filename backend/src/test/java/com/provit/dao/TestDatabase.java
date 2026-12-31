package com.provit.dao;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.util.List;
import java.util.function.Function;

import org.springframework.aop.framework.ProxyFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.dao.support.PersistenceExceptionTranslationInterceptor;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.SharedEntityManagerCreator;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;

import com.provit.config.LocalPostgres;
import com.zaxxer.hikari.HikariDataSource;

import jakarta.persistence.EntityManager;

/**
 * schema.sql로 만든 테스트용 PostgreSQL 데이터베이스.
 * 서버와 테이블은 한 번만 만들어 함께 사용하고, 테스트를 시작할 때마다 이전 데이터를 지운다.
 */
public class TestDatabase implements AutoCloseable {

    private static HikariDataSource dataSource;
    private static LocalContainerEntityManagerFactoryBean factory;
    private static JpaTransactionManager transactionManager;

    private final Connection connection;

    public TestDatabase() throws Exception {
        start();
        connection = dataSource.getConnection();
        try (var statement = connection.createStatement()) {
            // 나머지 테이블은 외래키(ON DELETE CASCADE)로 함께 지워진다.
            for (String table : List.of("T_USER", "T_RECRUITMENT", "T_OCCUPATION")) {
                statement.executeUpdate("DELETE FROM " + table);
            }
        }
    }

    private static synchronized void start() throws Exception {
        if (transactionManager != null) {
            return;
        }
        dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(new LocalPostgres(null, 0).url("postgres"));
        dataSource.setUsername("postgres");
        dataSource.setMinimumIdle(1);
        try (var connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection,
                    new EncodedResource(new ClassPathResource("sql_query/schema.sql"), StandardCharsets.UTF_8));
        }

        var adapter = new HibernateJpaVendorAdapter();
        adapter.setDatabasePlatform("org.hibernate.dialect.PostgreSQLDialect");
        factory = new LocalContainerEntityManagerFactoryBean();
        factory.setDataSource(dataSource);
        factory.setJpaVendorAdapter(adapter);
        factory.setPackagesToScan("com.provit.entity");
        factory.getJpaPropertyMap().put("hibernate.physical_naming_strategy",
                "org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy");
        factory.afterPropertiesSet();
        transactionManager = new JpaTransactionManager(factory.getObject());
        transactionManager.setDataSource(dataSource);
    }

    public Connection connection() {
        return connection;
    }

    public JpaTransactionManager transactionManager() {
        return transactionManager;
    }

    /** 실제 서비스와 같이 트랜잭션과 예외 변환이 적용된 DAO를 만든다. */
    public <T> T dao(Class<T> type, Function<EntityManager, ? extends T> constructor) {
        var proxy = new ProxyFactory(constructor.apply(SharedEntityManagerCreator.createSharedEntityManager(factory.getObject())));
        proxy.addAdvice(new PersistenceExceptionTranslationInterceptor(factory));
        proxy.addAdvice(new TransactionInterceptor(transactionManager, new AnnotationTransactionAttributeSource()));
        return type.cast(proxy.getProxy());
    }

    @Override
    public void close() throws Exception {
        connection.close();
    }
}
