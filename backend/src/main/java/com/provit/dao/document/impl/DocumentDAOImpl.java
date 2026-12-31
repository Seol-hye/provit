package com.provit.dao.document.impl;

import java.util.List;

import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.provit.dao.JpaDaoSupport;
import com.provit.dao.document.DocumentDAO;
import com.provit.dto.document.CareerDTO;
import com.provit.dto.document.CertificationDTO;
import com.provit.dto.document.CoverLetterDTO;
import com.provit.dto.document.DocumentSummaryDTO;
import com.provit.dto.document.EducationDTO;
import com.provit.dto.document.PortfolioDTO;
import com.provit.dto.document.ResumeDTO;
import com.provit.entity.Career;
import com.provit.entity.Certification;
import com.provit.entity.CoverLetter;
import com.provit.entity.Education;
import com.provit.entity.Job;
import com.provit.entity.Occupation;
import com.provit.entity.Portfolio;
import com.provit.entity.Resume;

import jakarta.persistence.EntityManager;

@Repository
public class DocumentDAOImpl extends JpaDaoSupport implements DocumentDAO {

    private static final String SELECT_COVER_LETTER = """
            select new com.provit.dto.document.CoverLetterDTO(
                c.letterNum as letterNum, c.userNum as userNum, c.coverLetterTitle as coverLetterTitle,
                c.growthProcess as growthProcess, c.personalityStrengthsWeaknesses as personalityStrengthsWeaknesses,
                c.problemSolvingExperience as problemSolvingExperience,
                c.postJoiningAspiration as postJoiningAspiration,
                c.createdAt as createdAt, c.updatedAt as updatedAt)
            from CoverLetter c
            """;
    private static final String SELECT_PORTFOLIO = """
            select new com.provit.dto.document.PortfolioDTO(
                p.portfolioNum as portfolioNum, p.userNum as userNum, p.portfolioTitle as portfolioTitle,
                p.fileUrl as fileUrl, p.originalFileName as originalFileName, p.savedFileName as savedFileName,
                p.createdAt as createdAt, p.updatedAt as updatedAt)
            from Portfolio p
            """;

    public DocumentDAOImpl(EntityManager em) {
        super(em);
    }

    @Override
    @Transactional
    public int insertResume(ResumeDTO dto) {
        Resume resume = new Resume();
        resume.setUserNum((long) dto.getUserNum());
        resume.setResumeTitle(dto.getResumeTitle());
        resume.setOccupation(ref(Occupation.class, dto.getOccupationCode()));
        resume.setJob(ref(Job.class, dto.getJobCode()));
        resume.setHighestLevel(dto.getHighestLevel());
        resume.setMotivation(dto.getMotivation());
        resume.setDesiredLocation(dto.getDesiredLocation());
        resume.setDesiredWorkType(dto.getDesiredWorkType());
        int rows = insert(resume);
        dto.setResumeNum(resume.getResumeNum().intValue());
        return rows;
    }

    @Override
    public ResumeDTO selectResumeJob(String occupationCode, String jobCode) {
        return one(ResumeDTO.class, """
                select new com.provit.dto.document.ResumeDTO(
                    o.occupationCode as occupationCode, o.occupationName as occupationName,
                    j.jobCode as jobCode, j.jobName as jobName)
                from Job j join j.occupation o
                where o.occupationCode = :occupationCode and j.jobCode = :jobCode
                """, "occupationCode", occupationCode, "jobCode", jobCode);
    }

    @Override
    @Transactional
    public int insertEducation(EducationDTO dto) {
        Education education = new Education();
        BeanUtils.copyProperties(dto, education, "eduNum");
        int rows = insert(education);
        dto.setEduNum(education.getEduNum());
        return rows;
    }

    @Override
    @Transactional
    public int insertCareer(CareerDTO dto) {
        Career career = new Career();
        BeanUtils.copyProperties(dto, career, "careerNum");
        int rows = insert(career);
        dto.setCareerNum(career.getCareerNum());
        return rows;
    }

    @Override
    @Transactional
    public int insertCertification(CertificationDTO dto) {
        Certification certification = new Certification();
        BeanUtils.copyProperties(dto, certification, "certNum");
        int rows = insert(certification);
        dto.setCertNum(certification.getCertNum());
        return rows;
    }

    @Override
    public int selectNextPortfolioNum() {
        return nextValue("SEQ_T_PORTFOLIO");
    }

