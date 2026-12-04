# Backend 실행 및 테스트

[프로젝트 README](../../README.md) · [상세 구현](IMPLEMENTATION.md)

## 1. 실행 환경

실제 서비스는 AWS의 MySQL 8.0을 사용합니다. H2는 테스트 전용입니다. 소스의 기본 `local` 프로필은 H2이므로 실제 서비스 실행에는 `prod` 프로필을 사용합니다. Docker Compose는 `SPRING_PROFILES_ACTIVE=prod`를 지정합니다.

JDK 17, Docker 및 Docker Compose가 필요합니다. 프로젝트 루트에 `.env` 파일을 생성하고 환경에 맞는 값을 설정합니다.

```dotenv
DB_USERNAME=geckozy_user
DB_PASSWORD=<your-db-password>
MYSQL_ROOT_PASSWORD=<your-root-password>
JWT_SECRET=<your-secure-jwt-secret>
CORS_ALLOWED_ORIGINS=http://localhost:3000,http://localhost:5173
MOCK_SENSOR_ENABLED=false
MOCK_SENSOR_ENCLOSURE_IDS=
```

JWT 서명에 사용할 충분히 긴 비밀키와 실제 서비스의 프론트엔드 출처를 설정합니다. 실제 비밀번호와 비밀키는 Git에 커밋하지 않습니다.

프로젝트 루트에서 실행합니다.

```bash
cd backend
./gradlew clean bootJar
cd ..
docker compose up -d --build
```

```bash
docker compose ps
docker compose logs -f backend
curl http://localhost:8080/health
```

| 항목 | 설정 |
|:---|:---|
| Profile | `prod` |
| Database | MySQL 8.0 (`geckozy`) |
| DDL | `update` |
| Backend container | `geckozy-backend` |
| MySQL container | `geckozy-mysql` |
| DB volume | `mysql-data` |
| Photo volume | `care-record-photos` |
| Photo directory | `/app/uploads/care-records` |

MySQL 초기화가 완료된 후 백엔드 연결 상태를 확인합니다. 데이터 보존이 필요한 경우 `docker compose down -v`를 실행하지 않습니다.

Windows에서는 `./gradlew` 대신 `.\gradlew.bat`를 사용합니다.

## 2. 자동화 테스트

```bash
cd backend
./gradlew clean test
```

Windows PowerShell:

```powershell
cd backend
.\gradlew.bat clean test
```

테스트 결과는 `backend/build/reports/tests/test/index.html`에서 확인할 수 있습니다.

| 테스트 구분 | 주요 검증 내용 |
|:---|:---|
| 애플리케이션 | Spring Context 로딩 |
| Controller | MockMvc 기반 요청·응답 및 HTTP 상태 검증 |
| Service | 비즈니스 로직 및 예외 처리 검증 |
| 사육 기록 | 기록 생성·조회, 사진 첨부, 환경 정보 및 월별 변화 관련 테스트 |
| 사육장·종 | 환경 관리 제안 및 종별 환경 기준 조회 |
| 가이드북 | 페이지 조회 및 스크랩 관련 테스트 |
| 입양 전 가이드 | 체크 저장, 단계 완료, 진행 상태, 환경 점검, 동시성 및 DB별 UPSERT 처리 |

테스트용 H2는 MySQL 호환 모드와 `create-drop`을 사용합니다. 운영 MySQL 데이터에 연결하지 않도록 테스트 실행 환경에서 `SPRING_PROFILES_ACTIVE=prod`를 지정하지 않습니다. H2 통과만으로 MySQL 동작을 보장하지 않으므로 MySQL 환경에서도 통합 테스트를 수행합니다.

특정 테스트 실행 예시:

```bash
./gradlew test --tests '*CareRecordServiceTest'
./gradlew test --tests '*PreAdoptionGuide*Test'
```

## 3. Postman 통합 테스트

Postman 환경 변수 `baseUrl`을 `http://localhost:8080` 또는 배포 서버 주소로 설정합니다.

