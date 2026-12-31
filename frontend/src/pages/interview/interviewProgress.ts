import type { InterviewSession, InterviewTiming } from '../../types/api.ts';

/** 새로고침해도 이어갈 수 있도록 브라우저에 보관하는 답변 */
export interface InterviewProgress {
    historyNum: number;
    expiresAt: number;
    questionOrder: number;
    answer: string;
    answerLocked: boolean;
}

type ProgressStorage = Pick<Storage, 'getItem' | 'setItem' | 'removeItem'>;

const PREFIX = 'provit:interview-progress:';
export const MAINTENANCE_MESSAGE = '모의면접 서비스 점검 중입니다. 매일 23:55~00:00(한국시간)에는 이용할 수 없습니다.';

export function clearInterviewProgress(userNum: number, storage: ProgressStorage = localStorage) {
    try { storage.removeItem(`${PREFIX}${userNum}`); } catch { /* 브라우저 저장소가 차단된 경우 */ }
}

export function readInterviewProgress(userNum: number, now = Date.now(), storage: ProgressStorage = localStorage): InterviewProgress | null {
    try {
        const value = JSON.parse(storage.getItem(`${PREFIX}${userNum}`)!);
        if (!value || value.version !== 1 || !Number.isSafeInteger(value.historyNum)
            || value.historyNum <= 0 || !Number.isFinite(value.expiresAt) || value.expiresAt <= now
            || !Number.isInteger(value.questionOrder) || value.questionOrder < 1 || value.questionOrder > 5
            || typeof value.answer !== 'string' || value.answer.length > 1000) {
            clearInterviewProgress(userNum, storage);
            return null;
        }
        return value;
    } catch {
        clearInterviewProgress(userNum, storage);
        return null;
    }
}

export function saveInterviewProgress(userNum: number, progress: InterviewProgress, storage: ProgressStorage = localStorage) {
    try {
        storage.setItem(`${PREFIX}${userNum}`, JSON.stringify({ version: 1, ...progress }));
        return true;
    } catch { return false; }
}

export function getResumeDraft(progress: InterviewProgress | null,
    session: Pick<InterviewSession, 'historyNum' | 'answers'> & Partial<Pick<InterviewSession, 'answerLocked' | 'pendingAnswer'>>) {
    const currentOrder = session.answers.length + 1;
    if (session.answerLocked) return { answer: session.pendingAnswer ?? '', answerLocked: true };
    if (progress?.historyNum === session.historyNum && progress.questionOrder === currentOrder) {
        return { answer: progress.answer, answerLocked: progress.answerLocked === true };
    }
    // 이전 요청이 서버에서 이미 처리됐다면 이전 문항의 초안을 재사용하지 않는다.
    return { answer: '', answerLocked: false };
}

export function getClientDeadline(response: Pick<InterviewTiming, 'questionDeadline' | 'serverTime'>, now = Date.now()) {
    return now + Math.max(0, response.questionDeadline - response.serverTime);
}

export function remainingAnswerSeconds(deadline: number, now = Date.now()) {
    return Math.max(0, Math.ceil((deadline - now) / 1000));
}
