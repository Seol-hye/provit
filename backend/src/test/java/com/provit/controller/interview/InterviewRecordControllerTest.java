package com.provit.controller.interview;

import static org.junit.Assert.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Test;
import org.springframework.http.HttpStatus;

import com.provit.dto.interview.InterviewHistoryDTO;
import com.provit.dto.interview.InterviewResultDTO;
import com.provit.service.interview.InterviewService;
import com.provit.common.GlobalExceptionHandler;
import com.provit.common.auth.AuthCookieService;
import com.provit.security.SecuredMvc;
import com.provit.util.jwt.JwtProvider;
import com.provit.service.interview.InterviewMaintenanceException;

public class InterviewRecordControllerTest {
    @Test
    public void maintenanceResponseTellsTheBrowserToBlockAndDiscardProgress() {
        var response = new GlobalExceptionHandler().handleInterviewMaintenance(new InterviewMaintenanceException());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals(true, response.getBody().getData().get("maintenance"));
        assertEquals(true, response.getBody().getData().get("restartRequired"));
        assertTrue(response.getBody().getData().get("message").toString().contains("23:55~00:00"));
    }

    @Test
    public void anonymousRequestsAreRejectedBeforeAccessingRecords() throws Exception {
        InterviewService unusedService = fakeService((name, args) -> { throw new AssertionError("인증 전에 기록을 조회했습니다."); });
        var mvc = SecuredMvc.of(new InterviewController(unusedService), new JwtProvider(null), new AuthCookieService());
        for (var request : List.of(get("/api/interview/results"), get("/api/interview/17/record"),
                get("/api/interview/17/session"), delete("/api/interview/17/session"))) {
            assertEquals(401, mvc.perform(request).andReturn().getResponse().getStatus());
        }
    }

    @Test
    public void recordListUsesAuthenticatedUser() {
        InterviewResultDTO result = new InterviewResultDTO();
        result.setHistoryNum(17);
        InterviewController controller = new InterviewController(fakeService((name, args) -> {
            assertEquals("getInterviewResultList", name);
            assertEquals(7, args[0]);
            return List.of(result);
        }));
        var response = controller.getResults(7L);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(17, response.getBody().getData().get(0).getHistoryNum());
    }

    @Test
    public void detailsCombineQuestionsAnswersAndScoresForAuthenticatedOwner() {
        AtomicInteger calls = new AtomicInteger();
        InterviewHistoryDTO history = new InterviewHistoryDTO();
        history.setQuestion1("첫 질문");
        history.setAnswer1("첫 답변");
        InterviewResultDTO result = new InterviewResultDTO();
        result.setTotalScore(80);
        InterviewController controller = new InterviewController(fakeService((name, args) -> {
            assertEquals(17, args[0]);
            assertEquals(7, args[1]);
            calls.incrementAndGet();
            return name.equals("getInterviewHistory") ? history : result;
        }));
        var response = controller.getRecord(7L, 17);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("첫 질문", response.getBody().getData().getHistory().getQuestion1());
        assertEquals("첫 답변", response.getBody().getData().getHistory().getAnswer1());
        assertEquals(80, response.getBody().getData().getResult().getTotalScore(), 0.001);
        assertEquals(2, calls.get());
    }

    @Test
    public void missingOrOtherUsersRecordsReturnNotFoundWithoutData() {
        InterviewController controller = new InterviewController(fakeService((name, args) -> {
            assertEquals(8, args[1]);
            return null;
        }));
        var response = controller.getRecord(8L, 17);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody().getData());
    }

    @Test
    public void incompleteRecordDoesNotExposePartialData() {
        InterviewController controller = new InterviewController(fakeService((name, args) ->
                name.equals("getInterviewHistory") ? new InterviewHistoryDTO() : null));
        var response = controller.getRecord(7L, 17);
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody().getData());
    }

    private InterviewService fakeService(ServiceCall call) {
        return (InterviewService) Proxy.newProxyInstance(InterviewService.class.getClassLoader(),
                new Class<?>[] { InterviewService.class }, (proxy, method, args) -> call.run(method.getName(), args));
    }

    private interface ServiceCall { Object run(String name, Object[] args); }
}