    @Override
    @Transactional
    public int insertPortfolio(PortfolioDTO dto) {
        Portfolio portfolio = new Portfolio();
        BeanUtils.copyProperties(dto, portfolio, "createdAt", "updatedAt");
        return insert(portfolio);
    }

    @Override
    @Transactional
    public int insertCoverLetter(CoverLetterDTO dto) {
        CoverLetter letter = new CoverLetter();
        BeanUtils.copyProperties(dto, letter, "letterNum", "createdAt", "updatedAt");
        int rows = insert(letter);
        dto.setLetterNum(letter.getLetterNum());
        return rows;
    }

    @Override
    @Transactional
    public int updateResume(ResumeDTO resume) {
        return execute("""
                update Resume r
                set r.resumeTitle = :resumeTitle, r.occupation = :occupation, r.job = :job,
                    r.highestLevel = :highestLevel, r.motivation = :motivation,
                    r.desiredLocation = :desiredLocation, r.desiredWorkType = :desiredWorkType,
                    r.updatedAt = local datetime
                where r.resumeNum = :resumeNum and r.userNum = :userNum
                """, "resumeTitle", resume.getResumeTitle(),
                "occupation", ref(Occupation.class, resume.getOccupationCode()),
                "job", ref(Job.class, resume.getJobCode()), "highestLevel", resume.getHighestLevel(),
                "motivation", resume.getMotivation(), "desiredLocation", resume.getDesiredLocation(),
                "desiredWorkType", resume.getDesiredWorkType(), "resumeNum", (long) resume.getResumeNum(),
                "userNum", (long) resume.getUserNum());
    }

    @Override
    @Transactional
    public int deleteEducationList(int resumeNum) {
        return execute("delete from Education e where e.resumeNum = :resumeNum", "resumeNum", resumeNum);
    }

    @Override
    @Transactional
    public int deleteCareerList(int resumeNum) {
        return execute("delete from Career c where c.resumeNum = :resumeNum", "resumeNum", resumeNum);
    }

    @Override
    @Transactional
    public int deleteCertificationList(int resumeNum) {
        return execute("delete from Certification c where c.resumeNum = :resumeNum", "resumeNum", resumeNum);
    }

    @Override
    @Transactional
    public int updateCoverLetter(CoverLetterDTO letter) {
        return execute("""
                update CoverLetter c
                set c.coverLetterTitle = :title, c.growthProcess = :growthProcess,
                    c.personalityStrengthsWeaknesses = :personality, c.problemSolvingExperience = :problemSolving,
                    c.postJoiningAspiration = :aspiration, c.updatedAt = local datetime
                where c.letterNum = :letterNum and c.userNum = :userNum
                """, "title", letter.getCoverLetterTitle(), "growthProcess", letter.getGrowthProcess(),
                "personality", letter.getPersonalityStrengthsWeaknesses(),
                "problemSolving", letter.getProblemSolvingExperience(),
                "aspiration", letter.getPostJoiningAspiration(), "letterNum", letter.getLetterNum(),
                "userNum", letter.getUserNum());
    }

    @Override
    @Transactional
    public int deleteResume(int userNum, int resumeNum) {
        return execute("delete from Resume r where r.resumeNum = :resumeNum and r.userNum = :userNum",
                "resumeNum", (long) resumeNum, "userNum", (long) userNum);
    }

    @Override
    @Transactional
    public int deleteCoverLetter(int userNum, int letterNum) {
        return execute("delete from CoverLetter c where c.letterNum = :letterNum and c.userNum = :userNum",
                "letterNum", letterNum, "userNum", userNum);
    }

    @Override
    @Transactional
    public int deletePortfolio(int userNum, int portfolioNum) {
        return execute("delete from Portfolio p where p.portfolioNum = :portfolioNum and p.userNum = :userNum",
                "portfolioNum", portfolioNum, "userNum", userNum);
    }

    @Override
    public ResumeDTO selectResume(int userNum, int resumeNum) {
        return one(ResumeDTO.class, """
                select new com.provit.dto.document.ResumeDTO(
                    cast(r.resumeNum as Integer) as resumeNum, cast(r.userNum as Integer) as userNum,
                    r.resumeTitle as resumeTitle, r.occupation.occupationCode as occupationCode,
                    o.occupationName as occupationName, r.job.jobCode as jobCode, j.jobName as jobName,
                    r.highestLevel as highestLevel, r.motivation as motivation,
                    r.desiredLocation as desiredLocation, r.desiredWorkType as desiredWorkType,
                    r.createdAt as createdAt, r.updatedAt as updatedAt)
                from Resume r
                left join r.occupation o
                left join r.job j on j.occupation.occupationCode = r.occupation.occupationCode
                where r.resumeNum = :resumeNum and r.userNum = :userNum
                """, "resumeNum", (long) resumeNum, "userNum", (long) userNum);
    }