**회원가입 — POST `{{baseUrl}}/auth/signup`**

```json
{
  "username": "testuser123",
  "email": "testuser123@example.com",
  "password": "Test1234!",
  "passwordConfirm": "Test1234!"
}
```

**로그인 — POST `{{baseUrl}}/auth/login`**

```json
{
  "email": "testuser123@example.com",
  "password": "Test1234!"
}
```

로그인 응답의 `data.accessToken`을 환경 변수 `accessToken`에 저장합니다. Postman의 로그인 요청 Tests 또는 Post-response 스크립트에 다음 코드를 추가할 수 있습니다.

```javascript
if (pm.response.code === 200) {
    pm.environment.set("accessToken", pm.response.json().data.accessToken);
}
```

**내 정보 조회 — GET `{{baseUrl}}/users/me`**

Authorization 탭에서 Bearer Token을 선택하고 `{{accessToken}}`을 입력합니다. Body는 사용하지 않습니다.

```json
{
  "code": 200,
  "message": "SUCCESS",
  "data": {
    "userId": 1,
    "username": "testuser123"
  }
}
```

**주요 통합 테스트 시나리오**

| 시나리오 | 확인 항목 |
|:---|:---|
| 인증 | 회원가입 → 로그인 → 내 정보 조회 → 로그아웃, 토큰 누락 및 무효 토큰 차단 |
| 개체 및 사육장 | 개체 등록 → 사육장 등록 → 홈 조회 → 정보 수정 |
| 센서 | 센서 연결 → 측정값 수집 → 상태 및 환경 분석 조회, 잘못된 기기 ID·측정값 차단 |
| 사육 기록 | 기록 생성 → 사진 첨부 → 상세·사진 조회 → 기록 삭제 |
| 사진 권한 | 토큰 없는 요청 401, 타 사용자 및 삭제된 사진 조회 404 |
| 입양 전 가이드 | 단계 조회 → 체크 저장 → 환경 점검 → 완료 조건 검증 |
| 운영 환경 | MySQL 연결, 서버 헬스 체크, 컨테이너 재생성 후 데이터 및 사진 유지 여부 |

사진 첨부 요청은 `multipart/form-data`의 `file` 필드에 이미지 파일을 지정합니다. 사진 조회 시 반환된 `imageUrl`을 서버 Base URL에 연결하고 Bearer Token을 전달합니다.

### 개체 및 사육장 등록

이후 요청은 별도 표시가 없는 경우 Bearer Token `{{accessToken}}`을 사용합니다. `GET /species`에서 실제 종 ID를 확인하고 `speciesId` 변수에 저장합니다.

`POST /lizards` (JSON)

```
{
  "speciesId": {{speciesId}},
  "name": "테스트 게코",
  "birthDateUnknown": true,
  "gender": "FEMALE",
  "characterColor": "GREEN",
  "sizeWeightUnknown": true
}
```

응답의 `data.lizardId`를 저장합니다.

`POST /enclosures` (JSON)

```
{
  "lizardId": {{lizardId}},
  "width": 45,
  "height": 60,
  "depth": 45,
  "material": "GLASS",
  "ventilation": "BOTH"
}
```

응답의 `data.enclosureId`를 저장하고 `GET /lizards/{{lizardId}}/home`으로 연결 정보를 확인합니다.

### 센서 연결 및 측정값 수집

`POST /enclosures/{{enclosureId}}/sensor` (JWT 인증)

```json
{"deviceIdentifier":"test-device-001"}
```

응답의 `data.sensorId`를 저장합니다.

`POST /enclosures/{{enclosureId}}/sensor/readings` (No Auth, Header `X-Device-Id: test-device-001`)

```
{
  "sensorId": {{sensorId}},
  "temperature": 27.1,
  "humidity": 68.2
}
```

측정 시각을 생략하면 서버 수신 시각을 사용합니다. 정상 수집 후 JWT를 사용해 `/enclosures/{{enclosureId}}/sensor/status`, `/enclosures/{{enclosureId}}/environment/coach`를 조회합니다. 기기 ID 불일치와 습도 101% 등 범위 밖 입력도 검증합니다.

