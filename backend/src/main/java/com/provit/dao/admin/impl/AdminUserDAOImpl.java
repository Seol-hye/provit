package com.provit.dao.admin.impl;

import java.sql.Timestamp;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.provit.dao.JpaDaoSupport;
import com.provit.dao.admin.AdminUserDAO;
import com.provit.dto.admin.AdminUserDTO;

import jakarta.persistence.EntityManager;

@Repository
public class AdminUserDAOImpl extends JpaDaoSupport implements AdminUserDAO {

    /** 화면에서 '영구 정지'를 뜻하는 값 */
    private static final int PERMANENT = 9999;

    public AdminUserDAOImpl(EntityManager em) {
        super(em);
    }

    @Override
    public List<AdminUserDTO> selectUserList(Map<String, Object> params) {
        return query(AdminUserDTO.class, """
                select new com.provit.dto.admin.AdminUserDTO(
                    u.userNum as userNum, u.userEmail as userEmail, u.userName as userName,
                    u.userNickname as userNickname, u.userType as userType,
                    u.userRegisterDate as userRegisterDate, u.userIsDeleted as userIsDeleted,
                    u.blockedDate as blockedDate)
                from User u
                """ + where(params) + " order by u.userNum desc", keyword(params))
                .setFirstResult((Integer) params.get("offset")).setMaxResults((Integer) params.get("limit"))
                .getResultList();
    }

    @Override
    public int selectUserCount(Map<String, Object> params) {
        return count("select count(u) from User u " + where(params), keyword(params));
    }

    private String where(Map<String, Object> params) {
        String where = "where u.userType <> 'ADMIN'";
        if (keyword(params).length > 0) {
            where += " and (u.userEmail like :keyword or u.userNickname like :keyword)";
        }
        if ("BLOCKED".equals(params.get("status"))) {
            where += " and u.blockedDate > local datetime";
        } else if ("ACTIVE".equals(params.get("status"))) {
            where += " and (u.blockedDate is null or u.blockedDate <= local datetime)";
        }
        return where;
    }

    private Object[] keyword(Map<String, Object> params) {
        String keyword = (String) params.get("keyword");
        return keyword == null || keyword.isEmpty() ? new Object[0] : new Object[] { "keyword", "%" + keyword + "%" };
    }

    /** blockDays: 0이면 정지 해제, 9999이면 영구 정지, 그 외에는 지금부터 해당 일수만큼 정지한다. */
    @Override
    @Transactional
    public void updateBlockedDate(Map<String, Object> params) {
        int blockDays = (Integer) params.get("blockDays");
        if (blockDays < 0 || blockDays > PERMANENT) {
            throw new IllegalArgumentException("정지 기간이 올바르지 않습니다.");
        }
        Object userNum = params.get("userNum");
        if (blockDays == 0) {
            execute("update User u set u.blockedDate = null where u.userNum = :userNum", "userNum", userNum);
        } else if (blockDays == PERMANENT) {
            execute("update User u set u.blockedDate = :until where u.userNum = :userNum",
                    "until", Timestamp.valueOf("2099-12-31 00:00:00"), "userNum", userNum);
        } else {
            execute("update User u set u.blockedDate = local datetime + " + blockDays + " day where u.userNum = :userNum",
                    "userNum", userNum);
        }
    }
}
