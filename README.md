# 🚀 Provit (프로빗) | AI 기반 통합 취업 지원 플랫폼

> Spring Boot와 React 19 기반의 AI 취업 준비 지원 웹 애플리케이션

## 🎬 프로젝트 시연 영상

**▶ [Provit 프로젝트 전체 시연 영상 보러가기](https://youtu.be/CqEBdIDPjlA)**

---

## 📖 프로젝트 소개

Provit은 취업 준비생들이 하나의 플랫폼에서 면접 연습부터 채용정보 탐색, 이력서 첨삭까지 다양한 취업 준비 활동을 할 수 있도록 개발한 통합 취업 지원 플랫폼입니다.

AI 모의 면접과 면접 평가, 채용공고 검색 및 추천, 이력서 첨삭, MBTI 검사 등의 기능을 제공하여 사용자의 체계적인 취업 준비를 지원하는 것을 목표로 했습니다.

- 📒 [프로젝트 Notion 문서](https://app.notion.com/p/3-provit-bb6ac8c79c4183dda1d2811e561b9fa4)

---

## 🛠 기술 스택

| 구분 | 기술 |
|---|---|
| Backend | Java 17, Spring Boot 3.5.16 |
| Security | Spring Security, JWT (HttpOnly 쿠키) |
| Web Server | Spring Boot 내장 Tomcat |
| Database | PostgreSQL |
| Persistence | Spring Data JPA (Hibernate), HikariCP |
| Frontend | React 19, TypeScript, Vite |
| Routing | React Router |
| API Communication | Axios |
| UI | Bootstrap 5, Lucide Icons |
| Build Tools | Gradle, npm |
| Collaboration | Git, GitHub, Pull Request, Code Review |

---

## 🔄 개인 전환 작업

팀 프로젝트는 Spring Framework와 Maven 기반으로 개발했으며, 프로젝트 종료 후 개인 저장소에서 Spring Boot, Gradle, JPA, PostgreSQL, Spring Security 기반으로, 프론트엔드는 TypeScript로 전환했습니다.

| 구분 | 팀 프로젝트 | 전환 후 |
|---|---|---|
| Backend | Spring Framework MVC 5.3.39 | Spring Boot 3.5.16 |
| Build Tool | Maven | Gradle |
| Persistence | MyBatis (XML 매퍼) | JPA (Hibernate) |
| Database | Oracle Database 19c | PostgreSQL |
| Security | 컨트롤러마다 JWT 직접 검사 | Spring Security (`SecurityConfig`에서 접근 권한 관리) |
| Frontend | React + JavaScript | React + TypeScript (strict) |
| Web Server | 외장 Tomcat 9 | 내장 Tomcat |
| 설정 방식 | XML (`web.xml`, `root-context.xml`, `servlet-context.xml`) | `application.yml`, Java Config |
| Servlet API | `javax.*` | `jakarta.*` |

### 왜 전환했나

Spring Boot는 Spring Framework를 대신하는 별도 기술이 아니라, **Spring Framework를 더 쉽게 설정하고 실행하도록 돕는 도구**입니다. Controller, Service, 트랜잭션 같은 핵심 개념은 그대로 사용합니다.

| 전환 | 기존 방식의 불편한 점 | 전환한 이유 |
|---|---|---|
| Spring Framework → Spring Boot | XML 설정 파일 3개를 직접 관리하고, Tomcat을 따로 설치해 WAR를 배포해야 함. Spring 5.3은 무료 지원이 끝남 | 자동 설정으로 설정을 줄이고, 내장 Tomcat으로 바로 실행하기 위해 |
| Maven → Gradle | `pom.xml`이 243줄이고 라이브러리 버전을 대부분 직접 맞춰야 함 | 빌드 파일을 줄이고, 바뀐 부분만 다시 빌드하기 위해 |
| MyBatis → JPA | 단순한 저장·수정도 SQL을 XML에 작성해야 함 | 테이블을 Java 객체로 다루고, DB에 맞는 SQL 생성을 Hibernate에 맡기기 위해 |
| Oracle → PostgreSQL | DB 기능을 쓰려면 Oracle을 따로 설치해야 함 | 무료 오픈소스 DB를 사용하고, 설치 없이 내장 DB로 실행하기 위해 |
| 직접 인증 검사 → Spring Security | 로그인 검사가 Controller마다 반복되어 빠뜨리기 쉬움 | 주소별 접근 권한을 한 파일에서 관리하기 위해 |
| JavaScript → TypeScript | API 응답의 필드 이름이나 타입이 틀려도 실행해야 알 수 있음 | 잘못된 필드와 타입을 실행 전에 찾기 위해 |

### 무엇이 달라졌나

| 항목 | 전 | 후 |
|---|---|---|
| Spring 설정 | XML 3개, 185줄 | `application.yml` 69줄 + Java 설정 클래스 |
| 빌드 파일 | `pom.xml` 243줄 | `build.gradle` 73줄 |
| 실행 방법 | WAR를 만들어 외장 Tomcat에 배포 | `gradlew bootRun` 또는 `java -jar backend.jar` |
| SQL | MyBatis XML 19개, 약 2,000줄 | 엔티티와 DAO의 JPQL (일부는 네이티브 SQL) |

<details>
<summary>코드로 비교하기</summary>

**설정: Spring Framework → Spring Boot**

```xml
<!-- 전: root-context.xml — DB 연결 객체를 직접 등록 -->
<bean id="dataSource" class="com.zaxxer.hikari.HikariDataSource" destroy-method="close">
    <constructor-arg ref="hikariConfig" />
</bean>
<bean id="transactionManager" class="org.springframework.jdbc.datasource.DataSourceTransactionManager">
    <property name="dataSource" ref="dataSource" />
</bean>
```

```yaml
# 후: application.yml — 값만 적으면 Spring Boot가 객체를 만들어 등록
spring:
  datasource:
    url: ${db.url:jdbc:postgresql://localhost:5432/provit}
    username: ${db.username:provit}
```

**DB 접근: MyBatis → JPA**

```xml
<!-- 전: post-mapper.xml -->
<update id="updateViewCount" parameterType="long">
    UPDATE T_POST
    SET VIEW_COUNT = VIEW_COUNT + 1
    WHERE POST_NUM = #{postNum}
</update>
```

```java
// 후: PostDAOImpl.java — 테이블이 아니라 엔티티(Post)를 기준으로 작성
execute("update Post p set p.viewCount = p.viewCount + 1 where p.postNum = :postNum", "postNum", postNum);
```

**인증: 직접 검사 → Spring Security**

```java
// 전: 로그인이 필요한 Controller 메서드마다 직접 검사
if (userNum == null) return new ApiResponse<>(ResponseCode.AUTH_UNAUTHORIZED, null);
```

```java
// 후: SecurityConfig.java — 주소별 규칙을 한곳에서 관리 (일부)
.requestMatchers(path("/api/auth/me"), path("/api/community/**"), ...).authenticated()
```

</details>

### 전환하면서 확인한 것

- 기존 API와 화면 동작을 유지하면서 전환
- DB를 설치하지 않아도 실행되는 로컬 프로필(내장 PostgreSQL) 추가
- 전환 전 MyBatis의 DAO 실행 결과를 기준으로 저장하고, JPA와 PostgreSQL의 결과가 같은지 자동 테스트로 비교
- 모든 API를 로그인 상태별로 호출한 응답을 전환 전에 기록하고, Spring Security 적용 후에도 같은지 자동 테스트로 비교
- 백엔드 DTO에 맞춰 API 요청·응답 타입을 정의하고(`frontend/src/types/api.ts`), 전환 전후의 빌드 결과물을 비교해 동작이 바뀌지 않았는지 확인

---

## ▶ 실행 방법

JDK 17과 Node.js가 필요하며, 로컬 프로필을 사용하면 PostgreSQL을 설치하지 않아도 실행할 수 있습니다. (Windows PowerShell 기준)

**1. 백엔드** (`http://localhost:8080`)

```powershell
cd backend
.\gradlew.bat bootRun "--args=--spring.profiles.active=local"
```

**2. 프론트엔드** (`http://localhost:5173`)

```powershell
cd frontend
npm install
npm run dev
```

타입 검사는 `npm run typecheck`, 테스트는 `npm test`로 실행합니다. (테스트는 Node.js 22.18 이상 필요)

- 체험용 계정은 `backend/src/main/resources/application-local.yml`에서 확인할 수 있습니다.
- AI 모의 면접과 이력서 첨삭을 실행하려면 OpenAI API 키가 필요합니다.
- 로컬 프로필은 내장 PostgreSQL을 자동으로 실행하며, 처음 켤 때 테이블과 기본 데이터를 만듭니다. (처음에는 1분 정도 걸릴 수 있습니다)

**직접 설치한 PostgreSQL을 사용할 때** (16 이상)

1. `postgres` 계정으로 접속해 사용자와 DB를 만듭니다.

   ```sql
   CREATE ROLE provit LOGIN PASSWORD '본인_비밀번호';
   CREATE DATABASE provit OWNER provit TEMPLATE template0 ENCODING 'UTF8' LOCALE 'C';
   ```

2. `backend/src/main/resources/sql_query` 폴더에서 테이블과 기본 데이터를 만듭니다.

   ```powershell
   psql -U provit -d provit -v ON_ERROR_STOP=1 -f schema.sql -f seed_saramin_jobs.sql
   ```

3. `backend/src/main/resources`의 설정 가이드에 따라 `database.properties`와 `api.properties`를 만든 뒤 `--args` 없이 실행합니다.

---

## 👩‍💻 담당 역할

### 1. 공통 레이아웃 및 메인 페이지 구현

- 공통 네비게이션 바(GNB) UI 및 기능 구현
- 서비스 메인 페이지 화면 구성
- React 기반 공통 컴포넌트 구성
- 데스크톱 및 모바일 환경을 고려한 반응형 UI 구현

### 2. 회원가입 및 로그인 기능

- 회원가입 및 로그인 페이지 UI 구현
- Axios를 활용한 백엔드 API 연동
- 사용자 입력 및 API 응답에 따른 화면 처리
- 인증 관련 화면의 사용자 흐름 구성

### 3. 마이페이지 구현

- 사용자 정보 조회 및 관리 화면 구현
- 사용자 활동 내역을 확인할 수 있는 UI 구성
- 마이페이지 관련 API 연동
- 사용자 정보 및 활동 데이터의 화면 표시

### 4. MBTI 검사 및 결과 페이지 구현

- React 기반 MBTI 검사 페이지 UI 구현
- 프론트엔드에서 검사 진행 상태 및 사용자 응답 관리
- 사용자 응답에 따른 검사 결과 처리 및 결과 페이지 구현
- 백엔드 API 및 데이터베이스 연동 없이 클라이언트 측에서 검사 기능 구현

---

## ✨ 주요 기능

### 🤖 AI 모의 면접
- AI 기반 모의 면접 진행
- 면접 응답에 대한 평가 및 피드백 확인

### 💼 채용정보 탐색
- 채용공고 검색 및 조회
- 사용자 취업 준비를 위한 채용정보 추천

### 📝 이력서 첨삭
- 이력서 첨삭 기능 제공
- 취업 준비를 위한 피드백 지원

### 🧠 MBTI 검사
- React 기반 MBTI 검사 진행
- 프론트엔드에서 사용자 응답 및 검사 상태 관리
- 검사 완료 후 MBTI 결과 확인
- 서버에 검사 결과를 저장하지 않는 클라이언트 기반 기능

### 👤 회원 및 마이페이지
- 회원가입 및 로그인
- 사용자 정보 관리
- 개인 활동 내역 확인

### 📱 반응형 웹 UI
- 데스크톱 및 모바일 화면 대응
- 공통 네비게이션을 통한 페이지 이동

---

## 🏗 프로젝트 개발 구조

Provit은 Spring Boot 기반 백엔드와 React 기반 프론트엔드를 분리한 구조입니다.

| 구성 | 역할 |
|---|---|
| React | 사용자 화면 및 인터랙션 구현 |
| Axios | 프론트엔드와 백엔드 간 API 통신 |
| Spring Boot | API 요청 처리 및 비즈니스 로직 연결 |
| Spring Security | 로그인 처리 및 API별 접근 권한 검사 |
| JPA (Hibernate) | 엔티티 매핑 및 데이터베이스 연동 |
| PostgreSQL | 사용자 및 서비스 데이터 관리 |
| 내장 Tomcat | 백엔드 애플리케이션 실행 |

---

## 💭 프로젝트 회고

Provit 프로젝트를 통해 React와 Spring MVC를 연동하는 풀스택 웹 애플리케이션의 개발 과정을 경험했습니다.

회원가입, 로그인, 마이페이지 기능을 구현하면서 프론트엔드 화면과 백엔드 API를 연결하고, 사용자 입력과 서버 응답에 따라 화면을 처리하는 과정을 익힐 수 있었습니다.

또한 공통 네비게이션과 메인 페이지를 개발하면서 여러 페이지에서 일관된 사용자 경험을 제공하는 공통 UI 설계의 중요성을 배웠습니다. 데스크톱과 모바일 환경에 대응하는 반응형 화면을 구현하며 다양한 화면 크기를 고려한 UI 개발 경험도 쌓았습니다.

MBTI 검사 및 결과 페이지는 백엔드 API 없이 React 프론트엔드에서 구현했습니다. 검사 진행 과정에서 사용자 응답과 화면 상태를 관리하고, 검사 완료 후 결과를 보여주는 기능을 개발하면서 React의 상태 관리와 조건부 렌더링에 대한 이해를 높일 수 있었습니다.

팀원들과 프론트엔드 및 백엔드 기능을 나누어 개발하고, GitHub Pull Request와 코드 리뷰를 통해 기능을 통합하면서 협업 과정에서의 소통과 코드 관리의 중요성을 느꼈습니다.
