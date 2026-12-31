import client from './client';
import type { ApiResponse, Id, UploadedFile } from '../types/api';

/**
 * 공통 파일 업로드 API 모듈
 * 
 * @param file - 업로드할 File 객체 (input type="file"에서 가져온 파일)
 * @param category - 업로드 목적 카테고리
 * @param [targetId] - 게시글 번호. 프로필의 경우 로그인 토큰의 userNum 사용.
 */
export const uploadFile = async (file: File, category: 'post' | 'profile', targetId: Id | null = null) => {
    const formData = new FormData();
    formData.append('file', file);
    if (targetId !== null && targetId !== undefined) {
        formData.append('targetId', targetId as string);
    }

    const response = await client.post<ApiResponse<UploadedFile>>(`/upload/${category}`, formData, {
        headers: {
            'Content-Type': 'multipart/form-data',
        },
    });

    return response.data.data;
};

/**
 * 저장된 파일 삭제 API 모듈
 * 
 * @param category - 소속 카테고리
 * @param savedFileName - 삭제할 저장 파일명
 */
export const deleteFile = async (category: 'post' | 'profile', savedFileName: string) => {
    const response = await client.delete<ApiResponse<string>>(`/upload/${category}/${savedFileName}`);
    return response.data;
};