    @Override
    public List<EducationDTO> selectEducationList(int resumeNum) {
        return list(EducationDTO.class, """
                select new com.provit.dto.document.EducationDTO(
                    e.eduNum as eduNum, e.resumeNum as resumeNum, e.schoolName as schoolName,
                    e.admissionDate as admissionDate, e.graduationDate as graduationDate,
                    e.major as major, e.educationStatus as educationStatus)
                from Education e where e.resumeNum = :resumeNum
                order by e.admissionDate desc nulls first, e.eduNum desc
                """, "resumeNum", resumeNum);
    }

    @Override
    public List<CareerDTO> selectCareerList(int resumeNum) {
        return list(CareerDTO.class, """
                select new com.provit.dto.document.CareerDTO(
                    c.careerNum as careerNum, c.resumeNum as resumeNum, c.companyName as companyName,
                    c.joinDate as joinDate, c.resignDate as resignDate, c.mainDuty as mainDuty)
                from Career c where c.resumeNum = :resumeNum
                order by c.joinDate desc nulls first, c.careerNum desc
                """, "resumeNum", resumeNum);
    }

    @Override
    public List<CertificationDTO> selectCertificationList(int resumeNum) {
        return list(CertificationDTO.class, """
                select new com.provit.dto.document.CertificationDTO(
                    c.certNum as certNum, c.resumeNum as resumeNum, c.certName as certName,
                    c.certGrade as certGrade, c.issueDate as issueDate)
                from Certification c where c.resumeNum = :resumeNum
                order by c.issueDate desc nulls first, c.certNum desc
                """, "resumeNum", resumeNum);
    }

    @Override
    public CoverLetterDTO selectCoverLetter(int userNum, int letterNum) {
        return one(CoverLetterDTO.class, SELECT_COVER_LETTER + "where c.letterNum = :letterNum and c.userNum = :userNum",
                "letterNum", letterNum, "userNum", userNum);
    }

    @Override
    public PortfolioDTO selectPortfolio(int userNum, int portfolioNum) {
        return one(PortfolioDTO.class, SELECT_PORTFOLIO + "where p.portfolioNum = :portfolioNum and p.userNum = :userNum",
                "portfolioNum", portfolioNum, "userNum", userNum);
    }

    @Override
    public PortfolioDTO selectPortfolioByPortfolioNum(int portfolioNum) {
        return one(PortfolioDTO.class, SELECT_PORTFOLIO + "where p.portfolioNum = :portfolioNum",
                "portfolioNum", portfolioNum);
    }

    @Override
    public List<DocumentSummaryDTO> selectResumeSummaryList(int userNum) {
        return list(DocumentSummaryDTO.class, """
                select new com.provit.dto.document.DocumentSummaryDTO(
                    cast(r.resumeNum as Integer) as documentNum, r.resumeTitle as documentTitle,
                    r.createdAt as createdAt)
                from Resume r where r.userNum = :userNum order by r.createdAt desc, r.resumeNum desc
                """, "userNum", (long) userNum);
    }

    @Override
    public List<DocumentSummaryDTO> selectCoverLetterSummaryList(int userNum) {
        return list(DocumentSummaryDTO.class, """
                select new com.provit.dto.document.DocumentSummaryDTO(
                    c.letterNum as documentNum, c.coverLetterTitle as documentTitle, c.createdAt as createdAt)
                from CoverLetter c where c.userNum = :userNum order by c.createdAt desc, c.letterNum desc
                """, "userNum", userNum);
    }

    @Override
    public List<DocumentSummaryDTO> selectPortfolioSummaryList(int userNum) {
        return list(DocumentSummaryDTO.class, """
                select new com.provit.dto.document.DocumentSummaryDTO(
                    p.portfolioNum as documentNum, p.portfolioTitle as documentTitle, p.createdAt as createdAt)
                from Portfolio p where p.userNum = :userNum order by p.createdAt desc, p.portfolioNum desc
                """, "userNum", userNum);
    }
}
