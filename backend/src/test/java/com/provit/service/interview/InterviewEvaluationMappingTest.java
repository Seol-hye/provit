package com.provit.service.interview;

import static org.junit.Assert.*;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import org.junit.Test;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.provit.dto.interview.InterviewResultDTO;
import com.provit.dto.interview.InterviewResultResponseDTO;
import com.provit.dto.interview.LlmEvaluationResponseDTO;
import com.provit.entity.InterviewResult;

import jakarta.persistence.Column;

public class InterviewEvaluationMappingTest {
    private static final List<String> SCORE_FIELDS = List.of(
            "documentConsistencyScore", "expertiseScore", "problemSolvingScore",
            "logicScore", "communicationScore", "totalScore");
    private static final List<String> SCORE_COLUMNS = List.of(
            "DOCUMENT_CONSISTENCY_SCORE", "EXPERTISE_SCORE", "PROBLEM_SOLVING_SCORE",
            "LOGIC_SCORE", "COMMUNICATION_SCORE", "TOTAL_SCORE");

    @Test
    public void schemaAndEntityUseTheSameScoreColumns() throws Exception {
        try (var stream = getClass().getResourceAsStream("/sql_query/schema.sql")) {
            assertNotNull(stream);
            String schema = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            String table = schema.substring(schema.indexOf("CREATE TABLE T_INTERVIEW_RESULT"));
            assertEquals(SCORE_COLUMNS, scoreColumns(table.substring(0, table.indexOf(";"))));
        }
        // 열 이름을 따로 지정하지 않으면 필드 이름을 대문자 스네이크 표기로 바꾼 열에 연결된다.
        var fields = Arrays.stream(InterviewResult.class.getDeclaredFields())
                .filter(field -> field.getName().endsWith("Score")).toList();
        assertEquals(SCORE_FIELDS, fields.stream().map(field -> field.getName()).toList());
        assertTrue(fields.stream().noneMatch(field -> field.isAnnotationPresent(Column.class)));
        assertEquals(SCORE_COLUMNS, SCORE_FIELDS.stream()
                .map(name -> name.replaceAll("([A-Z])", "_$1").toUpperCase()).toList());
    }

    @Test
    public void storedResultsApiResponsesAndAiResponsesExposeExactlyTheSameScores() {
        var mapper = new ObjectMapper();
        for (Object dto : List.of(new InterviewResultDTO(), new InterviewResultResponseDTO(),
                new LlmEvaluationResponseDTO())) {
            var fields = new ArrayList<String>();
            mapper.valueToTree(dto).fieldNames().forEachRemaining(name -> {
                if (name.endsWith("Score")) fields.add(name);
            });
            assertEquals(SCORE_FIELDS, fields);
        }
    }

    private List<String> scoreColumns(String sql) {
        var columns = new ArrayList<String>();
        var matcher = Pattern.compile("\\b[A-Z_]+_SCORE\\b").matcher(sql);
        while (matcher.find()) columns.add(matcher.group());
        return columns;
    }
}
