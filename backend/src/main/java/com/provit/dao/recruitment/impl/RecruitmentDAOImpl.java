package com.provit.dao.recruitment.impl;

import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.provit.dao.JpaDaoSupport;
import com.provit.dao.recruitment.RecruitmentDAO;
import com.provit.dto.recruitment.JobDTO;
import com.provit.dto.recruitment.OccupationDTO;
import com.provit.dto.recruitment.RecruitmentDTO;
import com.provit.dto.recruitment.RecruitmentSearchDTO;
import com.provit.dto.user.UserJobPreferenceDTO;
import com.provit.entity.JobScrap;
import com.provit.entity.Recruitment;

import jakarta.persistence.EntityManager;

@Repository
public class RecruitmentDAOImpl extends JpaDaoSupport implements RecruitmentDAO {

    /** userNum이 null(비로그인)이면 isScrapped는 항상 false이다. */
    private static final String SELECT_RECRUITMENT = """
            select new com.provit.dto.recruitment.RecruitmentDTO(
                r.recruitmentNum as recruitmentNum, r.saraminJobId as saraminJobId, r.companyName as companyName,
                r.title as title, r.jobUrl as jobUrl, r.locationName as locationName, r.jobName as jobName,
                r.experienceLevel as experienceLevel, r.expirationDate as expirationDate, r.closeType as closeType,
                r.isActive as isActive, r.createdAt as createdAt,
                case when exists (select 1 from JobScrap s
                                  where s.recruitmentNum = r.recruitmentNum and s.userNum = :userNum)
                     then true else false end as isScrapped)
            from Recruitment r
            """;
    private static final String LATEST = " order by r.createdAt desc, r.recruitmentNum desc";
    /** 마감일이 남은 공고(빠른 순) → 채용시 마감 → 상시채용 → 종료된 공고 순서 */
    private static final String CLOSING_SOON = """
             order by
                case when r.expirationDate is not null and r.expirationDate >= truncate(local datetime, day) then 1
                     when r.closeType like '%채용시%' then 2
                     when r.closeType like '%상시%'
                          or (r.expirationDate is null and (r.closeType is null or r.closeType not like '%마감%')) then 3
                     else 4 end,
                case when r.expirationDate >= truncate(local datetime, day) then r.expirationDate
                     else null end asc nulls last,
                r.createdAt desc, r.recruitmentNum desc
            """;

    public RecruitmentDAOImpl(EntityManager em) {
        super(em);
    }

    @Override
    public List<OccupationDTO> selectOccupationList() {
        return list(OccupationDTO.class, """
                select new com.provit.dto.recruitment.OccupationDTO(
                    o.occupationCode as occupationCode, o.occupationName as occupationName)
                from Occupation o order by cast(o.occupationCode as Integer)
                """);
    }

    @Override
    public List<JobDTO> selectJobListByOccupation(String occupationCode) {
        return list(JobDTO.class, """
                select new com.provit.dto.recruitment.JobDTO(
                    j.jobCode as jobCode, j.occupation.occupationCode as occupationCode, j.jobName as jobName)
                from Job j where j.occupation.occupationCode = :occupationCode order by j.jobName
                """, "occupationCode", occupationCode);
    }

    /** 사람인 공고 번호가 이미 있으면 변경 감지로 수정하고, 없으면 새로 저장한다. */
    @Override
    @Transactional
    public int mergeRecruitment(RecruitmentDTO dto) {
        Recruitment recruitment = one(Recruitment.class, "select r from Recruitment r where r.saraminJobId = :saraminJobId",
                "saraminJobId", dto.getSaraminJobId());
        if (recruitment == null) {
            recruitment = new Recruitment();
        }
        BeanUtils.copyProperties(dto, recruitment, "recruitmentNum", "createdAt", "isActive");
        recruitment.setIsActive(dto.getIsActive() == null ? 1 : dto.getIsActive());
        return insert(recruitment);
    }

    @Override
    public List<RecruitmentDTO> selectRecruitmentList(RecruitmentSearchDTO search) {
        List<Object> params = new ArrayList<>();
        String where = where(search, params);
        if (!where.contains(":userNum")) {
            params.add("userNum");
            params.add(search.getUserNum());
        }
        String order = "CLOSING_SOON".equals(search.getSortBy()) ? CLOSING_SOON : LATEST;
        return query(RecruitmentDTO.class, SELECT_RECRUITMENT + where + order, params.toArray())
                .setFirstResult(search.getOffset()).setMaxResults(search.getSize()).getResultList();
    }

    @Override
    public long selectRecruitmentCount(RecruitmentSearchDTO search) {
        List<Object> params = new ArrayList<>();
        String where = where(search, params);
        return count("select count(r) from Recruitment r " + where, params.toArray());
    }

