package com.provit.dao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import com.provit.dao.auth.UserDAO;
import com.provit.dao.community.PostDAO;
import com.provit.dao.document.DocumentDAO;
import com.provit.dao.document.DocumentReviewDAO;
import com.provit.dao.file.FileOwnerDAO;
import com.provit.dao.recruitment.RecruitmentDAO;
import com.provit.dto.auth.UserDTO;
import com.provit.dto.community.PostDTO;
import com.provit.dto.document.CoverLetterDTO;
import com.provit.dto.document.DocumentReviewRequestDTO;
import com.provit.dto.document.DocumentReviewResultDTO;
import com.provit.dto.document.ResumeDTO;
import com.provit.dto.study.StudyDTO;
import com.provit.scheduler.RecruitmentScheduler;
import com.provit.service.document.DocumentReviewProcessingException;
import com.provit.service.document.generator.DocumentReviewGenerator;
import com.provit.service.document.DocumentReviewService;
import com.provit.service.recruitment.RecruitmentService;
import com.provit.service.study.StudyService;

/** 트랜잭션, 행 잠금, 중복 키 처리처럼 서비스와 DB가 함께 동작해야 하는 부분을 검증한다. */
@SpringBootTest(properties = { "local.postgres.data-dir=", "local.postgres.port=0" })
@ActiveProfiles("local")
class DaoServiceTest {

    @TempDir static Path files;
    @MockitoBean RecruitmentScheduler scheduler;
    @MockitoSpyBean RecruitmentDAO recruitmentDAO;
    @Autowired RecruitmentService recruitments;
    @Autowired StudyService studies;
    @Autowired UserDAO users;
    @MockitoBean DocumentReviewGenerator generator;
    @MockitoSpyBean DocumentReviewDAO reviewDAO;
    @Autowired DocumentReviewService reviews;
    @Autowired DocumentDAO documents;
    @Autowired PostDAO posts;
    @Autowired FileOwnerDAO fileOwners;
    @Autowired JdbcTemplate jdbc;

    @DynamicPropertySource
    static void uploadPaths(DynamicPropertyRegistry registry) {
        registry.add("file.upload.base-dir", () -> files.resolve("public").toString().replace('\\', '/'));
        registry.add("portfolio.upload.path", () -> files.resolve("private").toString().replace('\\', '/'));
    }

