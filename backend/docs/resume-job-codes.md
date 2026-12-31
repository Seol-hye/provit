# 이력서별 지원 직군·직무

`T_USER`에는 회원 기본 직군·직무를, `T_RESUME`에는 각 이력서의 지원 직군·직무를 관리한다. 두 테이블의 값은 서로 독립적이며 자동으로 동기화하지 않는다.
회원가입 요청의 `occupationCode`, `jobCode`는 선택값이며 누락·공백은 NULL로 저장한다. 회원 DTO, 회원 엔티티에 두 코드를 포함하고 회원가입·로그인·프로필 조회 응답에도 반환한다. 현재 회원가입 화면은 코드를 보내지 않아도 그대로 가입할 수 있다. 이력서 작성·수정의 필수 코드 검증은 유지한다.

## DB 적용

- 회원·이력서의 직군·직무 컬럼은 `src/main/resources/sql_query/schema.sql`에 포함되어 있다.
- 직군·직무 기본 데이터는 `src/main/resources/sql_query/seed_saramin_jobs.sql`로 등록한다.
- 두 값이 없는 이력서는 NULL을 허용하며 다음 작성/수정 시 두 값을 선택해야 한다.

## 작성·수정·조회 API

`GET /api/occupation`으로 1차 직군을 조회하고 `GET /api/occupation/{occupationCode}/jobs`로 해당 직군의 2차 직무를 조회한다. 직군을 변경하면 직무 선택을 초기화한다.

기존 이력서 생성/수정 요청의 `resume` 객체에 문자열 코드를 전달한다.

```json
{
  "resume": {
    "resumeTitle": "백엔드 지원 이력서",
    "occupationCode": "2",
    "jobCode": "84",
    "highestLevel": "대학교"
  },
  "educationList": [],
  "careerList": [],
  "certificationList": []
}
```

서버는 두 코드가 존재하며 직무가 해당 직군에 속하는지 확인한다. 코드 누락 또는 잘못된 조합은 400 응답으로 거절한다. `occupationName`, `jobName`은 요청에서 신뢰하지 않고 DB에서 조회하며 저장/조회 응답의 `resume`에 코드와 이름을 포함한다.

## AI 면접 요청

면접 시작 요청은 기존대로 `resumeNum`을 전달한다. 서버가 해당 회원의 선택한 이력서를 조회하고 `T_OCCUPATION`, `T_JOB`을 JOIN하여 지원 분야를 결정한다. 회원 직군·직무 조회용 `UserJobPreferenceDTO`, `InterviewDAO.selectUserJobPreferenceByUserNum`은 복구했지만 현재 AI 면접에서는 호출하지 않는다. AI 입력은 이력서의 지원 분야와 선택한 채용 공고를 사용한다.

서류 질문, 4·5번 후속 질문, 최종 평가의 모든 AI 요청에 `occupationCode`, `occupation`, `jobCode`, `job`을 전달한다. `occupation`과 `job`은 DB에서 조회한 이름이다. 서류 텍스트와 공통 프롬프트도 선택한 이력서의 지원 분야를 반영한다. 기존 이력서에 코드가 없으면 서류에 명시된 사실만 사용하며 분야를 임의 추정하지 않는다.
