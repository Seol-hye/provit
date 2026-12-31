package com.provit.config;

import org.hibernate.dialect.H2Dialect;
import org.hibernate.dialect.H2SqlAstTranslator;
import org.hibernate.dialect.NullOrdering;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.sql.ast.SqlAstTranslator;
import org.hibernate.sql.ast.SqlAstTranslatorFactory;
import org.hibernate.sql.ast.spi.StandardSqlAstTranslatorFactory;
import org.hibernate.sql.ast.tree.Statement;
import org.hibernate.sql.ast.tree.predicate.LikePredicate;
import org.hibernate.sql.exec.spi.JdbcOperation;

/**
 * local 프로필 전용: H2를 Oracle 호환 모드로 쓸 때의 LIKE와 NULL 정렬 차이를 맞춘다.
 * Hibernate가 LIKE 뒤에 붙이는 {@code escape ''}가 이 모드에서는 NULL이 되어 검색 결과가 항상 비기 때문에 생략한다.
 */
public class OracleModeH2Dialect extends H2Dialect {

    /** 접속 URL의 DEFAULT_NULL_ORDERING=HIGH와 맞춘다. (Oracle처럼 NULL을 가장 큰 값으로 정렬) */
    @Override
    public NullOrdering getNullOrdering() {
        return NullOrdering.GREATEST;
    }

    @Override
    public SqlAstTranslatorFactory getSqlAstTranslatorFactory() {
        return new StandardSqlAstTranslatorFactory() {
            @Override
            protected <T extends JdbcOperation> SqlAstTranslator<T> buildTranslator(
                    SessionFactoryImplementor sessionFactory, Statement statement) {
                return new H2SqlAstTranslator<>(sessionFactory, statement) {
                    @Override
                    public void visitLikePredicate(LikePredicate like) {
                        like.getMatchExpression().accept(this);
                        appendSql(like.isNegated() ? " not like " : " like ");
                        like.getPattern().accept(this);
                        if (like.getEscapeCharacter() != null) {
                            appendSql(" escape ");
                            like.getEscapeCharacter().accept(this);
                        }
                    }
                };
            }
        };
    }
}
