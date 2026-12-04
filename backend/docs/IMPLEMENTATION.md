# Backend 상세 구현

[프로젝트 README](../../README.md) · [실행 및 테스트](TESTING.md)

## 기술 스택

| 구분 | 기술 |
|:---:|:---|
| Language | Java 17 |
| Framework | Spring Boot 4.1.1, Spring MVC |
| ORM | Spring Data JPA, Hibernate |
| Security | Spring Security, JWT (JJWT 0.12.6), BCrypt |
| Database | MySQL 8.0 (운영), H2 (테스트 전용) |
| Build | Gradle 9.7.1 |
| API Docs | Swagger / OpenAPI (springdoc 3.1.1) |
| Test | JUnit 5, Mockito, MockMvc, Spring Boot Test, Spring Security Test |
| Deployment | AWS, Docker, Docker Compose, GitHub Actions |
| ETC | Lombok, Jakarta Validation |

## 도메인별 기능

| 기능 | 구현 내용 |
|:---|:---|
| 회원 및 인증 | 회원가입, 아이디 중복 확인, 이메일 로그인, JWT 발급, 로그아웃, 내 정보 조회, 계정 탈퇴 |
| 사육 개체 관리 | 개체 등록·조회·수정·삭제, 선택한 개체의 홈 정보 조회 |
| 종별 환경 기준 | 종 목록, 권장 온도 기준 및 습도 사이클 가이드 조회 |
| 사육장 관리 | 사육장 등록·조회·수정, 관리 설정, 온습도 관리 제안, 가이드북 추천 |
| IoT 센서 | 센서 연결·해제, 온습도 측정값 수집, 연결 상태 조회 |
| 환경 분석 | 온습도 상태 및 이력, 온도 패턴, 습도 사이클, 환경 요약 및 알림, 환경 코칭 |
| 사육 기록 | 먹이, 체중, 탈피, 배변, 청소, 이상 행동, 기타 기록 관리, 메모 및 사진 첨부, 달력·월별 변화 조회, 기록 시점 환경 분석 |
| 입양 전 가이드 | 단계별 가이드, 체크리스트, 진행 상태 저장, 7일 환경 사전 점검 및 준비 완료 처리 |
| 가이드북 | 페이지 조회, 스크랩 등록·삭제·목록 조회 (현재 메모리 기반 구현) |

## 프로젝트 구조

```text
Geckozy/
├── .github/workflows/
│   └── cd.yml                  # 자동 빌드 및 배포
├── frontend/
├── backend/
│   ├── docs/                   # 상세 구현 및 테스트 문서
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/likelion/backend/
│   │   │   │   ├── BackendApplication.java
│   │   │   │   ├── HealthCheckController.java
│   │   │   │   ├── domain/
│   │   │   │   │   ├── auth/             # 인증 및 JWT
│   │   │   │   │   ├── user/             # 사용자 정보 및 계정 관리
│   │   │   │   │   ├── lizard/           # 사육 개체
│   │   │   │   │   ├── species/          # 종별 환경 기준
│   │   │   │   │   ├── enclosure/        # 사육장 및 환경 코칭
│   │   │   │   │   ├── concern/          # 사육 고민 항목
│   │   │   │   │   ├── management/       # 사육장 관리 설정
│   │   │   │   │   ├── sensor/           # 센서 및 환경 분석
│   │   │   │   │   ├── carerecord/       # 사육 기록 및 사진
│   │   │   │   │   ├── preadoptionguide/ # 입양 전 가이드
│   │   │   │   │   └── guidebook/        # 가이드북 및 스크랩
│   │   │   │   └── global/
│   │   │   │       ├── config/          # JPA, Security, CORS 설정
│   │   │   │       ├── exception/       # 공통 예외 처리
│   │   │   │       ├── init/            # 초기 데이터 구성
│   │   │   │       ├── response/        # 공통 API 응답
│   │   │   │       ├── security/        # 인증·인가 오류 응답
│   │   │   │       └── util/            # 시간 처리 유틸리티
│   │   │   └── resources/
│   │   │       └── application.yaml
│   │   └── test/java/com/likelion/backend/
│   │       ├── BackendApplicationTests.java
│   │       └── domain/                 # 도메인별 테스트
│   ├── gradle/wrapper/
│   ├── gradlew
│   ├── gradlew.bat
│   ├── build.gradle
│   ├── settings.gradle
│   └── Dockerfile
├── docker-compose.yml
└── README.md
```

