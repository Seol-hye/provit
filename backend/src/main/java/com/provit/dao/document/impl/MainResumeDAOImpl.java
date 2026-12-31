package com.provit.dao.document.impl;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.provit.dao.JpaDaoSupport;
import com.provit.dao.document.MainResumeDAO;
import com.provit.dto.document.MainResumeJobInfoDTO;
import com.provit.entity.Resume;

import jakarta.persistence.EntityManager;

@Repository
public class MainResumeDAOImpl extends JpaDaoSupport implements MainResumeDAO {

    public MainResumeDAOImpl(EntityManager em) {
        super(em);
    }

    /** 소유자 조건을 UPDATE에 포함해 타인의 이력서 지정과 사전 조회 사이의 변경을 방지한다. */
    @Override
    @Transactional
    public int updateMainResume(long userNum, long resumeNum) {
        return execute("""
                update User u set u.mainResume = :resume
                where u.userNum = :userNum and u.userIsDeleted = 0
                  and exists (select 1 from Resume r where r.resumeNum = :resumeNum and r.userNum = u.userNum)
                """, "resume", ref(Resume.class, resumeNum), "userNum", userNum, "resumeNum", resumeNum);
    }

    @Override
    @Transactional
    public int clearMainResume(long userNum) {
        return execute("update User u set u.mainResume = null where u.userNum = :userNum and u.userIsDeleted = 0",
                "userNum", userNum);
    }

    @Override
    public MainResumeJobInfoDTO selectMainResumeJobInfo(long userNum) {
        return one(MainResumeJobInfoDTO.class, """
                select new com.provit.dto.document.MainResumeJobInfoDTO(
                    r.resumeNum as resumeNum, r.resumeTitle as resumeTitle,
                    r.occupation.occupationCode as occupationCode, o.occupationName as occupationName,
                    r.job.jobCode as jobCode, j.jobName as jobName)
                from User u
                join u.mainResume r on r.userNum = u.userNum
                left join r.occupation o
                left join r.job j on j.occupation.occupationCode = r.occupation.occupationCode
                where u.userNum = :userNum and u.userIsDeleted = 0
                """, "userNum", userNum);
    }
}
