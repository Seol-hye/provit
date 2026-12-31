/**
 * 백엔드 API의 요청·응답 타입.
 * 이름과 필드는 backend/src/main/java/com/provit/dto 의 DTO와 같다.
 */
import type { AxiosError } from 'axios';

export interface ApiResponse<T> {
    responseCode: { code: number; message: string };
    data: T;
    /** 백엔드가 보내지 않는 값. 기존 화면 코드가 있는지만 확인한다. */
    message?: string;
}

/** 실패한 API 요청. 오류 응답의 data는 대부분 안내 문구이고, 모의면접에서는 상세 정보이다. */
export type ApiError<T = unknown> = AxiosError<ApiResponse<T>>;

/** 주소(URL)에서 가져온 번호는 문자열이다. */
export type Id = number | string;

/** 게시글·신고·회원 목록 (PageResponseDTO) */
export interface PageResult<T> {
    list: T[];
    totalCount: number;
    currentPage: number;
    pageSize: number;
    totalPages: number;
    hasNext: boolean;
    hasPrev: boolean;
}

/** 채용공고 목록 (PageResponse) */
export interface ContentPage<T> {
    content: T[];
    currentPage: number;
    pageSize: number;
    totalElements: number;
    totalPages: number;
    hasNext: boolean;
    hasPrevious: boolean;
}

// ===== 회원 =====

export interface User {
    userNum: number;
    userName: string;
    userNickname: string;
    userBirthDate: number | null;
    userEmail: string;
    userRegisterDate: number;
    userType: 'USER' | 'ADMIN';
    occupationCode: string | null;
    jobCode: string | null;
    /** 백엔드가 보내지 않는 값. 기존 화면 코드가 있는지만 확인한다. */
    name?: string;
    /** 백엔드가 보내지 않는 값. 기존 화면 코드가 있는지만 확인한다. */
    email?: string;
    /** 화면에서 대표이력서 API의 결과를 보관하는 값 */
    mainResumeNum?: number | null;
}

export interface SignupRequest {
    userName: string;
    userNickname: string;
    userEmail: string;
    userPw: string;
    confirmPw: string;
    userBirthDate: string;
    occupationCode: string;
    jobCode: string;
    verificationToken: string;
}

// ===== 관리자 =====

export type ReportStatus = 'PENDING' | 'RESOLVED' | 'REJECTED';
export type ReportTargetType = 'POST' | 'COMMENT';

export interface AdminReport {
    reportNum: number;
    reporterNum: number;
    reporterNickname: string;
    targetType: ReportTargetType;
    targetNum: number;
    targetContentPreview: string | null;
    commentPostNum: number | null;
    reportReason: string;
    reportStatus: ReportStatus;
    reportDate: string;
}

export interface AdminUser {
    userNum: number;
    userEmail: string;
    userName: string;
    userNickname: string;
    userType: string;
    userRegisterDate: number;
    userIsDeleted: number;
    blockedDate: number | null;
}

// ===== 커뮤니티 =====

export interface Post {
    postNum: number;
    categoryNum: number;
    userNum: number;
    postTitle: string;
    postContent: string;
    postLikeCount: number;
    viewCount: number;
    postFile: string | null;
    isLiked: boolean;
    postDate: string;
    categoryName: string;
    userNickname: string;
    commentCount: number;
}

export interface PostSearch {
    page?: number;
    pageSize?: number;
    categoryNum?: Id | null;
    searchType?: string;
    keyword?: string;
}

export interface PostRequest {
    postNum?: Id;
    categoryNum: number;
    postTitle: string;
    postContent: string;
    postFile?: string | null;
    userNum?: number;
}

export interface Comment {
    commentNum: number;
    postNum: number;
    userNum: number;
    commentContent: string;
    commentDate: string;
    userNickname: string;
    postTitle: string | null;
    parentCommentNum: number | null;
    isDeleted: number;
}

export interface CommentRequest {
    commentContent: string;
    parentCommentNum?: number | null;
    userNum?: number;
}

export interface ReportRequest {
    targetType: ReportTargetType;
    targetNum: Id;
    reportReason: string;
}

export interface Study {
    studyNum: number;
    userNum: number;
    userNickname: string;
    studyName: string;
    studyExplain: string;
    studyCreateDate: string;
    maxMembers: number;
    memberCount: number;
    isJoined: boolean;
}

export interface StudyRequest {
    studyName: string;
    studyExplain: string;
    maxMembers: number;
    userNum?: number;
}

export interface UploadedFile {
    targetId: number;
    originalFileName: string;
    savedFileName: string;
    fileUrl: string;
    fileSize: number;
    category: string;
    uploadedAt: string;
}

// ===== 채용공고 =====

export interface Occupation {
    occupationCode: string;
    occupationName: string;
}

