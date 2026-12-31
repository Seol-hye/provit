import client from './client.ts';
import type { ApiResponse, Id, InterviewAnswerRequest, InterviewAnswerResult, InterviewAvailability, InterviewDocuments, InterviewRecord, InterviewRecruitment, InterviewResult, InterviewSession, InterviewStart } from '../types/api.ts';

/** 면접 설정 화면에서 선택한 값 */
export interface InterviewSettings {
    resumeNum: Id;
    portfolioNum?: Id;
    letterNum?: Id;
    difficulty: string;
}

const INTERVIEW_TIMEOUT = 150000;

export async function getInterviewAvailability() {
    const response = await client.get<ApiResponse<InterviewAvailability>>('/interview/availability');
    return response.data.data;
}

export async function getInterviewSession(historyNum: number) {
    const response = await client.get<ApiResponse<InterviewSession>>(`/interview/${historyNum}/session`, { timeout: INTERVIEW_TIMEOUT });
    return response.data.data;
}

export async function discardInterviewSession(historyNum: number) {
    await client.delete(`/interview/${historyNum}/session`, { timeout: INTERVIEW_TIMEOUT });
}

export async function getInterviewResults() {
    const response = await client.get<ApiResponse<InterviewResult[]>>('/interview/results');
    return response.data.data;
}

export async function getInterviewRecord(historyNum: number) {
    const response = await client.get<ApiResponse<InterviewRecord>>(`/interview/${historyNum}/record`);
    return response.data.data;
}

export async function getInterviewDocuments() {
    const response = await client.get<ApiResponse<InterviewDocuments>>('/interview/documents');
    return response.data.data;
}

export async function createInterview(settings: InterviewSettings, requestId: string, recruitment: InterviewRecruitment | null = null) {
    const response = await client.post<ApiResponse<InterviewStart>>('/interview/start', {
        resumeNum: Number(settings.resumeNum),
        portfolioNum: Number(settings.portfolioNum || 0),
        letterNum: Number(settings.letterNum || 0),
        interviewDifficulty: settings.difficulty,
        requestId,
        recruitment,
    }, { timeout: INTERVIEW_TIMEOUT });
    return response.data.data;
}

export async function submitInterviewAnswer(historyNum: number, answerRequest: InterviewAnswerRequest) {
    const response = await client.post<ApiResponse<InterviewAnswerResult>>(`/interview/${historyNum}/answers`, answerRequest, {
        timeout: INTERVIEW_TIMEOUT,
    });
    return response.data.data;
}
