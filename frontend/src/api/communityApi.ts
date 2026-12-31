import client from './client';
import type { ApiResponse, Id, PageResult, Post, PostRequest, PostSearch, ReportRequest } from '../types/api';

/**
 * 커뮤니티 게시글 목록 조회
 * @param params - 검색 및 페이징 파라미터 (page, categoryNum, searchType, keyword)
 */
export const fetchPostList = async (params: PostSearch) => {
    try {
        const response = await client.get<ApiResponse<PageResult<Post>>>('/community/posts', { params });
        return response.data;
    } catch (error) {
        console.error('커뮤니티 게시글 목록 조회 실패:', error);
        throw error;
    }
};

/**
 * 현재 로그인한 사용자가 작성한 게시글 목록 조회
 * @param params - 페이지 파라미터 (page, pageSize)
 */
export const fetchMyPosts = async (params: PostSearch) => {
    try {
        const response = await client.get<ApiResponse<PageResult<Post>>>('/community/posts/me', { params });
        return response.data;
    } catch (error) {
        console.error('내 게시글 목록 조회 실패:', error);
        throw error;
    }
};

/**
 * 인기 게시글 목록 조회
 * @param limit - 가져올 게시글 수
 */
export const fetchPopularPosts = async (limit = 4) => {
    try {
        const response = await client.get<ApiResponse<Post[]>>(`/community/posts/popular?limit=${limit}`);
        return response.data;
    } catch (error) {
        console.error('인기 게시글 목록 조회 실패:', error);
        throw error;
    }
};

/**
 * 게시글 상세 조회
 * @param postNum - 게시글 번호
 */
export const fetchPostDetail = async (postNum: Id) => {
    try {
        const response = await client.get<ApiResponse<Post | null>>(`/community/posts/${postNum}`);
        return response.data;
    } catch (error) {
        console.error('게시글 상세 조회 실패:', error);
        throw error;
    }
};

/**
 * 게시글 작성
 * @param postDto - 게시글 데이터
 */
export const createPost = async (postDto: PostRequest) => {
    try {
        const response = await client.post<ApiResponse<number>>('/community/posts', postDto);
        return response.data;
    } catch (error) {
        console.error('게시글 작성 실패:', error);
        throw error;
    }
};

/**
 * 게시글 수정
 * @param postDto - 수정할 게시글 데이터
 */
export const updatePost = async (postDto: PostRequest) => {
    try {
        const response = await client.put<ApiResponse<null>>(`/community/posts/${postDto.postNum}`, postDto);
        return response.data;
    } catch (error) {
        console.error('게시글 수정 실패:', error);
        throw error;
    }
};

/**
 * 게시글 삭제
 * @param postNum - 삭제할 게시글 번호
 */
export const deletePost = async (postNum: Id) => {
    try {
        const response = await client.delete<ApiResponse<null>>(`/community/posts/${postNum}`);
        return response.data;
    } catch (error) {
        console.error('게시글 삭제 실패:', error);
        throw error;
    }
};

/**
 * 게시글 좋아요 토글
 * @param postNum - 게시글 번호
 */
export const togglePostLike = async (postNum: Id) => {
    try {
        const response = await client.post<ApiResponse<{ isLiked: boolean; likeCount: number }>>(`/community/posts/${postNum}/like`);
        return response.data;
    } catch (error) {
        console.error('게시글 좋아요 토글 실패:', error);
        throw error;
    }
};

/**
 * 게시글/댓글 신고 접수
 * @param reportDto - 신고 데이터 { targetType, targetNum, reportReason }
 */
export const submitReport = async (reportDto: ReportRequest) => {
    try {
        const response = await client.post<ApiResponse<null>>('/community/report', reportDto);
        return response.data;
    } catch (error) {
        console.error('신고 접수 실패:', error);
        throw error;
    }
};
