package com.provit.dao.study.impl;

import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.provit.dao.JpaDaoSupport;
import com.provit.dao.study.StudyDAO;
import com.provit.dto.study.StudyDTO;
import com.provit.entity.Study;
import com.provit.entity.StudyMember;
import com.provit.entity.User;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@Repository
public class StudyDAOImpl extends JpaDaoSupport implements StudyDAO {

    private static final String STUDY_COLUMNS = """
            select new com.provit.dto.study.StudyDTO(
                s.studyNum as studyNum, u.userNum as userNum, u.userNickname as userNickname,
                s.studyName as studyName, s.studyExplain as studyExplain, s.maxMembers as maxMembers,
                format(s.studyCreateDate as 'yyyy-MM-dd HH:mm:ss') as studyCreateDate,
                cast((select count(*) from StudyMember m where m.studyNum = s.studyNum) as Integer) as memberCount
            """;

    public StudyDAOImpl(EntityManager em) {
        super(em);
    }

    /** userNum이 있으면 참여 여부(isJoined)도 함께 조회한다. 비로그인(null)이면 항상 false이다. */
    @Override
    public List<StudyDTO> selectStudyList(Long userNum) {
        return list(StudyDTO.class, STUDY_COLUMNS + """
                , case when exists (select 1 from StudyMember j
                                    where j.studyNum = s.studyNum and j.userNum = :userNum)
                       then true else false end as isJoined)
                from Study s join s.user u order by s.studyNum desc
                """, "userNum", userNum);
    }

    @Override
    public StudyDTO selectStudyDetail(Long studyNum) {
        return one(StudyDTO.class, STUDY_COLUMNS + ") from Study s join s.user u where s.studyNum = :studyNum",
                "studyNum", studyNum);
    }

    /** 동시에 참여해도 정원을 넘지 않도록 스터디 행을 먼저 잠근 뒤 인원을 센다. */
    @Override
    @Transactional
    public StudyDTO selectStudyDetailForUpdate(Long studyNum) {
        boolean found = em.find(Study.class, studyNum, LockModeType.PESSIMISTIC_WRITE) != null;
        em.clear();
        return found ? selectStudyDetail(studyNum) : null;
    }

    @Override
    @Transactional
    public int insertStudy(StudyDTO dto) {
        Study study = new Study();
        study.setUser(ref(User.class, dto.getUserNum()));
        study.setStudyName(dto.getStudyName());
        study.setStudyExplain(dto.getStudyExplain());
        study.setMaxMembers(dto.getMaxMembers());
        int rows = insert(study);
        dto.setStudyNum(study.getStudyNum());
        return rows;
    }

    @Override
    @Transactional
    public int updateStudy(StudyDTO dto) {
        return execute("""
                update Study s
                set s.studyName = :studyName, s.studyExplain = :studyExplain, s.maxMembers = :maxMembers
                where s.studyNum = :studyNum and s.user.userNum = :userNum
                """, "studyName", dto.getStudyName(), "studyExplain", dto.getStudyExplain(),
                "maxMembers", dto.getMaxMembers(), "studyNum", dto.getStudyNum(), "userNum", dto.getUserNum());
    }

    /** 관리자가 아니면 방장만 삭제할 수 있다. 참여자는 DB의 ON DELETE CASCADE로 함께 삭제된다. */
    @Override
    @Transactional
    public int deleteStudy(Map<String, Object> params) {
        if ("ADMIN".equals(params.get("userType"))) {
            return execute("delete from Study s where s.studyNum = :studyNum", "studyNum", params.get("studyNum"));
        }
        return execute("delete from Study s where s.studyNum = :studyNum and s.user.userNum = :userNum",
                "studyNum", params.get("studyNum"), "userNum", params.get("userNum"));
    }

    @Override
    @Transactional
    public int insertStudyMember(Map<String, Object> params) {
        StudyMember member = new StudyMember();
        member.setStudyNum((Long) params.get("studyNum"));
        member.setUserNum((Long) params.get("userNum"));
        return insert(member);
    }

    @Override
    @Transactional
    public int deleteStudyMember(Map<String, Object> params) {
        return execute("delete from StudyMember m where m.studyNum = :studyNum and m.userNum = :userNum",
                "studyNum", params.get("studyNum"), "userNum", params.get("userNum"));
    }

    @Override
    public int checkStudyMember(Map<String, Object> params) {
        return count("select count(*) from StudyMember m where m.studyNum = :studyNum and m.userNum = :userNum",
                "studyNum", params.get("studyNum"), "userNum", params.get("userNum"));
    }

    @Override
    public List<String> selectStudyMembers(Long studyNum) {
        return list(String.class, """
                select u.userNickname from StudyMember m join User u on u.userNum = m.userNum
                where m.studyNum = :studyNum
                """, "studyNum", studyNum);
    }
}