도메인별 패키지를 구성하고, 각 도메인의 역할에 따라 Controller, Service, Repository, Entity, DTO를 분리했습니다. 도메인에 따라 일부 계층은 생략되거나 다른 도메인에서 사용됩니다.

## 구현 방식

### 4-1. 도메인 중심의 계층형 아키텍처

```mermaid
flowchart LR
    FE[Frontend] --> API[REST Controller]
    IOT[IoT Sensor] --> API
    API --> S[Service]
    S --> R[Repository]
    R --> DB[(MySQL)]
    S --> FS[사진 파일 저장소]
```

- **Controller**: HTTP 요청 처리, DTO 검증 및 응답 반환
- **Service**: 비즈니스 로직, 소유권 검증 및 트랜잭션 관리
- **Repository**: Spring Data JPA를 이용한 데이터 조회 및 저장
- **Entity**: 데이터베이스 테이블과 객체 간 매핑
- **DTO**: API 요청·응답 데이터 정의 및 엔티티 직접 노출 방지

### 4-2. 인증 및 인가

- 이메일과 비밀번호 기반 로그인 및 BCrypt 비밀번호 해싱
- JWT Access Token을 이용한 Stateless 인증 (유효기간 24시간)
- JWT Filter에서 인증 정보를 처리하고 `@AuthenticationPrincipal`로 사용자 ID 전달
- 로그아웃 시 폐기 토큰의 SHA-256 해시와 만료 시각을 DB에 저장하여 재사용 제한
- 사용자별 사육 개체, 사육장, 사육 기록 및 사진에 대한 소유권 검증
- 계정 및 사육 개체 삭제 시 Soft Delete 적용
- 환경 변수 기반 CORS 허용 출처 설정
- IoT 측정값 수집 API는 JWT 대신 등록된 `X-Device-Id`와 센서·사육장 일치 여부를 검증

### 4-3. IoT 센서 및 환경 분석

센서에서 수집한 온도·습도와 측정 시각을 저장하고 종별 환경 기준 및 측정 이력을 활용해 사육 환경을 분석합니다.

- 온도 -10~60℃, 습도 0~100% 범위 및 미래 측정 시각 검증 (5분 허용 오차)
- 마지막 수신 시각을 기준으로 30분 이상 데이터가 없으면 연결 끊김으로 판단
- 측정값 재수신 시 연결 상태 복구
- 온습도 이력, 온도 패턴, 습도 사이클, 환경 요약 및 관리 제안 제공
- 실제 센서 없이 화면 연동을 검증할 수 있는 가상 센서 기능 제공 (기본 비활성화)

### 4-4. 사육 기록 및 사진 관리

- 공통 기록 엔티티와 유형별 상세 엔티티를 분리하여 기록 유형별 데이터를 관리
- 기록 날짜별 목록, 달력, 월별 변화 및 기록 시점의 환경 정보 제공
- `multipart/form-data` 기반 이미지 업로드 (기록당 최대 3장, jpg/jpeg/png/webp)
- UUID 기반 파일명 생성 및 상대 경로(`imageUrl`) 저장
- JWT 인증과 소유권 검증을 거친 이미지 바이너리 조회
- 기록 삭제 시 관련 상세 데이터와 사진 메타데이터를 함께 삭제하고 DB 커밋 이후 실제 파일 정리
- Docker 볼륨을 사용해 컨테이너 재생성 시 사진 파일 유지

### 4-5. 입양 전 가이드 및 데이터베이스 호환성

- 단계별 가이드와 사용자 체크리스트, 진행 상태 관리
- 7일 환경 사전 점검, 측정 데이터 공백 및 환경 요약 분석
- 필수 체크 항목과 단계 완료 조건 검증
- 체크 상태 중복 저장 방지를 위한 UPSERT 처리: MySQL은 `ON DUPLICATE KEY UPDATE`, H2는 `MERGE INTO ... KEY` 사용
- 실제 연결된 DB 종류를 확인하여 적절한 쿼리 선택

### 4-6. 공통 응답 및 예외 처리

JSON API는 `ApiResponse<T>`를 사용하여 일관된 응답 구조를 제공합니다.