export interface Job {
    jobCode: string;
    occupationCode: string;
    jobName: string;
}

export interface Recruitment {
    recruitmentNum: number;
    saraminJobId: string;
    companyName: string;
    title: string;
    jobUrl: string;
    locationName: string | null;
    jobName: string | null;
    experienceLevel: string | null;
    expirationDate: string | null;
    closeType: string | null;
    isActive: number;
    createdAt: string;
    isScrapped: boolean;
}

export interface RecruitmentSearch {
    page?: number;
    size?: number;
    keyword?: string;
    location?: string;
    experienceLevel?: string;
    occupationCode?: string;
    scrapOnly?: boolean;
    sortBy?: string;
}

export interface JobScrapResult {
    recruitmentNum: number;
    userNum: number;
    isScrapped: boolean;
    /** isScrapped의 다른 이름. 현재 백엔드는 isScrapped로 보낸다. */
    scrapped?: boolean;
    message: string;
}

export interface UserRecommendation {
    recommendType: string;
    targetJobName: string | null;
    userNickname: string | null;
    recruitments: Recruitment[];
}

export interface TodayFortune {
    fortuneDate: string;
    userNickname: string;
    dayMaster: string;
    dayMasterElement: string;
    todayIlju: string;
    todayElement: string;
    tenGodsRelation: string;
    tenGodsMeaning: string;
    overallScore: number;
    overallSummary: string;
    advice: string;
    luckyJobName: string;
    luckyKeyword: string;
    luckyColor: string;
    luckyDirection: string;
    luckyNumber: number;
    sinsalName: string;
    sinsalAdvice: string;
    engineSource: string;
    recommendRecruitments: Recruitment[];
}

// ===== 서류 =====

export type DocumentType = 'resume' | 'cover-letter' | 'portfolio';

export interface DocumentSummary {
    documentNum: number;
    documentTitle: string;
    createdAt: string;
}

export interface Resume {
    resumeNum: number;
    userNum: number;
    resumeTitle: string;
    occupationCode: string | null;
    occupationName: string | null;
    jobCode: string | null;
    jobName: string | null;
    highestLevel: string | null;
    motivation: string | null;
    desiredLocation: string | null;
    desiredWorkType: string | null;
    createdAt: string;
    updatedAt: string | null;
}

export interface Education {
    eduNum: number;
    resumeNum: number;
    schoolName: string | null;
    admissionDate: string | null;
    graduationDate: string | null;
    major: string | null;
    educationStatus: string | null;
}

export interface Career {
    careerNum: number;
    resumeNum: number;
    companyName: string | null;
    joinDate: string | null;
    resignDate: string | null;
    mainDuty: string | null;
}

export interface Certification {
    certNum: number;
    resumeNum: number;
    certName: string | null;
    certGrade: string | null;
    issueDate: string | null;
}

export interface ResumeDetail {
    resume: Resume;
    educationList: Education[];
    careerList: Career[];
    certificationList: Certification[];
}

/** 이력서 저장 요청. 번호와 작성일은 서버에서 정한다. */
export interface ResumeDetailRequest {
    resume: Partial<Resume>;
    educationList: Partial<Education>[];
    careerList: Partial<Career>[];
    certificationList: Partial<Certification>[];
}

export interface CoverLetter {
    letterNum: number;
    userNum: number;
    coverLetterTitle: string;
    growthProcess: string | null;
    personalityStrengthsWeaknesses: string | null;
    problemSolvingExperience: string | null;
    postJoiningAspiration: string | null;
    createdAt: string;
    updatedAt: string | null;
}

export interface Portfolio {
    portfolioNum: number;
    userNum: number;
    portfolioTitle: string;
    originalFileName: string | null;
    createdAt: string;
    updatedAt: string | null;
}

export interface MainResumeJobInfo {
    resumeNum: number;
    resumeTitle: string;
    occupationCode: string | null;
    occupationName: string | null;
    jobCode: string | null;
    jobName: string | null;
}

// ===== AI 첨삭 =====

export interface ReviewSource {
    documentType: string;
    section: string | null;
    text: string | null;
    pageNumber?: number | null;
}

export interface ReviewStrength {
    title: string;
    reason: string;
    suggestion?: string | null;
    sources?: ReviewSource[];
}

export interface ReviewImprovement {
    section: string;
    title: string;
    issue: string;
    original: string | null;
    suggestion: string;
    reason: string;
}

export interface ReviewFeedback {
    summary: string;
    strengths: ReviewStrength[];
    improvements: ReviewImprovement[];
}

export interface ReviewConsistency {
    type: string;
    title: string;
    recommendation: string;
    sources: ReviewSource[];
}

export interface CareerRecommendation {
    category: string;
    title: string;
    reason: string;
    action: string;
    sources?: ReviewSource[];
}

