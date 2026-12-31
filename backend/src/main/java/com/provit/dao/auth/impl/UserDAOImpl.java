package com.provit.dao.auth.impl;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.provit.dao.JpaDaoSupport;
import com.provit.dao.auth.UserDAO;
import com.provit.dto.auth.UserDTO;
import com.provit.entity.Job;
import com.provit.entity.Occupation;
import com.provit.entity.User;

import jakarta.persistence.EntityManager;

/**
 * 회원 데이터 접근 구현체 (T_USER 테이블)
 */
@Repository
public class UserDAOImpl extends JpaDaoSupport implements UserDAO {

    private static final String SELECT_USER = """
            select new com.provit.dto.auth.UserDTO(
                u.userNum as userNum, u.userName as userName, u.userNickname as userNickname,
                u.userBirthDate as userBirthDate, u.userEmail as userEmail, u.userPw as userPw,
                u.userRegisterDate as userRegisterDate, u.userType as userType,
                u.occupation.occupationCode as occupationCode, u.job.jobCode as jobCode,
                u.userIsDeleted as userIsDeleted, u.userTokenVersion as userTokenVersion,
                u.blockedDate as blockedDate)
            from User u
            """;

    public UserDAOImpl(EntityManager em) {
        super(em);
    }

    @Override
    public UserDTO selectByEmail(String userEmail) {
        return one(UserDTO.class, SELECT_USER + "where u.userEmail = :userEmail", "userEmail", userEmail);
    }

    @Override
    public UserDTO selectByNickname(String userNickname) {
        return one(UserDTO.class, SELECT_USER + "where u.userNickname = :userNickname and u.userIsDeleted = 0",
                "userNickname", userNickname);
    }

    @Override
    public UserDTO selectByUserNum(Long userNum) {
        return one(UserDTO.class, SELECT_USER + "where u.userNum = :userNum", "userNum", userNum);
    }

    @Override
    public int countByEmail(String userEmail) {
        return count("select count(u) from User u where u.userEmail = :userEmail", "userEmail", userEmail);
    }

    @Override
    public int countByNickname(String userNickname) {
        return count("select count(u) from User u where u.userNickname = :userNickname and u.userIsDeleted = 0",
                "userNickname", userNickname);
    }

    /** 가입일과 토큰 버전처럼 지정하지 않은 값은 테이블의 DEFAULT를 사용한다. */
    @Override
    @Transactional
    public int insertUser(UserDTO userDTO) {
        User user = new User();
        user.setUserName(userDTO.getUserName());
        user.setUserNickname(userDTO.getUserNickname());
        user.setUserBirthDate(userDTO.getUserBirthDate());
        user.setUserEmail(userDTO.getUserEmail());
        user.setUserPw(userDTO.getUserPw());
        user.setUserType(userDTO.getUserType() == null ? "USER" : userDTO.getUserType());
        user.setOccupation(ref(Occupation.class, userDTO.getOccupationCode()));
        user.setJob(ref(Job.class, userDTO.getJobCode()));
        user.setUserIsDeleted(0);
        int rows = insert(user);
        userDTO.setUserNum(user.getUserNum());
        return rows;
    }

    /** null인 항목은 기존 값을 유지한다. */
    @Override
    @Transactional
    public int updateMyProfile(UserDTO userDTO) {
        return execute("""
                update User u
                set u.userNickname = coalesce(:userNickname, u.userNickname), u.userPw = coalesce(:userPw, u.userPw)
                where u.userNum = :userNum and u.userIsDeleted = 0
                """, "userNickname", userDTO.getUserNickname(), "userPw", userDTO.getUserPw(),
                "userNum", userDTO.getUserNum());
    }

    @Override
    @Transactional
    public int updatePasswordByEmail(UserDTO userDTO) {
        return execute("update User u set u.userPw = :userPw where u.userEmail = :userEmail and u.userIsDeleted = 0",
                "userPw", userDTO.getUserPw(), "userEmail", userDTO.getUserEmail());
    }

    /** 비밀번호 변경 후 기존 JWT를 무효화하기 위해 토큰 버전을 올린다. */
    @Override
    @Transactional
    public int incrementTokenVersion(Long userNum) {
        return execute("""
                update User u set u.userTokenVersion = u.userTokenVersion + 1
                where u.userNum = :userNum and u.userIsDeleted = 0
                """, "userNum", userNum);
    }

    /** 회원 데이터는 유지한 채 탈퇴 상태로만 변경한다. */
    @Override
    @Transactional
    public int withdrawMyAccount(Long userNum) {
        return execute("""
                update User u set u.userIsDeleted = 1, u.userTokenVersion = u.userTokenVersion + 1
                where u.userNum = :userNum and u.userIsDeleted = 0
                """, "userNum", userNum);
    }
}
