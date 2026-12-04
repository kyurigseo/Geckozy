
<div align="center">

# 🦎 Geckozy 게코지


도마뱀이 편안하게 지낼 수 있는 환경을 만들어주는  
스마트 사육장 코치 서비스

<br>

<img src="https://capsule-render.vercel.app/api?type=waving&color=8DBB9B&height=180&section=header&text=Geckozy&fontSize=60&fontColor=FFFFFF&animation=fadeIn&fontAlignY=40&desc=Smart%20Care%20for%20Your%20Gecko&descAlignY=65&descSize=18" width="100%">

</div>

<br>

## 1. 서비스 소개

### 도마뱀을 위한 스마트 사육장 코치

도마뱀을 처음 키우는 사육자가 입양 전 적절한 사육환경을 준비하고, 입양 후에는 IoT 센서를 통해 사육장의 온도, 습도와 조명을 지속적으로 관리할 수 있도록 돕는 스마트 케어 서비스입니다.

키우는 종과 사육 환경을 기준으로 현재 환경이 적절한지 알려주고, 필요한 관리 행동을 제안합니다.

장기적으로는 사육환경 데이터와 먹이, 탈피, 배변, 체중 등의 기록을 함께 축적하여 병원 진료 시 활용할 수 있는 케어 데이터로 확장하고자 합니다.

<br>

## 2. 서비스명

<div align="center">

### Gecko + Cozy

도마뱀이 편안하게 지낼 수 있는 환경을 만들어준다.

<br>

<img src="https://img.shields.io/badge/Gecko-도마뱀-8DBB9B?style=for-the-badge&labelColor=355C4A">
<img src="https://img.shields.io/badge/Cozy-편안함-D6E8D5?style=for-the-badge&labelColor=355C4A">

</div>

<br>

## 3. 타겟 유저

### 1차 타겟

- 크레스티드 게코, 레오파드 게코 등 도마뱀을 처음 입양하거나 사육 경험이 많지 않은 초보 사육자
- 종에 맞는 온도·습도·조명 환경을 어떻게 구성해야 하는지 어려움을 느끼는 사용자
- 학교·직장·외출 등으로 사육장을 계속 확인하기 어려운 사용자
- 인터넷과 커뮤니티에 흩어진 사육 정보를 반복적으로 찾아보는 사용자

### 확장 타겟

- 여러 개체 또는 여러 사육장을 관리하는 도마뱀 사육자

<br>

## 4. 주요 기능

- **입양 전 준비**: 종별 사육 환경 가이드, 단계별 체크리스트 및 7일 환경 사전 점검
- **사육 개체 및 사육장 관리**: 개체별 정보, 사육장 구성 및 관리 설정
- **IoT 환경 모니터링**: 온도·습도 수집, 연결 상태, 환경 변화 및 관리 제안
- **사육 기록**: 먹이, 체중, 탈피, 배변, 청소, 이상 행동 등의 기록과 사진 관리
- **가이드북**: 사육 정보 조회 및 스크랩
- **회원 관리**: 회원가입, 로그인, 내 정보 조회 및 계정 탈퇴

<br>

## 5. 기술 스택

| 구분 | 기술 |
|:---:|:---:|
| Frontend |  |
| Backend | Java 17, Spring Boot 4.1.1, Spring Data JPA, Spring Security, JWT, Gradle, Swagger |
| Database | MySQL 8.0 (운영), H2 (테스트 전용) |
| IoT |  |
| Deployment | AWS, Docker, Docker Compose, GitHub Actions (Backend) |

<br>

## 6. 팀원

| 담당 | 이름 |
|:---:|:---:|
| 기획/디자인 | 원인수 |
| 프론트엔드 | 장유나, 조연우, 최서영 |
| 백엔드 | 박경서, 오아름, 윤예린 |
<br>

## 7. 프로젝트 구조

```text
Geckozy/
├── .github/workflows/cd.yml
├── frontend/
├── backend/
│   ├── src/main/
│   ├── src/test/
│   ├── docs/
│   ├── build.gradle
│   └── Dockerfile
├── docker-compose.yml
└── README.md
```

<br>

## 8. 실행 방법

### Frontend

```bash

```

### Backend

JDK 17, Docker 및 Docker Compose가 필요합니다. 프로젝트 루트에 `.env` 파일을 준비한 뒤 실행합니다. 환경 변수 설정은 [백엔드 실행 및 테스트 가이드](backend/docs/TESTING.md)를 참고해 주세요.

```bash
cd backend
./gradlew clean bootJar
cd ..
docker compose up -d --build
```

- Health Check: `http://localhost:8080/health`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- 자동화 테스트: `backend/`에서 `./gradlew clean test` 실행

실제 서비스는 MySQL을 사용하며, H2는 테스트 전용입니다.

<br>

## 9. 프로젝트 미리보기

<div align="center">

<!-- 프로젝트 대표 이미지 -->

<img src="" width="80%">

</div>

<br>

## 10. 프로젝트 기간

- 시작일: 2026.09.01
- 종료일:

<br>

## 11. Backend

### 백엔드 아키텍처

```mermaid
flowchart LR
    Client[Client] --> API[Spring Boot REST API]
    Sensor[IoT Sensor] --> API
    API --> Service[Service]
    Service --> JPA[Spring Data JPA]
    JPA --> DB[(MySQL 8.0)]
    Service --> Files[(사진 저장 볼륨)]
```

도메인별 Controller, Service, Repository, Entity, DTO를 분리하여 요청 처리, 비즈니스 로직 및 데이터 접근의 책임을 구분했습니다. JWT 인증과 사용자 소유권 검증을 적용하고, 센서 측정값은 등록된 기기 식별자를 검증하여 수집합니다.

### 구현 및 테스트 문서

| 문서 | 내용 |
|:---|:---|
| [백엔드 상세 구현](backend/docs/IMPLEMENTATION.md) | 패키지 구조, 인증, 환경 분석, 기록·사진, 입양 전 가이드, 주요 API 및 배포 |
| [백엔드 실행 및 테스트](backend/docs/TESTING.md) | MySQL 실행 설정, H2 자동화 테스트, Postman 통합 테스트 및 가상 센서 |

### 개발 및 운영 현황

- 통합 테스트 완료
- AWS 서버에서 MySQL 기반 백엔드 정상 작동
- GitHub Actions 기반 자동 배포 및 Docker 볼륨을 통한 데이터 관리

<br>