export interface CareerPreparation {
    occupationCode: string;
    occupationName: string;
    jobCode: string;
    jobName: string;
    summary: string;
    coverageNote: string;
    recommendations: CareerRecommendation[];
}

/** 화면에 표시하는 첨삭 내용. 결과 예시도 같은 모양을 사용한다. */
export interface ReviewContent {
    summary: string | null;
    strengths: ReviewStrength[];
    documentReviews: Record<string, ReviewFeedback | null>;
    consistencyIssues: ReviewConsistency[];
    careerPreparation: CareerPreparation | null;
}

export type ReviewStatus = 'PROCESSING' | 'COMPLETED' | 'FAILED';

export interface DocumentReviewSummary {
    reviewNum: number;
    requestId: string;
    reviewTitle: string;
    reviewStatus: ReviewStatus;
    errorMessage: string | null;
    /** 현재 백엔드는 보내지 않는 값. 예시 결과(DUMMY)인지 화면에서 확인한다. */
    resultSource?: string;
    reviewMode: string;
    customCriteria: string | null;
    instructions: string | null;
    summary: string | null;
    promptVersion: string;
    responseVersion: number;
    createdAt: string;
    finishedAt: string | null;
}

export interface ReviewedDocument {
    reviewDocumentNum: number;
    documentType: string;
    sourceDocumentNum: number;
    documentTitle: string;
    sourceUpdatedAt: string | null;
    originalFileName: string | null;
}

export interface DocumentReviewResult extends DocumentReviewSummary, ReviewContent {
    summary: string | null;
    documents: ReviewedDocument[];
}

/** 첨삭할 서류와 기준 */
export interface ReviewPayload {
    resumeNum: number;
    letterNum: number;
    portfolioNum: number | null;
    reviewMode: string;
    customCriteria: string | null;
    instructions: string | null;
}

export interface DocumentReviewRequest extends ReviewPayload {
    requestId: string;
}

// ===== 모의면접 =====

/** 모의면접 요청이 실패했을 때의 상세 정보 */
export interface InterviewErrorDetail {
    message?: string;
    restartRequired?: boolean;
    answerLocked?: boolean;
    maintenance?: boolean;
}

export interface InterviewAvailability {
    maintenance: boolean;
    serverTime: number;
    nextChangeAt: number;
}

export interface InterviewDocumentOption {
    documentNum: number;
    documentTitle: string;
}

export interface InterviewDocuments {
    portfolioList: InterviewDocumentOption[];
    coverLetterList: InterviewDocumentOption[];
    resumeList: InterviewDocumentOption[];
}

export interface InterviewRecruitment {
    recruitmentNum: number;
    companyName: string;
    title: string;
    jobName: string | null;
    locationName: string | null;
    experienceLevel: string | null;
}

export interface InterviewQuestion {
    questionOrder: number;
    questionType: string;
    questionText: string;
}

export interface InterviewAnswerRequest {
    questionOrder: number;
    answer: string;
    timedOut: boolean;
}

export interface InterviewQuestionAnswer extends InterviewAnswerRequest {
    questionType: string;
    question: string;
}

export interface InterviewScores {
    documentConsistencyScore: number;
    expertiseScore: number;
    problemSolvingScore: number;
    logicScore: number;
    communicationScore: number;
}

export interface InterviewEvaluation extends InterviewScores {
    historyNum: number;
    totalScore: number;
    strengths: string;
    weaknesses: string;
    comparison: string | null;
    improvements: string;
}

export interface InterviewResult extends InterviewEvaluation {
    userNum: number;
    interviewDate: string;
}

type QuestionNumber = 1 | 2 | 3 | 4 | 5;

export type InterviewHistory = {
    historyNum: number;
    userNum: number;
    interviewDate: string;
} & Record<`question${QuestionNumber}` | `answer${QuestionNumber}`, string | null>;

export interface InterviewRecord {
    history: InterviewHistory;
    result: InterviewResult;
}

/** 서버 시각 기준의 답변 제한 */
export interface InterviewTiming {
    questionDeadline: number;
    expiresAt: number;
    serverTime: number;
}

export interface InterviewStart extends InterviewTiming {
    historyNum: number;
    questions: InterviewQuestion[];
    answerTimeLimitSeconds: number;
}

export interface InterviewSession extends InterviewStart {
    settings: {
        requestId: string;
        resumeNum: number;
        portfolioNum: number;
        letterNum: number;
        interviewDifficulty: string;
        recruitment: InterviewRecruitment | null;
    };
    answers: InterviewQuestionAnswer[];
    completed: boolean;
    answerLocked: boolean;
    pendingAnswer: string | null;
    result: InterviewEvaluation | null;
}

export interface InterviewAnswerResult extends InterviewTiming {
    completed: boolean;
    nextQuestion: InterviewQuestion | null;
    result: InterviewEvaluation | null;
}
