package com.provit.dao;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

import org.assertj.core.api.SoftAssertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import com.provit.dao.admin.AdminReportDAO;
import com.provit.dao.admin.AdminUserDAO;
import com.provit.dao.auth.RefreshTokenDAO;
import com.provit.dao.auth.UserDAO;
import com.provit.dao.community.CommentDAO;
import com.provit.dao.community.PostDAO;
import com.provit.dao.community.ReportDAO;
import com.provit.dao.document.DocumentDAO;
import com.provit.dao.document.DocumentReviewDAO;
import com.provit.dao.document.MainResumeDAO;
import com.provit.dao.interview.InterviewDAO;
import com.provit.dao.recruitment.RecruitmentDAO;
import com.provit.dao.study.StudyDAO;
import com.provit.dto.auth.RefreshTokenDTO;
import com.provit.dto.auth.UserDTO;
import com.provit.dto.community.CommentDTO;
import com.provit.dto.community.PostDTO;
import com.provit.dto.community.PostSearchDTO;
import com.provit.dto.community.ReportDTO;
import com.provit.dto.document.CareerDTO;
import com.provit.dto.document.CertificationDTO;
import com.provit.dto.document.CoverLetterDTO;
import com.provit.dto.document.DocumentReviewDTO;
import com.provit.dto.document.DocumentReviewResultDTO.Consistency;
import com.provit.dto.document.DocumentReviewResultDTO.Document;
import com.provit.dto.document.DocumentReviewResultDTO.Improvement;
import com.provit.dto.document.DocumentReviewResultDTO.Source;
import com.provit.dto.document.DocumentReviewResultDTO.Strength;
import com.provit.dto.document.EducationDTO;
import com.provit.dto.document.PortfolioDTO;
import com.provit.dto.document.ResumeDTO;
import com.provit.dto.interview.InterviewHistoryDTO;
import com.provit.dto.interview.InterviewResultDTO;
import com.provit.dto.recruitment.RecruitmentDTO;
import com.provit.dto.recruitment.RecruitmentSearchDTO;
import com.provit.dto.study.StudyDTO;
import com.provit.service.recruitment.RecruitmentService;