    private String where(RecruitmentSearchDTO search, List<Object> params) {
        String where;
        if (Boolean.TRUE.equals(search.getScrapOnly()) && search.getUserNum() != null) {
            where = "where exists (select 1 from JobScrap k"
                    + " where k.recruitmentNum = r.recruitmentNum and k.userNum = :userNum)";
            params.addAll(List.of("userNum", search.getUserNum()));
        } else {
            where = "where r.isActive = 1";
        }
        if (hasText(search.getOccupationCode())) {
            where += """
                     and exists (select 1 from Job j where j.occupation.occupationCode = :occupationCode
                        and (lower(r.jobName) like concat('%', lower(j.jobName), '%')
                             or lower(r.title) like concat('%', lower(j.jobName), '%')))
                    """;
            params.addAll(List.of("occupationCode", search.getOccupationCode()));
        }
        if (hasText(search.getKeyword())) {
            where += " and (lower(r.title) like lower(:keyword) or lower(r.companyName) like lower(:keyword)"
                    + " or lower(r.jobName) like lower(:keyword))";
            params.addAll(List.of("keyword", contains(search.getKeyword())));
        }
        if (hasText(search.getLocation())) {
            where += " and r.locationName like :location";
            params.addAll(List.of("location", contains(search.getLocation())));
        }
        if (hasText(search.getExperienceLevel())) {
            where += " and r.experienceLevel like :experienceLevel";
            params.addAll(List.of("experienceLevel", contains(search.getExperienceLevel())));
        }
        return where;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isEmpty();
    }

    private static String contains(String value) {
        return "%" + value + "%";
    }

    /** 마감일이 지났거나, 마감일 없이 60일이 지난 공고를 비활성화한다. */
    @Override
    @Transactional
    public int deactivateExpiredRecruitments() {
        return execute("""
                update Recruitment r set r.isActive = 0
                where r.isActive = 1
                  and ((r.expirationDate is not null and r.expirationDate < local datetime)
                       or (r.expirationDate is null and r.createdAt < local datetime - 60 day))
                """);
    }

    /** 마감 후 180일이 지났고 아무도 스크랩하지 않은 공고를 삭제한다. */
    @Override
    @Transactional
    public int purgeOldUnscrappedRecruitments() {
        return execute("""
                delete from Recruitment r
                where r.isActive = 0
                  and ((r.expirationDate is not null and r.expirationDate < local datetime - 180 day)
                       or (r.expirationDate is null and r.createdAt < local datetime - 180 day))
                  and not exists (select 1 from JobScrap s where s.recruitmentNum = r.recruitmentNum)
                """);
    }

    @Override
    @Transactional
    public int insertJobScrap(long recruitmentNum, long userNum) {
        JobScrap scrap = new JobScrap();
        scrap.setRecruitmentNum(recruitmentNum);
        scrap.setUserNum(userNum);
        return insert(scrap);
    }

    @Override
    @Transactional
    public int deleteJobScrap(long recruitmentNum, long userNum) {
        return execute("delete from JobScrap s where s.recruitmentNum = :recruitmentNum and s.userNum = :userNum",
                "recruitmentNum", recruitmentNum, "userNum", userNum);
    }

    @Override
    public int checkJobScrap(long recruitmentNum, long userNum) {
        return count("select count(*) from JobScrap s where s.recruitmentNum = :recruitmentNum and s.userNum = :userNum",
                "recruitmentNum", recruitmentNum, "userNum", userNum);
    }

    @Override
    public UserJobPreferenceDTO selectUserJobPreference(long userNum) {
        return one(UserJobPreferenceDTO.class, """
                select new com.provit.dto.user.UserJobPreferenceDTO(
                    cast(u.userNum as Integer) as userNum, u.userNickname as userNickname,
                    u.job.jobCode as jobCode, j.jobName as jobName,
                    u.occupation.occupationCode as occupationCode, o.occupationName as occupationName)
                from User u left join u.job j left join u.occupation o
                where u.userNum = :userNum and u.userIsDeleted = 0
                """, "userNum", userNum);
    }

    @Override
    public List<RecruitmentDTO> selectRecruitmentsByKeyword(String keyword, Long userNum, int limit) {
        return query(RecruitmentDTO.class, SELECT_RECRUITMENT + """
                where r.isActive = 1
                  and (lower(r.jobName) like lower(:keyword) or lower(r.title) like lower(:keyword))
                order by r.recruitmentNum desc
                """, "keyword", contains(keyword), "userNum", userNum).setMaxResults(limit).getResultList();
    }

    @Override
    public List<RecruitmentDTO> selectHotRecruitments(Long userNum, int limit) {
        return query(RecruitmentDTO.class, SELECT_RECRUITMENT + "where r.isActive = 1 order by r.recruitmentNum desc",
                "userNum", userNum).setMaxResults(limit).getResultList();
    }
}
