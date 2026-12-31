package com.provit.controller.fortune;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.provit.common.annotation.LoginUser;
import com.provit.dto.fortune.TodayFortuneDTO;
import com.provit.dto.response.ApiResponse;
import com.provit.service.fortune.FortuneService;

/**
 * 오늘의 취업 운세 및 행운 추천 공고 REST API 컨트롤러
 */
@RestController
@RequestMapping("/api/fortune")
public class FortuneController {

    private static final Logger log = LoggerFactory.getLogger(FortuneController.class);

    private final FortuneService fortuneService;

    @Autowired
    public FortuneController(FortuneService fortuneService) {
        this.fortuneService = fortuneService;
    }

    /**
     * 오늘의 취업 운세 및 맞춤 추천 공고 조회 API
     * 
     * GET /api/fortune/today
     * 
     * - 로그인 회원: 본인의 생년월일 사주 분석 및 스크랩 여부가 반영된 추천 공고 6건 반환
     * - 미로그인 게스트: 표준 사주 분석 및 최신 추천 공고 6건 반환
     * 
     * @param userNum 로그인한 사용자 고유 번호 (@LoginUser 주입)
     * @return ApiResponse<TodayFortuneDTO>
     */
    @GetMapping("/today")
    public ApiResponse<TodayFortuneDTO> getTodayFortune(
            @LoginUser Long userNum) {

        log.info(">> [/api/fortune/today] 오늘의 취업 운세 요청 수신: userNum={}", userNum);

        TodayFortuneDTO fortuneDTO = fortuneService.getTodayFortune(userNum);
        return ApiResponse.success(fortuneDTO);
    }
}
