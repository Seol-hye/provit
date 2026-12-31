package com.provit.controller.recruitment;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.provit.common.annotation.LoginUser;
import com.provit.dto.recruitment.RecruitmentDTO;
import com.provit.dto.recruitment.RecruitmentSearchDTO;
import com.provit.dto.recruitment.UserRecommendResponseDTO;
import com.provit.dto.response.ApiResponse;
import com.provit.dto.response.PageResponse;
import com.provit.service.recruitment.RecruitmentService;

@RestController
@RequestMapping("/api/recruitment")
public class RecruitmentPostController {

	private static final Logger log = LoggerFactory.getLogger(RecruitmentPostController.class);

	private final RecruitmentService recruitmentService;

	@Autowired
	public RecruitmentPostController(RecruitmentService recruitmentService) {
		this.recruitmentService = recruitmentService;
	}

	/**
	 * 채용 공고 페이징 & 필터링 목록 조회 API (일반 사용자 및 로그인 사용자 공용) 로그인한 경우 요청자의 스크랩(북마크)
	 * 여부(isScrapped)가 각 공고에 함께 포함됩니다. 예: GET
	 * /api/recruitment?page=1&size=10&keyword=네이버&location=서울
	 */
	@GetMapping
	public ApiResponse<PageResponse<RecruitmentDTO>> getRecruitmentList(@LoginUser Long authUserNum,
			@ModelAttribute RecruitmentSearchDTO searchDTO) {

		// 로그인한 사용자인 경우 userNum을 세팅하여 각 공고별 스크랩 여부(isScrapped)를 조회
		if (authUserNum != null) {
			searchDTO.setUserNum(authUserNum);
		}

		log.info(">> [/api/recruitment] 채용 공고 목록 조회 요청: userNum={}, searchDTO={}", authUserNum, searchDTO);

		PageResponse<RecruitmentDTO> pageResult = recruitmentService.getRecruitmentList(searchDTO);
		return ApiResponse.success(pageResult);
	}

	/**
	 * 로그인 회원 직무 기반 맞춤 추천 공고 조회 API (비로그인/직무 미지정 시 실시간 인기 공고 Fallback 반환)
	 * 예: GET /api/recruitment/recommend/user
	 */
	@GetMapping("/recommend/user")
	public ApiResponse<UserRecommendResponseDTO> getUserJobRecommendations(@LoginUser Long authUserNum) {
		log.info(">> [/api/recruitment/recommend/user] 회원 직무 맞춤 추천 공고 요청: userNum={}", authUserNum);

		UserRecommendResponseDTO result = recruitmentService.getUserJobRecommendations(authUserNum);
		return ApiResponse.success(result);
	}

	/**
	 * 관심 채용 공고 스크랩(북마크) 토글 API (로그인 회원 전용) 예: POST /api/recruitment/12/scrap
	 */
	@PostMapping("/{recruitmentNum}/scrap")
	public ResponseEntity<ApiResponse<com.provit.dto.recruitment.JobScrapResponseDTO>> toggleJobScrap(
			@LoginUser Long authUserNum, @PathVariable("recruitmentNum") Long recruitmentNum) {

		log.info(">> [/api/recruitment/{}/scrap] 스크랩 토글 요청: userNum={}", recruitmentNum, authUserNum);

		com.provit.dto.recruitment.JobScrapResponseDTO result = recruitmentService.toggleJobScrap(recruitmentNum,
				authUserNum);

		return ResponseEntity.ok(ApiResponse.success(result));
	}

	/**
	 * 사람인 실시간 인기 상위 공고 수동 크롤링 & DB 동기화 트리거 API (관리자 전용) 예: POST
	 * /api/recruitment/sync?limit=100 (기본 1,000)
	 */
	@PostMapping("/sync")
	public ResponseEntity<ApiResponse<String>> syncRecruitments(
			@RequestParam(value = "limit", defaultValue = "1000") int limit) {
		log.info(">> [/api/recruitment/sync] 채용 공고 수동 동기화 요청 수신 (목표 상한: {}건)", limit);

		int syncedCount = recruitmentService.syncSaraminRecruitments(limit);
		return ResponseEntity.ok(ApiResponse.success("사람인 실시간 인기 공고 총 " + syncedCount + "건이 성공적으로 수집/동기화되었습니다."));
	}

	/**
	 * 마감일이 지난 공고 수동 비활성화(IS_ACTIVE=0) 트리거 API (관리자 전용) 예: POST
	 * /api/recruitment/expire
	 */
	@PostMapping("/expire")
	public ResponseEntity<ApiResponse<String>> deactivateExpiredRecruitments() {
		log.info(">> [/api/recruitment/expire] 마감 공고 수동 비활성화 요청 수신");

		int count = recruitmentService.deactivateExpiredRecruitments();
		return ResponseEntity.ok(ApiResponse.success("마감일이 지난 공고 총 " + count + "건이 비활성화 처리되었습니다."));
	}
}
