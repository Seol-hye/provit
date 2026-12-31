import client from './client';
import type { ApiResponse, Comment, CommentRequest, Id } from '../types/api';

/**
 * 특정 게시글의 댓글 목록 조회
 */
export const fetchComments = async (postNum: Id) => {
    try {
        const response = await client.get<ApiResponse<Comment[]>>(`/community/posts/${postNum}/comments`);
        return response.data;
    } catch (error) {
        console.error('댓글 목록 조회 실패:', error);
        throw error;
    }
};

/**
 * 현재 로그인한 사용자가 작성한 댓글 목록 조회
 */
export const fetchMyComments = async () => {
    try {
        const response = await client.get<ApiResponse<Comment[]>>('/community/comments/me');
        return response.data;
    } catch (error) {
        console.error('내 댓글 목록 조회 실패:', error);
        throw error;
    }
};

/**
 * 댓글 작성
 */
export const createComment = async (postNum: Id, commentDto: CommentRequest) => {
    try {
        const response = await client.post<ApiResponse<number>>(`/community/posts/${postNum}/comments`, commentDto);
        return response.data;
    } catch (error) {
        console.error('댓글 작성 실패:', error);
        throw error;
    }
};

/**
 * 댓글 수정
 */
export const updateComment = async (postNum: Id, commentNum: number, commentDto: CommentRequest) => {
    try {
        const response = await client.put<ApiResponse<null>>(`/community/posts/${postNum}/comments/${commentNum}`, commentDto);
        return response.data;
    } catch (error) {
        console.error('댓글 수정 실패:', error);
        throw error;
    }
};

/**
 * 댓글 삭제
 */
export const deleteComment = async (postNum: Id, commentNum: number) => {
    try {
        const response = await client.delete<ApiResponse<null>>(`/community/posts/${postNum}/comments/${commentNum}`);
        return response.data;
    } catch (error) {
        console.error('댓글 삭제 실패:', error);
        throw error;
    }
};
