package com.provit.dao.interview.impl;

import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;

import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.provit.dao.JpaDaoSupport;
import com.provit.dao.document.DocumentDAO;
import com.provit.dao.interview.InterviewDAO;
import com.provit.dto.document.CareerDTO;
import com.provit.dto.document.CertificationDTO;
import com.provit.dto.document.CoverLetterDTO;
import com.provit.dto.document.EducationDTO;
import com.provit.dto.document.PortfolioDTO;
import com.provit.dto.document.ResumeDTO;
import com.provit.dto.interview.InterviewDocumentOptionDTO;
import com.provit.dto.interview.InterviewHistoryDTO;
import com.provit.dto.interview.InterviewResultDTO;
import com.provit.dto.user.UserJobPreferenceDTO;
import com.provit.entity.InterviewHistory;
import com.provit.entity.InterviewResult;

import jakarta.persistence.EntityManager;

@Repository
public class InterviewDAOImpl extends JpaDaoSupport implements InterviewDAO {

    private static final String SELECT_RESULT = """
            select new com.provit.dto.interview.InterviewResultDTO(
                r.historyNum as historyNum, r.userNum as userNum,
                r.documentConsistencyScore as documentConsistencyScore, r.expertiseScore as expertiseScore,
                r.problemSolvingScore as problemSolvingScore, r.logicScore as logicScore,
                r.communicationScore as communicationScore, r.totalScore as totalScore,
                r.strengths as strengths, r.weaknesses as weaknesses, r.comparison as comparison,
                r.improvements as improvements, r.interviewDate as interviewDate)
            from InterviewResult r where r.userNum = :userNum
            """;
    private static final String LATEST_FIRST = " order by r.interviewDate desc, r.historyNum desc";

    private final DocumentDAO documentDAO;

    public InterviewDAOImpl(EntityManager em, DocumentDAO documentDAO) {
        super(em);
        this.documentDAO = documentDAO;
    }

    @Override
    public List<InterviewDocumentOptionDTO> selectPortfolioListByUserNum(int userNum) {
        return list(InterviewDocumentOptionDTO.class, """
                select new com.provit.dto.interview.InterviewDocumentOptionDTO(
                    p.portfolioNum as documentNum, p.portfolioTitle as documentTitle)
                from Portfolio p where p.userNum = :userNum order by p.updatedAt desc, p.portfolioNum desc
                """, "userNum", userNum);
    }

    @Override
    public PortfolioDTO selectPortfolioByPortfolioNumAndUserNum(int portfolioNum, int userNum) {
        return documentDAO.selectPortfolio(userNum, portfolioNum);
    }

    @Override
    public List<InterviewDocumentOptionDTO> selectCoverLetterListByUserNum(int userNum) {
        return list(InterviewDocumentOptionDTO.class, """
                select new com.provit.dto.interview.InterviewDocumentOptionDTO(
                    c.letterNum as documentNum, c.coverLetterTitle as documentTitle)
                from CoverLetter c where c.userNum = :userNum order by c.updatedAt desc, c.letterNum desc
                """, "userNum", userNum);
    }

    @Override
    public CoverLetterDTO selectCoverLetterByLetterNumAndUserNum(int letterNum, int userNum) {
        return documentDAO.selectCoverLetter(userNum, letterNum);
    }

    @Override
    public List<InterviewDocumentOptionDTO> selectResumeListByUserNum(int userNum) {
        return list(InterviewDocumentOptionDTO.class, """
                select new com.provit.dto.interview.InterviewDocumentOptionDTO(
                    cast(r.resumeNum as Integer) as documentNum, r.resumeTitle as documentTitle)
                from Resume r where r.userNum = :userNum order by r.updatedAt desc, r.resumeNum desc
                """, "userNum", (long) userNum);
    }

    @Override
    public ResumeDTO selectResumeByResumeNumAndUserNum(int resumeNum, int userNum) {
        return documentDAO.selectResume(userNum, resumeNum);
    }

    @Override
    public List<EducationDTO> selectEducationListByResumeNum(int resumeNum) {
        return documentDAO.selectEducationList(resumeNum);
    }

    @Override
    public List<CareerDTO> selectCareerListByResumeNum(int resumeNum) {
        return documentDAO.selectCareerList(resumeNum);
    }

    @Override
    public List<CertificationDTO> selectCertificationListByResumeNum(int resumeNum) {
        return documentDAO.selectCertificationList(resumeNum);
    }

    @Override
    public UserJobPreferenceDTO selectUserJobPreferenceByUserNum(int userNum) {
        return one(UserJobPreferenceDTO.class, """
                select new com.provit.dto.user.UserJobPreferenceDTO(
                    cast(u.userNum as Integer) as userNum, u.occupation.occupationCode as occupationCode,
                    o.occupationName as occupationName, u.job.jobCode as jobCode, j.jobName as jobName)
                from User u left join u.occupation o left join u.job j
                where u.userNum = :userNum and u.userIsDeleted = 0
                """, "userNum", (long) userNum);
    }

    @Override
    public int selectNextHistoryNum() {
        return nextValue("SEQ_T_INTERVIEW_HISTORY");
    }

    @Override
    @Transactional
    public int insertInterviewHistory(InterviewHistoryDTO dto) {
        var history = new InterviewHistory();
        BeanUtils.copyProperties(dto, history);
        history.setInterviewDate(startOfDay(dto.getInterviewDate()));
        return insert(history);
    }

    @Override
    @Transactional
    public int insertInterviewResult(InterviewResultDTO dto) {
        var result = new InterviewResult();
        BeanUtils.copyProperties(dto, result);
        result.setInterviewDate(startOfDay(dto.getInterviewDate()));
        return insert(result);
    }

    /** 날짜를 직접 지정하면 시각은 버린다. 지정하지 않으면 DB의 현재 시각(DEFAULT)이 저장된다. */
    private Date startOfDay(Date date) {
        return date == null ? null
                : Date.from(date.toInstant().atZone(ZoneId.systemDefault()).truncatedTo(ChronoUnit.DAYS).toInstant());
    }

    @Override
    public List<InterviewResultDTO> selectInterviewResultListByUserNum(int userNum) {
        return list(InterviewResultDTO.class, SELECT_RESULT + LATEST_FIRST, "userNum", userNum);
    }

    @Override
    public InterviewHistoryDTO selectInterviewHistory(int historyNum, int userNum) {
        return one(InterviewHistoryDTO.class, """
                select new com.provit.dto.interview.InterviewHistoryDTO(
                    h.historyNum as historyNum, h.userNum as userNum,
                    h.question1 as question1, h.answer1 as answer1, h.question2 as question2, h.answer2 as answer2,
                    h.question3 as question3, h.answer3 as answer3, h.question4 as question4, h.answer4 as answer4,
                    h.question5 as question5, h.answer5 as answer5, h.interviewDate as interviewDate)
                from InterviewHistory h where h.historyNum = :historyNum and h.userNum = :userNum
                """, "historyNum", historyNum, "userNum", userNum);
    }

    @Override
    public InterviewResultDTO selectInterviewResult(int historyNum, int userNum) {
        return one(InterviewResultDTO.class, SELECT_RESULT + " and r.historyNum = :historyNum",
                "userNum", userNum, "historyNum", historyNum);
    }

    @Override
    public InterviewResultDTO selectLatestInterviewResultByUserNum(int userNum) {
        var latest = query(InterviewResultDTO.class, SELECT_RESULT + LATEST_FIRST, "userNum", userNum)
                .setMaxResults(1).getResultList();
        return latest.isEmpty() ? null : latest.get(0);
    }
}