```json
{
  "code": 200,
  "message": "SUCCESS",
  "data": {
    "userId": 1,
    "username": "geckozy"
  }
}
```

`BusinessException`, `ErrorCode`, `GlobalExceptionHandler`를 통해 비즈니스 오류와 공통 예외를 관리합니다.

```json
{
  "code": 404,
  "message": "USER_NOT_FOUND",
  "data": null
}
```

사진 조회 API는 성공 시 JSON 대신 실제 이미지 바이너리를 반환합니다. HTTP 상태와 응답 본문의 `code`는 일부 생성 API에서 다를 수 있으므로 개별 API 명세를 기준으로 확인합니다.

## 주요 API

| Method | Endpoint | 설명 |
|:---:|:---|:---|
| POST | `/auth/signup` | 회원가입 |
| GET | `/auth/check-username` | 아이디 중복 확인 |
| POST | `/auth/login` | 로그인 및 JWT 발급 |
| POST | `/auth/logout` | 로그아웃 |
| GET | `/users/me` | 내 정보 조회 |
| DELETE | `/users/me` | 계정 탈퇴 |
| GET | `/species` | 종 목록 조회 |
| POST / GET | `/lizards` | 개체 등록 및 목록 조회 |
| GET | `/lizards/{lizardId}/home` | 개체별 홈 정보 조회 |
| POST | `/enclosures` | 사육장 등록 |
| POST | `/enclosures/{enclosureId}/sensor` | 센서 연결 |
| POST | `/enclosures/{enclosureId}/sensor/readings` | 센서 측정값 수집 |
| GET | `/enclosures/{enclosureId}/sensor/status` | 센서 연결 상태 조회 |
| GET | `/enclosures/{enclosureId}/environment/coach` | 환경 코칭 조회 |
| POST / GET | `/lizards/{lizardId}/care-records` | 기록 생성 및 날짜별 조회 |
| POST | `/lizards/{lizardId}/care-records/{recordId}/photos` | 기록 사진 첨부 |
| GET | `/uploads/care-records/{filename}` | 기록 사진 조회 |
| DELETE | `/lizards/{lizardId}/care-records/{recordId}` | 기록 삭제 |
| GET | `/species/{speciesId}/pre-adoption-guide` | 입양 전 가이드 조회 |
| POST / GET | `/pre-adoption-guides/{preGuideId}/environment-check` | 환경 점검 시작 및 상태 조회 |
| GET | `/guidebooks/scraps` | 스크랩 목록 조회 |
| GET | `/health` | 서버 상태 확인 |

전체 API는 Swagger UI 및 OpenAPI 문서를 통해 확인할 수 있습니다.

- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

## 배포 및 운영

```mermaid
flowchart TD
    G[GitHub main 브랜치] --> A[GitHub Actions]
    A --> B[Gradle bootJar]
    B --> C[SCP로 JAR 전송]
    C --> D[SSH 서버 접속 및 소스 동기화]
    D --> E[Docker Compose 빌드 및 실행]
    subgraph AWS[AWS 서버]
        E --> F[Spring Boot :8080]
        F --> M[(MySQL 8.0)]
        M --> V1[(mysql-data)]
        F --> V2[(care-record-photos)]
    end
    FE[Client / IoT] --> F
```

`main` 브랜치에 Push하면 GitHub Actions에서 JDK 17 환경으로 실행 가능한 JAR를 빌드하고 SCP로 서버에 전송합니다. SSH를 통해 서버 소스를 동기화한 후 Docker Compose로 백엔드를 재빌드 및 실행합니다.

현재 CD 워크플로우는 `./gradlew clean bootJar -x test`로 빌드하므로 자동 배포와 테스트 실행은 분리되어 있습니다. 배포 전 테스트를 별도로 실행합니다.

## 구현 범위 및 제한

- H2는 테스트 전용이며 운영 데이터는 MySQL에 저장합니다. 현재 설정 파일의 `local` 프로필은 H2를 사용하므로 운영 실행 시 반드시 `prod`를 적용합니다.
- 가이드북 콘텐츠와 스크랩은 현재 메모리 기반 구현입니다. 스크랩은 서버 재시작 시 유지되지 않습니다.
- 사진 파일은 DB가 아닌 Docker 볼륨에 저장하고 DB에는 조회 경로를 저장합니다.
