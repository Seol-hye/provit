package com.provit.dao.document.impl;

import java.util.List;

import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.provit.dao.JpaDaoSupport;
import com.provit.dao.document.DocumentReviewDAO;
import com.provit.dto.document.DocumentReviewDTO;
import com.provit.dto.document.DocumentReviewResultDTO;
import com.provit.dto.document.DocumentReviewResultDTO.Consistency;
import com.provit.dto.document.DocumentReviewResultDTO.Document;
import com.provit.dto.document.DocumentReviewResultDTO.Improvement;
import com.provit.dto.document.DocumentReviewResultDTO.Source;
import com.provit.dto.document.DocumentReviewResultDTO.Strength;
import com.provit.entity.DocumentReview;
import com.provit.entity.ReviewConsistency;
import com.provit.entity.ReviewDocument;
import com.provit.entity.ReviewImprovement;
import com.provit.entity.ReviewSource;
import com.provit.entity.ReviewStrength;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@Repository
public class DocumentReviewDAOImpl extends JpaDaoSupport implements DocumentReviewDAO {

    private static final String RESULT = "com.provit.dto.document.DocumentReviewResultDTO";
    private static final String REVIEW_COLUMNS = """
            r.reviewNum as reviewNum, r.userNum as userNum, r.requestId as requestId, r.requestHash as requestHash,
            r.reviewTitle as reviewTitle, r.reviewStatus as reviewStatus, r.reviewMode as reviewMode,
            r.customCriteria as customCriteria, r.instructions as instructions, r.modelName as modelName,
            r.promptVersion as promptVersion, r.responseVersion as responseVersion,
            r.createdAt as createdAt, r.finishedAt as finishedAt, r.errorMessage as errorMessage
            """;
    private static final String SELECT_REVIEW = "select new com.provit.dto.document.DocumentReviewDTO(" + REVIEW_COLUMNS
            + ") from DocumentReview r ";

    public DocumentReviewDAOImpl(EntityManager em) {
        super(em);
    }

    @Override
    @Transactional
    public int insertReview(DocumentReviewDTO review) {
        var entity = new DocumentReview();
        BeanUtils.copyProperties(review, entity,
                "reviewNum", "summary", "createdAt", "finishedAt", "errorMessage");
        entity.setReviewStatus("PROCESSING");
        int rows = insert(entity);
        review.setReviewNum(entity.getReviewNum());
        return rows;
    }

    @Override
    @Transactional
    public int insertDocument(Document document) {
        var entity = new ReviewDocument();
        BeanUtils.copyProperties(document, entity, "reviewDocumentNum");
        int rows = insert(entity);
        document.setReviewDocumentNum(entity.getReviewDocumentNum());
        return rows;
    }

    @Override
    @Transactional
    public int insertStrength(Strength strength) {
        var entity = new ReviewStrength();
        BeanUtils.copyProperties(strength, entity);
        return insert(entity);
    }

    @Override
    @Transactional
    public int insertImprovement(Improvement improvement) {
        var entity = new ReviewImprovement();
        BeanUtils.copyProperties(improvement, entity);
        return insert(entity);
    }

    @Override
    @Transactional
    public int insertConsistency(Consistency consistency) {
        var entity = new ReviewConsistency();
        BeanUtils.copyProperties(consistency, entity, "consistencyNum");
        int rows = insert(entity);
        consistency.setConsistencyNum(entity.getConsistencyNum());
        return rows;
    }

    @Override
    @Transactional
    public int insertSource(Source source) {
        var entity = new ReviewSource();
        BeanUtils.copyProperties(source, entity);
        return insert(entity);
    }

    @Override
    @Transactional
    public int completeReview(DocumentReviewDTO review) {
        return execute("""
                update DocumentReview r
                set r.summary = :summary, r.careerPreparationJson = :careerPreparationJson,
                    r.reviewStatus = 'COMPLETED', r.finishedAt = local datetime
                where r.reviewNum = :reviewNum and r.userNum = :userNum and r.reviewStatus = 'PROCESSING'
                """, "summary", review.getSummary(), "careerPreparationJson", review.getCareerPreparationJson(),
                "reviewNum", review.getReviewNum(), "userNum", review.getUserNum());
    }

    @Override
    @Transactional
    public int failReview(DocumentReviewDTO review) {
        return execute("""
                update DocumentReview r
                set r.reviewStatus = 'FAILED', r.errorMessage = :errorMessage, r.finishedAt = local datetime
                where r.reviewNum = :reviewNum and r.userNum = :userNum and r.reviewStatus = 'PROCESSING'
                """, "errorMessage", review.getErrorMessage(), "reviewNum", review.getReviewNum(),
                "userNum", review.getUserNum());
    }

    @Override
    @Transactional
    public int updateDocumentSummary(Document document) {
        return execute("""
                update ReviewDocument d set d.summary = :summary
                where d.reviewNum = :reviewNum and d.reviewDocumentNum = :reviewDocumentNum
                """, "summary", document.getSummary(), "reviewNum", document.getReviewNum(),
                "reviewDocumentNum", document.getReviewDocumentNum());
    }

