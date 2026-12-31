import client from './client';
import type { ApiResponse, ContentPage, Id, Job, JobScrapResult, Occupation, Recruitment, RecruitmentSearch, UserRecommendation } from '../types/api';

/**
 * 채용 공고 페이징 & 필터링 목록 조회
 * @param params - { page, size, keyword, location, experienceLevel }
 */
export const fetchRecruitments = async (params: RecruitmentSearch) => {
    try {
        const response = await client.get<ApiResponse<ContentPage<Recruitment>>>('/recruitment', { params });
        return response.data;
    } catch (error) {
        console.error('채용 공고 목록 조회 실패:', error);
        throw error;
    }
};

/**
 * 대분류 직군 목록 조회 (21개 직군)
 */
export const fetchOccupations = async () => {
    try {
        const response = await client.get<ApiResponse<Occupation[]>>('/occupation');
        return response.data;
    } catch (error) {
        console.error('직군 목록 조회 실패:', error);
        throw error;
    }
};

/**
 * 특정 직군에 속한 세부 직무 목록 조회
 * @param occupationCode - 직군 코드 (예: '2' - IT개발·데이터)
 */
export const fetchJobsByOccupation = async (occupationCode: string) => {
    try {
        const response = await client.get<ApiResponse<Job[]>>(`/occupation/${occupationCode}/jobs`);
        return response.data;
    } catch (error) {
        console.error(`직무 목록 조회 실패 (직군: ${occupationCode}):`, error);
        throw error;
    }
};

/**
 * 사람인 실시간 인기 공고 수동 크롤링 동기화 트리거
 * @param limit - 수집할 공고 수 (기본 1000)
 */
export const syncRecruitments = async (limit = 100) => {
    try {
        const response = await client.post<ApiResponse<string>>('/recruitment/sync', null, {
            params: { limit }
        });
        return response.data;
    } catch (error) {
        console.error('채용 공고 수동 동기화 실패:', error);
        throw error;
    }
};

/**
 * 특정 채용 공고 관심 등록(스크랩/북마크) 토글
 * @param recruitmentNum - 채용 공고 고유 식별 번호
 */
export const toggleJobScrap = async (recruitmentNum: Id) => {
    try {
        const response = await client.post<ApiResponse<JobScrapResult>>(`/recruitment/${recruitmentNum}/scrap`);
        return response.data;
    } catch (error) {
        console.error(`채용 공고 스크랩 토글 실패 (공고번호: ${recruitmentNum}):`, error);
        throw error;
    }
};

/**
 * 로그인 회원 직무 기반 맞춤 추천 공고 조회 (비로그인/직무 미지정 시 실시간 인기 공고 Fallback)
 */
export const fetchUserJobRecommendations = async () => {
    try {
        const response = await client.get<ApiResponse<UserRecommendation>>('/recruitment/recommend/user');
        return response.data;
    } catch (error) {
        console.error('맞춤 추천 공고 조회 실패:', error);
        throw error;
    }
};

