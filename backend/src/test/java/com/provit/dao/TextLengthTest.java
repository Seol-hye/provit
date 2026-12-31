package com.provit.dao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import com.provit.dao.interview.InterviewDAO;
import com.provit.dao.interview.impl.InterviewDAOImpl;
import com.provit.dto.interview.InterviewHistoryDTO;
import com.provit.dto.interview.InterviewResultDTO;

/** 문서 제목과 면접 내용의 글자 수 제한이 한글·영문·이모지에서 같은지 확인한다. */
class TextLengthTest {

    private static final Map<String, String> TITLES = Map.of(
            "T_RESUME", "RESUME_TITLE", "T_COVER_LETTER", "COVER_LETTER_TITLE", "T_PORTFOLIO", "PORTFOLIO_TITLE");

    private TestDatabase database;
    private InterviewDAO interviews;

    @BeforeEach
    void setUp() throws Exception {
        database = new TestDatabase();
        interviews = database.dao(InterviewDAO.class, em -> new InterviewDAOImpl(em, null));
        try (var statement = database.connection().createStatement()) {
            statement.execute("INSERT INTO T_USER (USER_NUM, USER_NAME, USER_NICKNAME, USER_EMAIL, USER_PW)"
                    + " VALUES (7, 'u', 'u', 'u@example.invalid', 'x')");
        }
    }

    @AfterEach
    void tearDown() throws Exception {
        if (database != null) database.close();
    }

    @Test
    void documentTitlesAcceptExactly200Characters() throws Exception {
        for (String table : TITLES.keySet()) {
            for (String title : List.of("가".repeat(200), "A".repeat(200), "가A1!".repeat(50), "가A😀".repeat(50))) {
                assertThat(insertTitle(table, title)).isEqualTo(title);
            }
            for (String title : List.of("가".repeat(201), "A".repeat(201))) {
                assertThatThrownBy(() -> insertTitle(table, title)).isInstanceOfSatisfying(SQLException.class,
                        exception -> assertThat(exception.getSQLState()).isEqualTo("22001"));
            }
        }
    }

    @Test
    void interviewTextsAcceptExactlyTheirLimits() throws Exception {
        for (String feedback : List.of("가".repeat(250), "A".repeat(250), "가A1!".repeat(62) + "가A", "가A😀".repeat(50))) {
            var history = history("질문".repeat(60), "가".repeat(1000));
            assertThat(interviews.insertInterviewHistory(history)).isEqualTo(1);
            assertThat(interviews.insertInterviewResult(result(history.getHistoryNum(), feedback))).isEqualTo(1);
            assertThat(interviews.selectLatestInterviewResultByUserNum(7).getStrengths()).isEqualTo(feedback);
        }
        assertThatThrownBy(() -> interviews.insertInterviewHistory(history("질".repeat(121), "답")))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> interviews.insertInterviewHistory(history("질", "답".repeat(1001))))
                .isInstanceOf(DataIntegrityViolationException.class);
        var history = history("질", "답");
        interviews.insertInterviewHistory(history);
        assertThatThrownBy(() -> interviews.insertInterviewResult(result(history.getHistoryNum(), "가".repeat(251))))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private String insertTitle(String table, String title) throws SQLException {
        String level = table.equals("T_RESUME") ? ", HIGHEST_LEVEL" : "";
        try (var statement = database.connection().prepareStatement("INSERT INTO " + table + " (USER_NUM, " + TITLES.get(table)
                + level + ") VALUES (7, ?" + (level.isEmpty() ? "" : ", '대학교'") + ") RETURNING " + TITLES.get(table))) {
            statement.setString(1, title);
            try (var rows = statement.executeQuery()) {
                rows.next();
                return rows.getString(1);
            }
        }
    }

    private InterviewHistoryDTO history(String question, String answer) {
        var history = new InterviewHistoryDTO();
        history.setHistoryNum(interviews.selectNextHistoryNum());
        history.setUserNum(7);
        history.setQuestion1(question);
        history.setAnswer1(answer);
        return history;
    }

    private InterviewResultDTO result(int historyNum, String feedback) {
        var result = new InterviewResultDTO();
        result.setHistoryNum(historyNum);
        result.setUserNum(7);
        result.setStrengths(feedback);
        result.setWeaknesses(feedback);
        result.setComparison(feedback);
        result.setImprovements(feedback);
        return result;
    }
}