    /** 결과를 저장하는 동안 다른 요청이 상태를 바꾸지 못하도록 행을 잠근다. */
    @Override
    @Transactional
    public String lockReview(int userNum, long reviewNum) {
        var rows = query(DocumentReview.class,
                "select r from DocumentReview r where r.reviewNum = :reviewNum and r.userNum = :userNum",
                "reviewNum", reviewNum, "userNum", userNum)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList();
        em.clear();
        return rows.isEmpty() ? null : rows.get(0).getReviewStatus();
    }

    @Override
    public DocumentReviewResultDTO selectReview(int userNum, long reviewNum) {
        return one(DocumentReviewResultDTO.class, "select new " + RESULT + "(" + REVIEW_COLUMNS + """
                , r.summary as summary, r.careerPreparationJson as careerPreparationJson)
                from DocumentReview r where r.reviewNum = :reviewNum and r.userNum = :userNum
                """, "reviewNum", reviewNum, "userNum", userNum);
    }

    @Override
    public DocumentReviewDTO selectByRequestId(int userNum, String requestId) {
        return one(DocumentReviewDTO.class, SELECT_REVIEW + "where r.userNum = :userNum and r.requestId = :requestId",
                "userNum", userNum, "requestId", requestId);
    }

    @Override
    public List<DocumentReviewDTO> selectReviews(int userNum, int offset, int pageSize) {
        return query(DocumentReviewDTO.class,
                SELECT_REVIEW + "where r.userNum = :userNum order by r.createdAt desc, r.reviewNum desc",
                "userNum", userNum).setFirstResult(offset).setMaxResults(pageSize).getResultList();
    }

    @Override
    public List<Document> selectDocuments(long reviewNum) {
        return list(Document.class, "select new " + RESULT + "$Document(" + """
                    d.reviewDocumentNum as reviewDocumentNum, d.reviewNum as reviewNum,
                    d.documentType as documentType, d.sourceDocumentNum as sourceDocumentNum,
                    d.documentTitle as documentTitle, d.sourceUpdatedAt as sourceUpdatedAt,
                    d.originalFileName as originalFileName, d.summary as summary)
                from ReviewDocument d where d.reviewNum = :reviewNum
                order by case d.documentType when 'resume' then 1 when 'cover-letter' then 2 else 3 end
                """, "reviewNum", reviewNum);
    }

    @Override
    public List<Strength> selectStrengths(long reviewNum) {
        return list(Strength.class, "select new " + RESULT + "$Strength(" + """
                    s.reviewNum as reviewNum, s.reviewDocumentNum as reviewDocumentNum,
                    s.displayOrder as displayOrder, s.title as title, s.reason as reason,
                    s.suggestion as suggestion, s.sourcesJson as sourcesJson)
                from ReviewStrength s where s.reviewNum = :reviewNum
                order by s.reviewDocumentNum nulls first, s.displayOrder
                """, "reviewNum", reviewNum);
    }

    @Override
    public List<Improvement> selectImprovements(long reviewNum) {
        return list(Improvement.class, "select new " + RESULT + "$Improvement(" + """
                    i.reviewDocumentNum as reviewDocumentNum, i.displayOrder as displayOrder,
                    i.section as section, i.title as title, i.issue as issue, i.original as original,
                    i.suggestion as suggestion, i.reason as reason)
                from ReviewImprovement i
                join ReviewDocument d on d.reviewDocumentNum = i.reviewDocumentNum
                where d.reviewNum = :reviewNum order by i.reviewDocumentNum, i.displayOrder
                """, "reviewNum", reviewNum);
    }

    @Override
    public List<Consistency> selectConsistencies(long reviewNum) {
        return list(Consistency.class, "select new " + RESULT + "$Consistency(" + """
                    c.consistencyNum as consistencyNum, c.reviewNum as reviewNum, c.displayOrder as displayOrder,
                    c.type as type, c.title as title, c.recommendation as recommendation)
                from ReviewConsistency c where c.reviewNum = :reviewNum order by c.displayOrder
                """, "reviewNum", reviewNum);
    }

    @Override
    public List<Source> selectSources(long reviewNum) {
        return list(Source.class, "select new " + RESULT + "$Source(" + """
                    s.consistencyNum as consistencyNum, s.reviewNum as reviewNum,
                    s.reviewDocumentNum as reviewDocumentNum, s.displayOrder as displayOrder,
                    d.documentType as documentType, s.section as section, s.text as text,
                    s.pageNumber as pageNumber)
                from ReviewSource s
                join ReviewDocument d on d.reviewDocumentNum = s.reviewDocumentNum and d.reviewNum = s.reviewNum
                where s.reviewNum = :reviewNum order by s.consistencyNum, s.displayOrder
                """, "reviewNum", reviewNum);
    }
}
