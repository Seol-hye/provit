import client from './client';
import type { ApiResponse, CoverLetter, DocumentSummary, Id, MainResumeJobInfo, Portfolio, ResumeDetail, ResumeDetailRequest } from '../types/api';

export async function createResume(resumeDetail: ResumeDetailRequest) {
    const response = await client.post<ApiResponse<ResumeDetail>>('/documents/resumes', resumeDetail);
    return response.data.data;
}

export async function createCoverLetter(coverLetter: Partial<CoverLetter>) {
    const response = await client.post<ApiResponse<CoverLetter>>('/documents/cover-letters', coverLetter);
    return response.data.data;
}

export async function updateResume(resumeNum: Id, resumeDetail: ResumeDetailRequest) {
    const response = await client.put<ApiResponse<ResumeDetail>>(`/documents/resumes/${resumeNum}`, resumeDetail);
    return response.data.data;
}

export async function updateCoverLetter(letterNum: Id, coverLetter: Partial<CoverLetter>) {
    const response = await client.put<ApiResponse<CoverLetter>>(`/documents/cover-letters/${letterNum}`, coverLetter);
    return response.data.data;
}

export async function deleteResume(resumeNum: Id) {
    await client.delete(`/documents/resumes/${resumeNum}`);
}

export async function deleteCoverLetter(letterNum: Id) {
    await client.delete(`/documents/cover-letters/${letterNum}`);
}

export async function deletePortfolio(portfolioNum: Id) {
    await client.delete(`/documents/portfolios/${portfolioNum}`);
}

export async function createPortfolio(portfolioTitle: string, file: File) {
    const formData = new FormData();
    formData.append('portfolioTitle', portfolioTitle.trim());
    formData.append('file', file);

    const response = await client.post<ApiResponse<Portfolio>>('/documents/portfolios', formData, {
        timeout: 60000,
    });
    return response.data.data;
}

export async function getResume(resumeNum: Id) {
    const response = await client.get<ApiResponse<ResumeDetail>>(`/documents/resumes/${resumeNum}`);
    return response.data.data;
}

export async function getResumeList() {
    const response = await client.get<ApiResponse<DocumentSummary[]>>('/documents/resumes');
    return response.data.data;
}

export async function getMainResume() {
    const response = await client.get<ApiResponse<MainResumeJobInfo | null>>('/documents/main-resume');
    return response.data.data;
}

export async function setMainResume(resumeNum: Id) {
    const response = await client.put<ApiResponse<MainResumeJobInfo>>('/documents/main-resume', { resumeNum });
    return response.data.data;
}

export async function clearMainResume() {
    await client.delete('/documents/main-resume');
}

export async function getCoverLetter(letterNum: Id) {
    const response = await client.get<ApiResponse<CoverLetter>>(`/documents/cover-letters/${letterNum}`);
    return response.data.data;
}

export async function getCoverLetterList() {
    const response = await client.get<ApiResponse<DocumentSummary[]>>('/documents/cover-letters');
    return response.data.data;
}

export async function getPortfolio(portfolioNum: Id) {
    const response = await client.get<ApiResponse<Portfolio>>(`/documents/portfolios/${portfolioNum}`);
    return response.data.data;
}

export async function getPortfolioList() {
    const response = await client.get<ApiResponse<DocumentSummary[]>>('/documents/portfolios');
    return response.data.data;
}

export async function downloadPortfolioFile(portfolioNum: Id) {
    const response = await client.get<Blob>(`/documents/portfolios/${portfolioNum}/file`, {
        responseType: 'blob',
        timeout: 60000,
    });
    return response.data;
}