/**
 * 모든 DAO 메서드를 같은 순서로 호출한 결과를 dao-contract.txt와 비교한다.
 * 기준 파일은 MyBatis 구현으로 생성했으며, -Dprovit.contract.write=true 로 다시 만들 수 있다.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:dao-contract;MODE=Oracle;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1")
@ActiveProfiles("local")
class DaoContractTest {

    private static final Path EXPECTED = Path.of("src/test/resources/dao-contract.txt");
    private static final long DAY = 86_400_000L;

    @TempDir static Path files;
    @MockitoBean RecruitmentService recruitmentService;
    @Autowired UserDAO users;
    @Autowired RefreshTokenDAO tokens;
    @Autowired AdminUserDAO adminUsers;
    @Autowired AdminReportDAO adminReports;
    @Autowired PostDAO posts;
    @Autowired CommentDAO comments;
    @Autowired ReportDAO reports;
    @Autowired StudyDAO studies;
    @Autowired RecruitmentDAO recruitments;
    @Autowired InterviewDAO interviews;
    @Autowired DocumentDAO documents;
    @Autowired DocumentReviewDAO reviews;
    @Autowired MainResumeDAO mainResumes;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactionManager;

    private final ObjectMapper json = JsonMapper.builder().disable(MapperFeature.USE_ANNOTATIONS).build();
    private final List<String> log = new ArrayList<>();

    @DynamicPropertySource
    static void uploadPaths(DynamicPropertyRegistry registry) {
        registry.add("file.upload.base-dir", () -> files.resolve("public").toString().replace('\\', '/'));
        registry.add("portfolio.upload.path", () -> files.resolve("private").toString().replace('\\', '/'));
    }

    @Test
    void everyDaoMethodKeepsItsBehavior() throws Exception {
        users();
        documents();
        mainResume();
        community();
        reports();
        studies();
        recruitment();
        interview();
        reviews();
        withdrawalAndCascade();

        if (Boolean.getBoolean("provit.contract.write")) {
            Files.write(EXPECTED, log, StandardCharsets.UTF_8);
        }
        List<String> expected = Files.readAllLines(EXPECTED, StandardCharsets.UTF_8);
        var softly = new SoftAssertions();
        for (int i = 0; i < Math.min(expected.size(), log.size()); i++) {
            softly.assertThat(log.get(i)).isEqualTo(expected.get(i));
        }
        softly.assertAll();
        assertThat(log).hasSameSizeAs(expected);
    }

    private void users() {
        for (String name : List.of("alice", "bob", "carol", "admin")) {
            var user = UserDTO.builder().userName(name).userNickname(name + "Nick").userEmail(name + "@example.invalid")
                    .userPw("pw-" + name).build();
            if (name.equals("alice")) {
                user.setUserBirthDate(at("2000-02-03 13:14:15"));
                user.setOccupationCode("2");
                user.setJobCode("84");
            }
            if (name.equals("admin")) user.setUserType("ADMIN");
            record("insertUser " + name, () -> users.insertUser(user));
            record("generated", () -> user.getUserNum());
        }
        record("byEmail", () -> users.selectByEmail("alice@example.invalid"));
        record("byEmail none", () -> users.selectByEmail("none"));
        record("byNickname", () -> users.selectByNickname("bobNick"));
        record("byNum admin", () -> users.selectByUserNum(5L));
        record("byNum none", () -> users.selectByUserNum(999L));
        record("countByEmail", () -> List.of(users.countByEmail("bob@example.invalid"), users.countByEmail("none")));
        record("countByNickname", () -> List.of(users.countByNickname("bobNick"), users.countByNickname("none")));
        record("duplicate email", () -> users.insertUser(UserDTO.builder().userName("x").userNickname("x")
                .userEmail("bob@example.invalid").userPw("x").build()));
        record("duplicate nickname", () -> users.insertUser(UserDTO.builder().userName("x").userNickname("bobNick")
                .userEmail("x@example.invalid").userPw("x").build()));
        record("missing name", () -> users.insertUser(UserDTO.builder().userNickname("y").userEmail("y@example.invalid")
                .userPw("x").build()));
        record("update nickname", () -> users.updateMyProfile(UserDTO.builder().userNum(3L).userNickname("bob2").build()));
        record("after nickname", () -> users.selectByUserNum(3L));
        record("update pw", () -> users.updateMyProfile(UserDTO.builder().userNum(3L).userPw("pw2").build()));
        record("update pw by email", () -> users.updatePasswordByEmail(
                UserDTO.builder().userEmail("carol@example.invalid").userPw("pw3").build()));
        record("update pw none", () -> users.updatePasswordByEmail(UserDTO.builder().userEmail("none").userPw("z").build()));
        record("token version", () -> users.incrementTokenVersion(3L));
        record("after updates", () -> List.of(users.selectByUserNum(3L), users.selectByUserNum(4L)));
        record("token version none", () -> users.incrementTokenVersion(999L));

        record("token insert", () -> tokens.insert(new RefreshTokenDTO("t-1", 2L, at("2099-01-02 03:04:05"))));
        record("token expired", () -> tokens.insert(new RefreshTokenDTO("t-2", 2L, at("2001-01-02 03:04:05"))));
        record("token duplicate", () -> tokens.insert(new RefreshTokenDTO("t-1", 2L, at("2099-01-02 03:04:05"))));
        record("token bad user", () -> tokens.insert(new RefreshTokenDTO("t-3", 999L, at("2099-01-02 03:04:05"))));
        record("token select", () -> tokens.selectByTokenId("t-1"));
        record("token none", () -> tokens.selectByTokenId("none"));
        record("token delete expired", () -> tokens.deleteExpired());
        record("token expired gone", () -> tokens.selectByTokenId("t-2"));
        record("token delete", () -> List.of(tokens.deleteByTokenId("t-1"), tokens.deleteByTokenId("t-1")));

        for (int days : new int[] { 7, 9999, 0 }) {
            record("block " + days, () -> {
                adminUsers.updateBlockedDate(map("userNum", 3L, "blockDays", days));
                Date blocked = users.selectByUserNum(3L).getBlockedDate();
                return blocked == null ? null
                        : days == 9999 ? blocked.getTime() : Math.round((blocked.getTime() - System.currentTimeMillis()) / (double) DAY);
            });
            for (String status : List.of("BLOCKED", "ACTIVE")) {
                record(status, () -> adminUsers.selectUserCount(map("status", status)));
            }
        }
        adminUsers.updateBlockedDate(map("userNum", 3L, "blockDays", 9999));
        record("admin list", () -> adminUsers.selectUserList(map("offset", 0, "limit", 10)));
        record("admin page", () -> adminUsers.selectUserList(map("offset", 1, "limit", 2)));
        for (String keyword : List.of("ali", "Nick", "example", "%", "")) {
            record("admin keyword " + keyword, () -> List.of(
                    adminUsers.selectUserList(map("offset", 0, "limit", 10, "keyword", keyword, "status", "ACTIVE")),
                    adminUsers.selectUserList(map("offset", 0, "limit", 10, "keyword", keyword, "status", "BLOCKED")),
                    adminUsers.selectUserCount(map("keyword", keyword))));
        }
        adminUsers.updateBlockedDate(map("userNum", 3L, "blockDays", 0));
        record("isAdmin", () -> List.of(adminReports.isAdmin(5L), adminReports.isAdmin(2L), adminReports.isAdmin(999L)));
    }

    private void documents() {
        record("resumeJob", () -> documents.selectResumeJob("2", "84"));
        record("resumeJob mismatch", () -> documents.selectResumeJob("1", "84"));
        for (int i = 1; i <= 3; i++) {
            var resume = new ResumeDTO();
            resume.setUserNum(i == 3 ? 3 : 2);
            resume.setResumeTitle("이력서" + i);
            resume.setHighestLevel("대학교");
            if (i == 1) {
                resume.setOccupationCode("2");
                resume.setJobCode("84");
                resume.setMotivation("가".repeat(5000));
                resume.setDesiredLocation("서울");
                resume.setDesiredWorkType("정규직");
            }
            record("insertResume", () -> documents.insertResume(resume));
            record("resumeNum", () -> resume.getResumeNum());
        }
        record("resume bad user", () -> {
            var resume = new ResumeDTO();
            resume.setUserNum(999);
            resume.setHighestLevel("대학교");
            return documents.insertResume(resume);
        });
        jdbc.update("UPDATE T_RESUME SET CREATED_AT = DATE '2024-01-02', UPDATED_AT = DATE '2024-03-01' WHERE RESUME_NUM = 1");
        jdbc.update("UPDATE T_RESUME SET CREATED_AT = DATE '2024-01-03', UPDATED_AT = DATE '2024-02-01' WHERE RESUME_NUM = 2");
        record("resume", () -> documents.selectResume(2, 1));
        record("resume no job", () -> documents.selectResume(2, 2));
        record("resume other user", () -> documents.selectResume(3, 1));
        record("resume summaries", () -> documents.selectResumeSummaryList(2));
        record("resume options", () -> interviews.selectResumeListByUserNum(2));
        record("interview resume", () -> interviews.selectResumeByResumeNumAndUserNum(1, 2));

        for (int i = 1; i <= 3; i++) {
            var education = new EducationDTO();
            education.setResumeNum(1);
            education.setSchoolName("학교" + i);
            education.setEducationStatus("졸업");
            var career = new CareerDTO();
            career.setResumeNum(1);
            career.setCompanyName("회사" + i);
            var certification = new CertificationDTO();
            certification.setResumeNum(1);
            certification.setCertName("자격" + i);
            if (i < 3) {
                education.setAdmissionDate(at("201" + i + "-03-02 10:20:30"));
                education.setGraduationDate(at("201" + (i + 4) + "-02-03 00:00:00"));
                education.setMajor("전공");
                career.setJoinDate(at("202" + i + "-03-02 10:20:30"));
                career.setResignDate(at("202" + i + "-09-02 00:00:00"));
                career.setMainDuty("업무");
                certification.setIssueDate(at("202" + i + "-03-02 23:59:59"));
                certification.setCertGrade("1급");
            }
            record("education", () -> documents.insertEducation(education) + ":" + education.getEduNum());
            record("career", () -> documents.insertCareer(career) + ":" + career.getCareerNum());
            record("certification", () -> documents.insertCertification(certification) + ":" + certification.getCertNum());
        }
        record("educations", () -> documents.selectEducationList(1));
        record("careers", () -> documents.selectCareerList(1));
        record("certifications", () -> documents.selectCertificationList(1));
        record("interview lists", () -> List.of(interviews.selectEducationListByResumeNum(1),
                interviews.selectCareerListByResumeNum(1), interviews.selectCertificationListByResumeNum(1),
                interviews.selectCareerListByResumeNum(2)));
        record("updateResume", () -> {
            var resume = documents.selectResume(2, 1);
            resume.setResumeTitle("수정");
            resume.setJobCode(null);
            resume.setMotivation(null);
            return documents.updateResume(resume);
        });
        record("updated resume", () -> documents.selectResume(2, 1));
        record("updateResume other", () -> {
            var resume = documents.selectResume(2, 1);
            resume.setUserNum(3);
            return documents.updateResume(resume);
        });
        record("delete children", () -> List.of(documents.deleteEducationList(1), documents.deleteCareerList(1),
                documents.deleteCertificationList(1), documents.deleteCareerList(1)));

        for (int i = 1; i <= 2; i++) {
            var letter = new CoverLetterDTO();
            letter.setUserNum(2);
            letter.setCoverLetterTitle("자소서" + i);
            letter.setGrowthProcess(i == 1 ? "성장" : null);
            letter.setPersonalityStrengthsWeaknesses("성격");
            letter.setProblemSolvingExperience("문제");
            letter.setPostJoiningAspiration("포부");
            record("insertCoverLetter", () -> documents.insertCoverLetter(letter) + ":" + letter.getLetterNum());
        }
        jdbc.update("UPDATE T_COVER_LETTER SET CREATED_AT = DATE '2024-01-02', UPDATED_AT = DATE '2024-03-01' WHERE LETTER_NUM = 1");
        jdbc.update("UPDATE T_COVER_LETTER SET CREATED_AT = DATE '2024-01-03', UPDATED_AT = DATE '2024-02-01' WHERE LETTER_NUM = 2");
        record("letter", () -> documents.selectCoverLetter(2, 1));
        record("letter other", () -> documents.selectCoverLetter(3, 1));
        record("letter lists", () -> List.of(documents.selectCoverLetterSummaryList(2),
                interviews.selectCoverLetterListByUserNum(2), interviews.selectCoverLetterByLetterNumAndUserNum(2, 2)));
        record("updateLetter", () -> {
            var letter = documents.selectCoverLetter(2, 1);
            letter.setCoverLetterTitle("수정 자소서");
            letter.setGrowthProcess(null);
            return documents.updateCoverLetter(letter);
        });
        record("updated letter", () -> documents.selectCoverLetter(2, 1));
        record("deleteLetter", () -> List.of(documents.deleteCoverLetter(3, 1), documents.deleteCoverLetter(2, 1)));

        for (int i = 1; i <= 2; i++) {
            var portfolio = new PortfolioDTO();
            portfolio.setPortfolioNum(documents.selectNextPortfolioNum());
            portfolio.setUserNum(2);
            portfolio.setPortfolioTitle("포폴" + i);
            portfolio.setFileUrl("/private/" + i);
            portfolio.setOriginalFileName("원본.pdf");
            portfolio.setSavedFileName(i + ".pdf");
            record("insertPortfolio", () -> documents.insertPortfolio(portfolio) + ":" + portfolio.getPortfolioNum());
            record("duplicate portfolio", () -> documents.insertPortfolio(portfolio));
        }
        jdbc.update("UPDATE T_PORTFOLIO SET CREATED_AT = DATE '2024-01-02', UPDATED_AT = DATE '2024-03-01' WHERE PORTFOLIO_NUM = 1");
        jdbc.update("UPDATE T_PORTFOLIO SET CREATED_AT = DATE '2024-01-03', UPDATED_AT = DATE '2024-02-01' WHERE PORTFOLIO_NUM = 2");
        record("portfolio", () -> documents.selectPortfolio(2, 1));
        record("portfolio other", () -> documents.selectPortfolio(3, 1));
        record("portfolio by num", () -> documents.selectPortfolioByPortfolioNum(2));
        record("portfolio lists", () -> List.of(documents.selectPortfolioSummaryList(2),
                interviews.selectPortfolioListByUserNum(2), interviews.selectPortfolioByPortfolioNumAndUserNum(1, 2)));
        record("deletePortfolio", () -> List.of(documents.deletePortfolio(3, 1), documents.deletePortfolio(2, 1)));
    }

    private void mainResume() {
        record("main none", () -> mainResumes.selectMainResumeJobInfo(2));
        record("main set", () -> mainResumes.updateMainResume(2, 1));
        record("main info", () -> mainResumes.selectMainResumeJobInfo(2));
        record("main other's resume", () -> mainResumes.updateMainResume(2, 3));
        record("main missing resume", () -> mainResumes.updateMainResume(2, 999));
        record("main clear", () -> List.of(mainResumes.clearMainResume(2), mainResumes.clearMainResume(999)));
        record("main cleared", () -> mainResumes.selectMainResumeJobInfo(2));
        record("main set again", () -> mainResumes.updateMainResume(2, 1));
        record("deleteResume", () -> List.of(documents.deleteResume(3, 1), documents.deleteResume(2, 1)));
        record("main reset by delete", () -> mainResumes.selectMainResumeJobInfo(2));
    }

    private void community() {
        for (int i = 1; i <= 5; i++) {
            var post = new PostDTO();
            post.setCategoryNum(i % 2 + 1);
            post.setUserNum(i == 5 ? 3L : 2L);
            post.setPostTitle("제목 " + i + (i == 2 ? " Spring" : ""));
            post.setPostContent("본문 " + i + (i == 3 ? " Spring 100%" : ""));
            post.setPostFile(i == 1 ? "/uploads/a.png" : null);
            record("insertPost", () -> posts.insertPost(post) + ":" + post.getPostNum());
        }
        record("post bad category", () -> {
            var post = new PostDTO();
            post.setCategoryNum(99);
            post.setUserNum(2L);
            post.setPostTitle("x");
            return posts.insertPost(post);
        });
        record("post no category", () -> {
            var post = new PostDTO();
            post.setUserNum(2L);
            post.setPostTitle("x");
            return posts.insertPost(post);
        });
        record("view", () -> List.of(posts.updateViewCount(1L), posts.updateViewCount(1L), posts.updateViewCount(999L)));
        record("like none", () -> posts.checkPostLike(map("postNum", 2L, "userNum", 3L)));
        record("like", () -> posts.insertPostLike(map("postNum", 2L, "userNum", 3L)));
        record("like duplicate", () -> posts.insertPostLike(map("postNum", 2L, "userNum", 3L)));
        record("like count", () -> posts.updatePostLikeCount(map("postNum", 2L, "amount", 1)));
        record("like check", () -> posts.checkPostLike(map("postNum", 2L, "userNum", 3L)));
        record("relike in one transaction", () -> new TransactionTemplate(transactionManager).execute(status -> {
            int first = posts.deletePostLike(map("postNum", 2L, "userNum", 3L));
            int second = posts.insertPostLike(map("postNum", 2L, "userNum", 3L));
            int third = posts.deletePostLike(map("postNum", 2L, "userNum", 3L));
            int fourth = posts.insertPostLike(map("postNum", 2L, "userNum", 3L));
            return List.of(first, second, third, fourth, posts.checkPostLike(map("postNum", 2L, "userNum", 3L)));
        }));
        for (int i = 1; i <= 3; i++) {
            var comment = new CommentDTO();
            comment.setPostNum(1L);
            comment.setUserNum(i == 2 ? 3L : 2L);
            comment.setCommentContent("댓글 " + i);
            comment.setParentCommentNum(i == 3 ? 1L : null);
            record("insertComment", () -> comments.insertComment(comment) + ":" + comment.getCommentNum());
        }
        record("comments", () -> comments.selectCommentList(1L));
        record("comment detail", () -> List.of(comments.selectCommentDetail(3L)));
        record("comment none", () -> comments.selectCommentDetail(999L));
        jdbc.update("UPDATE T_COMMENT SET COMMENT_DATE = TIMESTAMP '2024-05-06 07:08:09' WHERE COMMENT_NUM = 1");
        record("my comments", () -> comments.selectMyCommentList(2L));
        record("updateComment", () -> {
            var comment = new CommentDTO();
            comment.setCommentNum(1L);
            comment.setUserNum(2L);
            comment.setCommentContent("수정 댓글");
            int own = comments.updateComment(comment);
            comment.setUserNum(3L);
            return List.of(own, comments.updateComment(comment));
        });
        record("deleteComment", () -> List.of(
                comments.deleteComment(map("commentNum", 2L, "userNum", 2L, "userType", "USER")),
                comments.deleteComment(map("commentNum", 2L, "userNum", 5L, "userType", "ADMIN")),
                comments.deleteComment(map("commentNum", 2L, "userNum", 3L, "userType", "USER")),
                comments.deleteComment(map("commentNum", 3L, "userNum", 2L, "userType", "USER"))));
        record("comments after", () -> comments.selectCommentList(1L));
        record("my comments after", () -> comments.selectMyCommentList(2L));

        record("post detail", () -> posts.selectPostDetail(1L));
        record("post none", () -> posts.selectPostDetail(999L));
        record("posts", () -> page(search(null, null, null, null)));
        record("posts category", () -> page(search(2, null, null, null)));
        record("posts author", () -> page(search(null, null, null, 3L)));
        for (String type : new String[] { "TITLE", "CONTENT", "WRITER", "ALL", null }) {
            for (String keyword : List.of("Spring", "bob2", "제목 1", "spring", "")) {
                record("posts " + type + " " + keyword, () -> page(search(null, type, keyword, null)));
            }
        }
        record("posts page 2", () -> {
            var search = search(null, null, null, null);
            search.setPage(2);
            search.setPageSize(2);
            return posts.selectPostList(search);
        });
        record("popular", () -> posts.selectPopularPosts(3));
        record("updatePost", () -> {
            var post = posts.selectPostDetail(1L);
            post.setPostTitle("수정 제목");
            post.setCategoryNum(3);
            post.setPostFile(null);
            int own = posts.updatePost(post);
            post.setUserNum(3L);
            return List.of(own, posts.updatePost(post), posts.selectPostDetail(1L));
        });
        record("read update read in one transaction", () -> new TransactionTemplate(transactionManager).execute(status -> {
            int before = posts.selectPostDetail(4L).getViewCount();
            posts.updateViewCount(4L);
            return List.of(before, posts.selectPostDetail(4L).getViewCount());
        }));
        record("deletePost", () -> List.of(
                posts.deletePost(map("postNum", 3L, "userNum", 3L, "userType", "USER")),
                posts.deletePost(map("postNum", 3L, "userNum", 5L, "userType", "ADMIN")),
                posts.deletePost(map("postNum", 5L, "userNum", 3L, "userType", "USER"))));
    }

    private void reports() throws Exception {
        for (Object[] target : new Object[][] { { "POST", 1L }, { "COMMENT", 1L }, { "POST", 999L } }) {
            var report = new ReportDTO();
            report.setReporterNum(3L);
            report.setTargetType((String) target[0]);
            report.setTargetNum((Long) target[1]);
            report.setReportReason("스팸");
            record("duplicate before", () -> reports.checkDuplicateReport(report));
            reports.insertReport(report);
            record("duplicate after", () -> reports.checkDuplicateReport(report));
        }
        for (int i = 1; i <= 3; i++) {
            jdbc.update("UPDATE T_REPORT SET REPORT_DATE = ? WHERE REPORT_NUM = ?",
                    Timestamp.valueOf("2024-01-0" + i + " 01:02:03"), i);
        }
        for (String status : new String[] { null, "", "PENDING", "RESOLVED" }) {
            record("reports " + status, () -> List.of(
                    adminReports.selectReportList(map("offset", 0, "limit", 10, "status", status)),
                    adminReports.selectReportCount(map("status", status))));
        }
        record("reports page", () -> adminReports.selectReportList(map("offset", 1, "limit", 1)));
        record("report detail", () -> adminReports.selectReportDetail(2L));
        record("report none", () -> adminReports.selectReportDetail(999L));
        record("report status", () -> List.of(adminReports.updateReportStatus(map("reportNum", 1L, "status", "RESOLVED")),
                adminReports.updateReportStatus(map("reportNum", 999L, "status", "RESOLVED"))));
        record("target email", () -> List.of(adminReports.getTargetUserEmail("POST", 1L),
                adminReports.getTargetUserEmail("COMMENT", 2L)));
        record("target email none", () -> adminReports.getTargetUserEmail("POST", 999L));
        record("blind", () -> List.of(adminReports.blindPost(1L), adminReports.blindComment(1L), adminReports.blindPost(999L)));
        record("blind post", () -> posts.selectPostDetail(1L));
        record("blind search", () -> page(search(null, "TITLE", "관리자", null)));
        record("blind comment", () -> comments.selectCommentDetail(1L));
        record("reports blind", () -> adminReports.selectReportList(map("offset", 0, "limit", 10)));
    }

    private void studies() {
        for (int i = 1; i <= 2; i++) {
            var study = new StudyDTO();
            study.setUserNum(i == 1 ? 2L : 3L);
            study.setStudyName("스터디" + i);
            study.setStudyExplain(i == 1 ? "설명" : null);
            study.setMaxMembers(3);
            record("insertStudy", () -> studies.insertStudy(study) + ":" + study.getStudyNum());
        }
        record("study too small", () -> {
            var study = new StudyDTO();
            study.setUserNum(2L);
            study.setStudyName("x");
            study.setMaxMembers(1);
            return studies.insertStudy(study);
        });
        record("join", () -> studies.insertStudyMember(map("studyNum", 1L, "userNum", 2L)));
        record("join 2", () -> studies.insertStudyMember(map("studyNum", 1L, "userNum", 3L)));
        record("join duplicate", () -> studies.insertStudyMember(map("studyNum", 1L, "userNum", 3L)));
        record("member check", () -> List.of(studies.checkStudyMember(map("studyNum", 1L, "userNum", 3L)),
                studies.checkStudyMember(map("studyNum", 2L, "userNum", 3L))));
        record("members", () -> studies.selectStudyMembers(1L).stream().sorted().toList());
        record("study list guest", () -> studies.selectStudyList(null));
        record("study list user", () -> studies.selectStudyList(3L));
        record("study detail", () -> studies.selectStudyDetail(1L));
        record("study none", () -> studies.selectStudyDetail(999L));
        record("study lock", () -> new TransactionTemplate(transactionManager).execute(status -> {
            var study = studies.selectStudyDetailForUpdate(1L);
            return List.of(study.getStudyNum(), study.getUserNum(), study.getStudyName(), study.getStudyExplain(),
                    study.getMaxMembers(), study.getMemberCount(), studies.selectStudyDetailForUpdate(999L) == null);
        }));
        record("updateStudy", () -> {
            var study = studies.selectStudyDetail(1L);
            study.setStudyName("수정 스터디");
            study.setMaxMembers(5);
            int own = studies.updateStudy(study);
            study.setUserNum(3L);
            return List.of(own, studies.updateStudy(study), studies.selectStudyDetail(1L));
        });
        record("leave", () -> List.of(studies.deleteStudyMember(map("studyNum", 1L, "userNum", 3L)),
                studies.deleteStudyMember(map("studyNum", 1L, "userNum", 3L))));
        record("deleteStudy", () -> List.of(
                studies.deleteStudy(map("studyNum", 2L, "userNum", 2L, "userType", "USER")),
                studies.deleteStudy(map("studyNum", 2L, "userNum", 5L, "userType", "ADMIN")),
                studies.deleteStudy(map("studyNum", 1L, "userNum", 2L, "userType", "USER")),
                studies.checkStudyMember(map("studyNum", 1L, "userNum", 2L))));
    }

    private void recruitment() {
        record("occupations", () -> recruitments.selectOccupationList());
        record("jobs", () -> recruitments.selectJobListByOccupation("2"));
        String[][] rows = {
                { "a", "Acme", "Java 백엔드/서버개발 채용", "서울 강남구", "백엔드/서버개발", "신입", "2099-05-01 23:59:59", "마감일" },
                { "b", "Beta", "디자이너", "부산", "디자인", "경력", null, "채용시" },
                { "c", "Gamma", "React 개발", "서울", null, null, null, "상시채용" },
                { "d", "Delta", "지난 공고", "대전", "백엔드", "신입", "2020-01-01 00:00:00", "마감일" },
                { "e", "Eps", "오래된 상시", null, "영업", "신입", null, null },
                { "f", "Fox", "가까운 마감", "서울", "java", "경력", "2098-05-01 23:59:59", null } };
        for (String[] row : rows) {
            record("merge " + row[0], () -> recruitments.mergeRecruitment(recruitment(row)));
        }
        record("merge update", () -> {
            var updated = recruitment(rows[2]);
            updated.setCompanyName("Gamma2");
            updated.setLocationName(null);
            return recruitments.mergeRecruitment(updated);
        });
        record("merge invalid", () -> recruitments.mergeRecruitment(
                recruitment(new String[] { "z", null, "제목", null, null, null, null, null })));
        for (int i = 0; i < rows.length; i++) {
            jdbc.update("UPDATE T_RECRUITMENT SET CREATED_AT = ? WHERE SARAMIN_JOB_ID = ?",
                    Timestamp.valueOf(rows[i][0].equals("e") ? "2020-01-01 00:00:00" : "2099-01-0" + (i / 2 + 1) + " 00:00:00"),
                    rows[i][0]);
        }
        List<Long> ids = jdbc.queryForList("SELECT RECRUITMENT_NUM FROM T_RECRUITMENT ORDER BY SARAMIN_JOB_ID", Long.class);
        record("scrap", () -> List.of(recruitments.insertJobScrap(ids.get(0), 2), recruitments.insertJobScrap(ids.get(3), 2)));
        record("scrap duplicate", () -> recruitments.insertJobScrap(ids.get(0), 2));
        record("scrap bad", () -> recruitments.insertJobScrap(99999, 2));
        record("scrap check", () -> List.of(recruitments.checkJobScrap(ids.get(0), 2), recruitments.checkJobScrap(ids.get(1), 2)));

        List<RecruitmentSearchDTO> searches = new ArrayList<>();
        for (String sort : new String[] { "LATEST", "CLOSING_SOON", null }) {
            searches.add(RecruitmentSearchDTO.builder().sortBy(sort).page(1).size(10).userNum(2L).build());
        }
        searches.add(RecruitmentSearchDTO.builder().page(2).size(2).build());
        searches.add(RecruitmentSearchDTO.builder().page(1).size(10).userNum(2L).scrapOnly(true).build());
        searches.add(RecruitmentSearchDTO.builder().page(1).size(10).scrapOnly(true).build());
        searches.add(RecruitmentSearchDTO.builder().page(1).size(10).occupationCode("2").build());
        searches.add(RecruitmentSearchDTO.builder().page(1).size(10).keyword("JAVA").build());
        searches.add(RecruitmentSearchDTO.builder().page(1).size(10).keyword("gamma").location("서울").build());
        searches.add(RecruitmentSearchDTO.builder().page(1).size(10).location("서울").experienceLevel("신입").build());
        searches.add(RecruitmentSearchDTO.builder().page(1).size(10).keyword("").location("").experienceLevel("")
                .occupationCode("").build());
        int number = 0;
        for (var search : searches) {
            record("recruitments " + number++, () -> List.of(recruitments.selectRecruitmentList(search),
                    recruitments.selectRecruitmentCount(search)));
        }
        record("keyword guest", () -> recruitments.selectRecruitmentsByKeyword("JAVA", null, 6));
        record("keyword user", () -> recruitments.selectRecruitmentsByKeyword("백엔드", 2L, 1));
        record("hot guest", () -> recruitments.selectHotRecruitments(null, 3));
        record("hot user", () -> recruitments.selectHotRecruitments(2L, 10));
        record("deactivate", () -> List.of(recruitments.deactivateExpiredRecruitments(), recruitments.deactivateExpiredRecruitments()));
        record("active after", () -> recruitments.selectHotRecruitments(2L, 10).stream().map(RecruitmentDTO::getSaraminJobId).toList());
        record("purge keeps scrapped", () -> recruitments.purgeOldUnscrappedRecruitments());
        record("left", () -> jdbc.queryForList("SELECT SARAMIN_JOB_ID FROM T_RECRUITMENT ORDER BY 1", String.class));
        record("unscrap", () -> List.of(recruitments.deleteJobScrap(ids.get(0), 2), recruitments.deleteJobScrap(ids.get(0), 2)));
        record("preference", () -> recruitments.selectUserJobPreference(2));
        record("preference empty", () -> recruitments.selectUserJobPreference(3));
        record("preference none", () -> recruitments.selectUserJobPreference(999));
        record("interview preference", () -> interviews.selectUserJobPreferenceByUserNum(2));
        record("interview preference none", () -> interviews.selectUserJobPreferenceByUserNum(999));
    }

    private void interview() {
        for (int i = 1; i <= 3; i++) {
            int number = interviews.selectNextHistoryNum();
            var history = new InterviewHistoryDTO();
            history.setHistoryNum(number);
            history.setUserNum(2);
            history.setQuestion1("질문1");
            history.setAnswer1("답".repeat(1000));
            history.setQuestion5("질문5");
            history.setInterviewDate(i == 3 ? null : at("2024-01-0" + i + " 11:12:13"));
            record("insertHistory", () -> interviews.insertInterviewHistory(history) + ":" + number);
            var result = new InterviewResultDTO();
            result.setHistoryNum(number);
            result.setUserNum(2);
            result.setDocumentConsistencyScore(80.25);
            result.setExpertiseScore(70);
            result.setProblemSolvingScore(60.5);
            result.setLogicScore(100);
            result.setCommunicationScore(0);
            result.setTotalScore(62.15);
            result.setStrengths("강점");
            result.setWeaknesses("약점");
            result.setComparison(i == 1 ? null : "비교");
            result.setImprovements("개선");
            result.setInterviewDate(history.getInterviewDate());
            record("insertResult", () -> interviews.insertInterviewResult(result));
            record("duplicate result", () -> interviews.insertInterviewResult(result));
        }
        record("history", () -> interviews.selectInterviewHistory(1, 2));
        record("history other", () -> interviews.selectInterviewHistory(1, 3));
        record("result", () -> interviews.selectInterviewResult(1, 2));
        record("result other", () -> interviews.selectInterviewResult(1, 3));
        record("results", () -> interviews.selectInterviewResultListByUserNum(2));
        record("latest", () -> interviews.selectLatestInterviewResultByUserNum(2));
        record("latest none", () -> interviews.selectLatestInterviewResultByUserNum(3));
        record("too long", () -> {
            var history = new InterviewHistoryDTO();
            history.setHistoryNum(50);
            history.setUserNum(2);
            history.setQuestion1("질".repeat(121));
            return interviews.insertInterviewHistory(history);
        });
    }

    private void reviews() {
        for (int i = 1; i <= 2; i++) {
            var review = new DocumentReviewDTO();
            review.setUserNum(2);
            review.setRequestId("request-" + i);
            review.setRequestHash("hash");
            review.setReviewTitle("첨삭" + i);
            review.setReviewMode("comprehensive");
            review.setInstructions(i == 1 ? "지시" : null);
            review.setModelName("model");
            review.setPromptVersion("p1");
            review.setResponseVersion(3);
            record("insertReview", () -> reviews.insertReview(review) + ":" + review.getReviewNum());
            record("duplicate review", () -> reviews.insertReview(review));
        }
        String[] types = { "portfolio", "cover-letter", "resume" };
        List<Document> stored = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            var document = new Document();
            document.setReviewNum(1L);
            document.setDocumentType(types[i]);
            document.setSourceDocumentNum(i + 1);
            document.setDocumentTitle("문서" + i);
            document.setSourceUpdatedAt(i == 0 ? null : at("2024-01-01 10:11:12"));
            document.setSourceSnapshotJson("{\"text\":\"" + "가".repeat(40_000) + "\"}");
            document.setOriginalFileName(i == 0 ? "a.pdf" : null);
            document.setPdfSnapshot(i == 0 ? new byte[100_000] : null);
            record("insertDocument", () -> reviews.insertDocument(document) + ":" + document.getReviewDocumentNum());
            stored.add(document);
        }
        record("stored snapshot", () -> jdbc.queryForList("SELECT LENGTH(SOURCE_SNAPSHOT_JSON) S, LENGTH(PDF_SNAPSHOT) P"
                + " FROM T_REVIEW_DOCUMENT ORDER BY REVIEW_DOCUMENT_NUM").toString());
        record("bad snapshot", () -> {
            var document = new Document();
            document.setReviewNum(1L);
            document.setDocumentType("resume");
            document.setSourceDocumentNum(1);
            document.setDocumentTitle("x");
            document.setSourceSnapshotJson("not json");
            return reviews.insertDocument(document);
        });
        record("lock", () -> new TransactionTemplate(transactionManager).execute(status -> {
            var values = new ArrayList<Object>();
            values.add(reviews.lockReview(2, 1));
            values.add(reviews.lockReview(3, 1));
            return values;
        }));
        record("summary", () -> {
            stored.get(0).setSummary("요약");
            return reviews.updateDocumentSummary(stored.get(0));
        });
        for (int i = 1; i <= 3; i++) {
            var strength = new Strength();
            strength.setReviewNum(1L);
            strength.setReviewDocumentNum(i == 3 ? null : (long) i);
            strength.setDisplayOrder(1);
            strength.setTitle("강점" + i);
            strength.setReason("이유");
            strength.setSourcesJson(i == 1 ? "[]" : null);
            record("insertStrength", () -> reviews.insertStrength(strength));
            var improvement = new Improvement();
            improvement.setReviewDocumentNum(4L - i);
            improvement.setDisplayOrder(1);
            improvement.setSection("섹션");
            improvement.setTitle("개선" + i);
            improvement.setIssue("문제");
            improvement.setOriginal("원문");
            improvement.setSuggestion("제안");
            improvement.setReason("이유");
            record("insertImprovement", () -> reviews.insertImprovement(improvement));
        }
        for (int i = 2; i >= 1; i--) {
            var consistency = new Consistency();
            consistency.setReviewNum(1L);
            consistency.setDisplayOrder(i);
            consistency.setType("mismatch");
            consistency.setTitle("불일치" + i);
            consistency.setRecommendation("권고");
            record("insertConsistency", () -> reviews.insertConsistency(consistency) + ":" + consistency.getConsistencyNum());
            for (int j = 2; j >= 1; j--) {
                var source = new Source();
                source.setReviewNum(1L);
                source.setConsistencyNum(consistency.getConsistencyNum());
                source.setReviewDocumentNum((long) j);
                source.setDisplayOrder(j);
                source.setSection("섹션");
                source.setText("근거");
                source.setPageNumber(j == 1 ? 3 : null);
                record("insertSource", () -> reviews.insertSource(source));
            }
        }
        record("complete", () -> {
            var review = new DocumentReviewDTO();
            review.setReviewNum(1L);
            review.setUserNum(2);
            review.setSummary("전체 요약");
            review.setCareerPreparationJson("{\"a\":1}");
            return List.of(reviews.completeReview(review), reviews.completeReview(review));
        });
        record("fail", () -> {
            var review = new DocumentReviewDTO();
            review.setReviewNum(3L);
            review.setUserNum(2);
            review.setErrorMessage("실패");
            return List.of(reviews.failReview(review), reviews.failReview(review));
        });
        record("review", () -> reviews.selectReview(2, 1));
        record("review failed", () -> reviews.selectReview(2, 3));
        record("review other", () -> reviews.selectReview(3, 1));
        record("byRequest", () -> reviews.selectByRequestId(2, "request-1"));
        record("byRequest none", () -> reviews.selectByRequestId(3, "request-1"));
        record("reviews", () -> List.of(reviews.selectReviews(2, 0, 10), reviews.selectReviews(2, 1, 1), reviews.selectReviews(3, 0, 10)));
        record("review children", () -> List.of(reviews.selectDocuments(1), reviews.selectStrengths(1),
                reviews.selectImprovements(1), reviews.selectConsistencies(1), reviews.selectSources(1)));
        record("review empty children", () -> List.of(reviews.selectDocuments(2), reviews.selectSources(2)));
    }

    private void withdrawalAndCascade() {
        record("withdraw", () -> List.of(users.withdrawMyAccount(3L), users.withdrawMyAccount(3L)));
        record("withdrawn", () -> users.selectByUserNum(3L));
        record("withdrawn nickname", () -> users.countByNickname("bob2"));
        record("withdrawn nickname lookup", () -> users.selectByNickname("bob2"));
        record("withdrawn update", () -> users.updateMyProfile(UserDTO.builder().userNum(3L).userNickname("zz").build()));
        record("withdrawn main resume", () -> mainResumes.updateMainResume(3, 3));
        record("withdrawn preference", () -> recruitments.selectUserJobPreference(3));
        record("nickname reuse", () -> users.insertUser(UserDTO.builder().userName("dave").userNickname("bob2")
                .userEmail("dave@example.invalid").userPw("x").build()));
    }

    private Object page(PostSearchDTO search) {
        return List.of(posts.selectPostList(search), posts.countPosts(search));
    }

    private PostSearchDTO search(Integer category, String type, String keyword, Long author) {
        var search = new PostSearchDTO();
        search.setCategoryNum(category);
        search.setSearchType(type);
        search.setKeyword(keyword);
        search.setAuthorUserNum(author);
        return search;
    }

    private RecruitmentDTO recruitment(String[] row) {
        return RecruitmentDTO.builder().saraminJobId(row[0]).companyName(row[1]).title(row[2]).locationName(row[3])
                .jobName(row[4]).experienceLevel(row[5]).expirationDate(row[6] == null ? null : at(row[6])).closeType(row[7])
                .jobUrl("https://example.invalid/" + row[0]).build();
    }

    private static Map<String, Object> map(Object... pairs) {
        var map = new HashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) map.put((String) pairs[i], pairs[i + 1]);
        return map;
    }

    private static Date at(String time) {
        return new Date(Timestamp.valueOf(time).getTime());
    }

    private void record(String name, Callable<Object> call) {
        String value;
        try {
            value = normalize(json.valueToTree(call.call())).toString();
        } catch (DataIntegrityViolationException exception) {
            value = "!" + exception.getClass().getSimpleName();
        } catch (Exception exception) {
            throw new AssertionError(name, exception);
        }
        log.add(name + " = " + value.replaceAll("(.)\\1{99,}", "$1<repeated>"));
    }

    /** 실행 시각에 따라 달라지는 값만 {@code <now>}로 바꾼다. */
    private JsonNode normalize(JsonNode node) {
        if (node instanceof ObjectNode object) {
            object.fieldNames().forEachRemaining(name -> object.set(name, normalize(object.get(name))));
        } else if (node instanceof ArrayNode array) {
            for (int i = 0; i < array.size(); i++) array.set(i, normalize(array.get(i)));
        } else if (node.isLong() && isNow(node.longValue())) {
            return TextNode.valueOf("<now>");
        } else if (node.isTextual() && node.textValue().matches("\\d{4}-\\d\\d-\\d\\d \\d\\d:\\d\\d:\\d\\d")) {
            try {
                if (isNow(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").parse(node.textValue()).getTime())) {
                    return TextNode.valueOf("<now>");
                }
            } catch (java.text.ParseException exception) {
                throw new AssertionError(exception);
            }
        }
        return node;
    }

    private static boolean isNow(long time) {
        return Math.abs(time - System.currentTimeMillis()) < DAY / 24;
    }
}
