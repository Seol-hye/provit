package com.provit.dao.admin.impl;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.provit.dao.JpaDaoSupport;
import com.provit.dao.admin.AdminReportDAO;
import com.provit.dto.admin.AdminReportDTO;

import jakarta.persistence.EntityManager;

@Repository
public class AdminReportDAOImpl extends JpaDaoSupport implements AdminReportDAO {

    public AdminReportDAOImpl(EntityManager em) {
        super(em);
    }

    @Override
    public List<AdminReportDTO> selectReportList(Map<String, Object> params) {
        return query(AdminReportDTO.class, """
                select new com.provit.dto.admin.AdminReportDTO(
                    r.reportNum as reportNum, r.reporter.userNum as reporterNum, u.userNickname as reporterNickname,
                    r.targetType as targetType, r.targetNum as targetNum,
                    coalesce(case when r.targetType = 'POST' then substring(p.postTitle, 1, 50)
                                  when r.targetType = 'COMMENT' then substring(c.commentContent, 1, 50) end,
                             '내용 없음 (삭제됨)') as targetContentPreview,
                    c.post.postNum as commentPostNum, r.reportReason as reportReason,
                    r.reportStatus as reportStatus, r.reportDate as reportDate)
                from Report r
                left join r.reporter u
                left join Post p on r.targetType = 'POST' and r.targetNum = p.postNum
                left join Comment c on r.targetType = 'COMMENT' and r.targetNum = c.commentNum
                """ + where(params) + " order by r.reportDate desc", status(params))
                .setFirstResult((Integer) params.get("offset")).setMaxResults((Integer) params.get("limit"))
                .getResultList();
    }

    @Override
    public int selectReportCount(Map<String, Object> params) {
        return count("select count(r) from Report r " + where(params), status(params));
    }

    private String where(Map<String, Object> params) {
        return status(params).length == 0 ? "" : "where r.reportStatus = :status";
    }

    private Object[] status(Map<String, Object> params) {
        String status = (String) params.get("status");
        return status == null || status.isEmpty() ? new Object[0] : new Object[] { "status", status };
    }

    @Override
    public boolean isAdmin(Long userNum) {
        return count("select count(u) from User u where u.userNum = :userNum and u.userType = 'ADMIN'",
                "userNum", userNum) > 0;
    }

    @Override
    public AdminReportDTO selectReportDetail(Long reportNum) {
        return one(AdminReportDTO.class, """
                select new com.provit.dto.admin.AdminReportDTO(
                    r.reportNum as reportNum, r.reporter.userNum as reporterNum, r.targetType as targetType,
                    r.targetNum as targetNum, r.reportReason as reportReason, r.reportStatus as reportStatus)
                from Report r where r.reportNum = :reportNum
                """, "reportNum", reportNum);
    }

    @Override
    @Transactional
    public int updateReportStatus(Map<String, Object> params) {
        return execute("update Report r set r.reportStatus = :status where r.reportNum = :reportNum",
                "status", params.get("status"), "reportNum", params.get("reportNum"));
    }

    /** 게시글 내용을 안내 문구로 덮어쓰고 첨부 파일을 제거한다. */
    @Override
    @Transactional
    public int blindPost(Long postNum) {
        return execute("""
                update Post p
                set p.postTitle = '관리자에 의해 블라인드 처리된 게시물입니다.',
                    p.postContent = '신고 누적으로 인하여 관리자에 의해 삭제(블라인드) 조치되었습니다.',
                    p.postFile = null
                where p.postNum = :postNum
                """, "postNum", postNum);
    }

    @Override
    @Transactional
    public int blindComment(Long commentNum) {
        return execute("""
                update Comment c set c.commentContent = '관리자에 의해 블라인드 처리된 댓글입니다.', c.isDeleted = 1
                where c.commentNum = :commentNum
                """, "commentNum", commentNum);
    }

    @Override
    public String getTargetUserEmail(String targetType, Long targetNum) {
        String jpql = switch (targetType) {
            case "POST" -> "select u.userEmail from Post p join p.user u where p.postNum = :targetNum";
            case "COMMENT" -> "select u.userEmail from Comment c join c.user u where c.commentNum = :targetNum";
            default -> throw new IllegalStateException("지원하지 않는 신고 대상입니다: " + targetType);
        };
        return one(String.class, jpql, "targetNum", targetNum);
    }
}
