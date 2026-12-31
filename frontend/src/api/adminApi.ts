import client from "./client";
import type { AdminReport, AdminUser, ApiResponse, PageResult, ReportStatus } from '../types/api';

/**
 * [관리자] 신고 목록 페이징 조회
 * @param status 'PENDING', 'RESOLVED', 'REJECTED' (없으면 전체)
 */
export const getAdminReportList = async (page = 1, size = 10, status = "") => {
  const response = await client.get<ApiResponse<PageResult<AdminReport>>>("/admin/reports", {
    params: { page, size, status },
  });
  return response.data;
};

/**
 * [관리자] 신고 상태 변경 (블라인드/반려)
 * @param reportStatus 'RESOLVED' or 'REJECTED'
 */
export const updateAdminReportStatus = async (reportNum: number, reportStatus: ReportStatus) => {
  const response = await client.put<ApiResponse<null>>(`/admin/reports/${reportNum}`, {
    reportStatus,
  });
  return response.data;
};

/**
 * [관리자] 사용자 목록 페이징 조회
 * @param keyword 검색어 (이메일, 닉네임)
 * @param status 'ACTIVE', 'BLOCKED' (없으면 전체)
 */
export const getAdminUserList = async (page = 1, size = 10, keyword = "", status = "") => {
  const response = await client.get<ApiResponse<PageResult<AdminUser>>>("/admin/users", {
    params: { page, size, keyword, status },
  });
  return response.data;
};

/**
 * [관리자] 사용자 정지 상태 변경
 * @param blockDays 0: 해제, 7: 7일 정지, 30: 30일 정지, 9999: 영구정지
 */
export const updateAdminUserStatus = async (userNum: number, blockDays: number) => {
  const response = await client.put<ApiResponse<string>>(`/admin/users/${userNum}/status`, {
    blockDays,
  });
  return response.data;
};