    @Test
    void scrapTogglesAndAbsorbsConcurrentDuplicate() {
        jdbc.update("INSERT INTO T_RECRUITMENT (SARAMIN_JOB_ID, COMPANY_NAME, TITLE, JOB_URL) VALUES ('s', 'c', 't', 'u')");
        long number = jdbc.queryForObject("SELECT RECRUITMENT_NUM FROM T_RECRUITMENT", Long.class);
        long user = user("scrap");
        assertThat(recruitments.toggleJobScrap(number, user).getIsScrapped()).isTrue();
        assertThat(recruitments.toggleJobScrap(number, user).getIsScrapped()).isFalse();
        assertThat(recruitments.toggleJobScrap(number, user).getIsScrapped()).isTrue();

        // 다른 요청이 먼저 저장한 상황: 삭제는 0건이고 저장은 중복 키로 실패한다.
        doReturn(0).when(recruitmentDAO).deleteJobScrap(anyLong(), anyLong());
        assertThat(recruitments.toggleJobScrap(number, user).getIsScrapped()).isTrue();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM T_JOB_SCRAP", Integer.class)).isEqualTo(1);
        assertThatThrownBy(() -> recruitments.toggleJobScrap(99999, user)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void concurrentJoinsNeverExceedStudyCapacity() throws Exception {
        var study = new StudyDTO();
        study.setUserNum(user("owner"));
        study.setStudyName("정원 3명");
        study.setMaxMembers(3);
        long number = studies.createStudy(study);
        List<Callable<Boolean>> joins = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            long user = user("member" + i);
            joins.add(() -> {
                try {
                    studies.joinStudy(number, user);
                    return true;
                } catch (IllegalArgumentException full) {
                    return false;
                }
            });
        }
        var pool = Executors.newFixedThreadPool(8);
        try {
            int joined = 0;
            for (var result : pool.invokeAll(joins)) if (result.get()) joined++;
            assertThat(joined).isEqualTo(2);
        } finally {
            pool.shutdown();
        }
        assertThat(studies.getStudyMembers(number)).hasSize(3);
    }

    @Test
    void failedStudyCreationRollsBackEverything() {
        var study = new StudyDTO();
        study.setUserNum(99999L);
        study.setStudyName("없는 회원");
        study.setMaxMembers(3);
        assertThatThrownBy(() -> studies.createStudy(study)).isInstanceOf(RuntimeException.class);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM T_STUDY WHERE STUDY_NAME = '없는 회원'", Integer.class)).isZero();
    }

    @Test
    void profileUpdateKeepsJobCodes() {
        var user = UserDTO.builder().userName("jobs").userNickname("jobs").userEmail("jobs@example.invalid").userPw("x")
                .occupationCode("2").jobCode("84").build();
        users.insertUser(user);
        users.updateMyProfile(UserDTO.builder().userNum(user.getUserNum()).userNickname("jobs2").userPw("y").build());
        var saved = users.selectByUserNum(user.getUserNum());
        assertThat(saved.getUserNickname()).isEqualTo("jobs2");
        assertThat(saved.getUserPw()).isEqualTo("y");
        assertThat(saved.getOccupationCode()).isEqualTo("2");
        assertThat(saved.getJobCode()).isEqualTo("84");
    }

    @Test
    void reviewIsSavedOnceAndFailureIsRecorded() {
        int user = (int) user("review");
        var letter = new CoverLetterDTO();
        letter.setUserNum(user);
        letter.setCoverLetterTitle("자기소개서");
        letter.setGrowthProcess("성장 과정");
        documents.insertCoverLetter(letter);
        var resume = new ResumeDTO();
        resume.setUserNum(user);
        resume.setResumeTitle("이력서");
        resume.setHighestLevel("대학교");
        documents.insertResume(resume);

        when(generator.generate(any(), any())).thenReturn(reviewResult());
        var request = reviewRequest(resume.getResumeNum(), letter.getLetterNum());
        var saved = reviews.createReview(user, request);
        assertThat(saved.getReviewStatus()).isEqualTo("COMPLETED");
        assertThat(saved.getDocuments()).hasSize(2);
        assertThat(saved.getDocumentReviews().get("resume").getStrengths()).hasSize(1);
        assertThat(saved.getDocumentReviews().get("coverLetter").getImprovements()).hasSize(1);
        assertThat(saved.getDocumentReviews().get("portfolio")).isNull();
        assertThat(saved.getConsistencyIssues().get(0).getSources()).hasSize(1);

        // 같은 요청은 저장된 결과를 다시 사용하고 AI를 한 번만 호출한다.
        assertThat(reviews.createReview(user, request).getReviewNum()).isEqualTo(saved.getReviewNum());
        verify(generator, times(1)).generate(any(), any());

        // 첫 조회 직후 다른 요청이 먼저 저장한 상황: 중복 키를 감지하고 저장된 기록을 반환한다.
        doReturn(null).doCallRealMethod().when(reviewDAO).selectByRequestId(anyInt(), any());
        assertThat(reviews.createReview(user, request).getReviewNum()).isEqualTo(saved.getReviewNum());

        when(generator.generate(any(), any())).thenThrow(new IllegalStateException("AI 오류"));
        var failing = reviewRequest(resume.getResumeNum(), letter.getLetterNum());
        assertThatThrownBy(() -> reviews.createReview(user, failing)).isInstanceOf(DocumentReviewProcessingException.class);
        assertThat(reviews.getReviewByRequestId(user, failing.getRequestId()).getReviewStatus()).isEqualTo("FAILED");
    }

    private DocumentReviewRequestDTO reviewRequest(int resumeNum, int letterNum) {
        var request = new DocumentReviewRequestDTO();
        request.setRequestId(UUID.randomUUID().toString());
        request.setResumeNum(resumeNum);
        request.setLetterNum(letterNum);
        request.setReviewMode("comprehensive");
        return request;
    }

    private DocumentReviewResultDTO reviewResult() {
        var result = new DocumentReviewResultDTO();
        result.setSummary("요약");
        for (String key : List.of("resume", "coverLetter")) {
            var strength = new DocumentReviewResultDTO.Strength();
            strength.setTitle("강점");
            var improvement = new DocumentReviewResultDTO.Improvement();
            improvement.setSection("섹션");
            improvement.setTitle("개선점");
            improvement.setIssue("문제");
            improvement.setOriginal("원문");
            improvement.setSuggestion("제안");
            improvement.setReason("이유");
            var feedback = new DocumentReviewResultDTO.Feedback();
            feedback.setSummary("서류 요약");
            feedback.setStrengths(List.of(strength));
            feedback.setImprovements(List.of(improvement));
            result.getDocumentReviews().put(key, feedback);
        }
        var source = new DocumentReviewResultDTO.Source();
        source.setDocumentType("resume");
        source.setSection("섹션");
        source.setText("근거");
        var issue = new DocumentReviewResultDTO.Consistency();
        issue.setType("mismatch");
        issue.setTitle("불일치");
        issue.setRecommendation("권고");
        issue.setSources(List.of(source));
        result.setConsistencyIssues(List.of(issue));
        return result;
    }

    @Test
    void emptyStringsAreStoredAsNull() {
        var post = new PostDTO();
        post.setCategoryNum(1);
        post.setUserNum(user("empty"));
        post.setPostTitle("빈 내용");
        post.setPostContent("");
        posts.insertPost(post);
        assertThat(jdbc.queryForObject("SELECT POST_CONTENT IS NULL FROM T_POST WHERE POST_NUM = ?", Boolean.class,
                post.getPostNum())).isTrue();
        post.setPostTitle("");
        assertThatThrownBy(() -> posts.insertPost(post)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void fileOwnersAreFound() {
        long user = user("files");
        var post = new PostDTO();
        post.setCategoryNum(1);
        post.setUserNum(user);
        post.setPostTitle("첨부");
        posts.insertPost(post);
        assertThat(fileOwners.selectPostOwner(post.getPostNum())).isEqualTo(user);
        assertThat(fileOwners.selectPostOwner(99999)).isNull();
        assertThat(fileOwners.selectPortfolioOwner(99999)).isNull();
        assertThat(fileOwners.existsActiveUser(user)).isTrue();
        users.withdrawMyAccount(user);
        assertThat(fileOwners.existsActiveUser(user)).isFalse();
    }

    private long user(String name) {
        var user = UserDTO.builder().userName(name).userNickname(name).userEmail(name + "@example.invalid").userPw("x").build();
        users.insertUser(user);
        return user.getUserNum();
    }
}
