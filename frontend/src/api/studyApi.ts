import client from './client';
import type { ApiResponse, Study, StudyRequest } from '../types/api';

export const fetchStudyList = async (userNum?: number | null) => {
    try {
        const url = userNum ? `/studies?userNum=${userNum}` : `/studies`;
        const response = await client.get<ApiResponse<Study[]>>(url);
        return response.data;
    } catch (error) {
        console.error('스터디 목록 조회 실패:', error);
        throw error;
    }
};

export const createStudy = async (studyDto: StudyRequest) => {
    try {
        const response = await client.post<ApiResponse<number>>(`/studies`, studyDto);
        return response.data;
    } catch (error) {
        console.error('스터디 개설 실패:', error);
        throw error;
    }
};

export const updateStudy = async (studyNum: number, studyDto: StudyRequest) => {
    try {
        const response = await client.put<ApiResponse<null>>(`/studies/${studyNum}`, studyDto);
        return response.data;
    } catch (error) {
        console.error('스터디 수정 실패:', error);
        throw error;
    }
};

export const deleteStudy = async (studyNum: number) => {
    try {
        const response = await client.delete<ApiResponse<null>>(`/studies/${studyNum}`);
        return response.data;
    } catch (error) {
        console.error('스터디 삭제 실패:', error);
        throw error;
    }
};

export const joinStudy = async (studyNum: number, userNum: number) => {
    try {
        const response = await client.post<ApiResponse<null>>(`/studies/${studyNum}/join`, { userNum });
        return response.data;
    } catch (error) {
        console.error('스터디 참여 실패:', error);
        throw error;
    }
};

export const leaveStudy = async (studyNum: number, userNum: number) => {
    try {
        const response = await client.delete<ApiResponse<null>>(`/studies/${studyNum}/leave?userNum=${userNum}`);
        return response.data;
    } catch (error) {
        console.error('스터디 탈퇴 실패:', error);
        throw error;
    }
};

export const fetchStudyMembers = async (studyNum: number) => {
    try {
        const response = await client.get<ApiResponse<string[]>>(`/studies/${studyNum}/members`);
        return response.data;
    } catch (error) {
        console.error('스터디 참여자 조회 실패:', error);
        throw error;
    }
};