### 사육 기록 및 사진

`POST /lizards/{{lizardId}}/care-records` (JSON)

```json
{
  "recordType": "OTHER",
  "recordedAt": "2026-12-04T10:00:00",
  "memo": "테스트 기록",
  "typeDetail": {"extraType": "OTHER"}
}
```

기록 시각은 테스트 시점에 맞게 변경합니다. HTTP 201 응답의 `data.recordId`를 저장합니다.

| Method | 요청 | 검증 |
|:---|:---|:---|
| POST | `/lizards/{{lizardId}}/care-records/{{recordId}}/photos` | form-data `file`에 이미지 지정, HTTP 201 및 imageUrl 확인 |
| GET | `/lizards/{{lizardId}}/care-records/{{recordId}}` | 기록 상세와 사진 경로 확인 |
| GET | `{{imageUrl}}` (baseUrl 뒤에 상대 경로 연결) | JWT 포함 시 200 및 이미지 바이너리 확인 |
| GET | 동일 사진 경로 | 토큰 없음 401, 다른 사용자 토큰 404 |
| DELETE | `/lizards/{{lizardId}}/care-records/{{recordId}}` | 200, 이후 기록 및 사진 조회 404 |

네 번째 사진 첨부는 400 `PHOTO_LIMIT_EXCEEDED`를 기대합니다. 삭제는 테스트용 기록에만 수행합니다.

### 입양 전 가이드

`GET /species/{{speciesId}}/pre-adoption-guide`에서 가이드 ID를 확인한 뒤 아래 경로의 `preGuideId`에 사용합니다.

- `GET /pre-adoption-guides/{preGuideId}/steps/{stepNumber}`: 체크 항목 ID 확인
- `PUT /pre-adoption-guides/{preGuideId}/checks/{stepNumber}`: `{"checks":[{"checkItemId":1,"checked":true}]}` (실제 ID로 교체)
- `PATCH /pre-adoption-guides/{preGuideId}/progress`: `{"completedStep":1}` (필수 체크 완료 후)
- `POST /pre-adoption-guides/{preGuideId}/environment-check`: 환경 점검 시작
- `GET /pre-adoption-guides/{preGuideId}/environment-check`: 진행 상태 조회
- `GET /pre-adoption-guides/{preGuideId}/environment-check/summary`: 환경 요약 확인
- `POST /pre-adoption-guides/{preGuideId}/complete`: 최종 완료 조건 검증

7일 점검은 실제 경과 시간과 데이터 조건을 충족해야 하며, 완료 조건의 자동화 검증은 관련 Gradle 테스트를 활용합니다.

## 4. 가상 센서 테스트

실제 IoT 기기 없이 환경 분석 및 프론트엔드 연동을 테스트할 경우 `MOCK_SENSOR_ENABLED=true`로 설정하고 서버를 실행합니다.

```http
POST /test/enclosures/{enclosureId}/sensor/mock-data?hours=24
Authorization: Bearer {accessToken}
```

최근 1~72시간 범위의 가상 측정값을 10분 간격으로 생성합니다. 기존 측정 데이터에 영향을 줄 수 있으므로 테스트 전용 사육장에서만 사용하고 운영 환경에서는 비활성화합니다.

수동 생성 API는 지정 시간 범위의 기존 측정값을 삭제한 뒤 재생성하므로 운영 데이터에는 사용하지 않습니다.

## 5. 운영 확인

- 통합 테스트 완료 및 AWS/MySQL 정상 작동은 프로젝트의 확인된 진행 현황입니다.
- 위 요청 예시는 재현용 테스트 절차이며 모든 예시를 새로 실행한 결과 보고서는 아닙니다.
- 배포 워크플로우는 `-x test`를 사용하므로 배포 전 별도로 테스트합니다.
- 운영 환경에서 삭제·가상 센서 테스트를 수행하지 않습니다.
