# gmail-back

Gmail 발송 테스트용 Spring Boot 백엔드. NAS 의 공용 MySQL 컨테이너에 발송 이력을 기록하고,
GitHub Actions 가 main 푸시 시 GHCR 빌드 → NAS SSH 자동 배포한다.

## 스택
- Spring Boot 3.2 / Java 17
- Spring Mail (Gmail SMTP, 발신 계정 1개 + 앱 비밀번호)
- Spring Data JPA + MySQL 8 (NAS 의 `vue_personal_project-backend-db` 컨테이너 공유)
- Docker / GHCR / GitHub Actions

## 엔드포인트
| Method | Path | 설명 |
|---|---|---|
| `GET` | `/health` | 헬스 체크 |
| `POST` | `/api/mail/send` | 메일 발송. body: `{ "to": "...", "subject": "...", "body": "...", "html": false }` |
| `GET` | `/api/mail/logs?page=0&size=20` | 발송 이력 (`mail_log` 테이블 페이지네이션) |

발송 결과는 `mail_log` 테이블에 `PENDING → SENT|FAILED` 로 기록된다.

## 아키텍처 한눈에
```
┌─────────────────┐   POST /api/mail/send   ┌──────────────────────┐
│  gmail-front    │ ──────────────────────▶ │  gmail-back (3221)   │
│  (Vue 3, :3121) │                         │  Spring Boot         │
└─────────────────┘                         └─────┬──────────┬─────┘
                                                  │          │
                                  SMTP(STARTTLS)  │          │ JDBC
                                       ▼          │          ▼
                              smtp.gmail.com:587  │   vue_personal_project
                              (발신 1개 계정)      │   -backend-db (mysql:8)
                                                  │   DB: mail_agent_db
                                                  ▼
                                            영업사원 Gmail 받은편지함
```

영업사원(수신자)은 아무 설정도 필요 없다. 발신용 Gmail **1개** 만 앱 비밀번호 발급해서 시스템에 등록하면, 그 계정으로 모두에게 발송된다.

## 로컬 실행

### 1) NAS MySQL 에 DB/권한 부여 (최초 1회)
NAS SSH 접속 후 공용 MySQL 컨테이너에 root 로 들어가 실행:
```bash
docker exec -it vue_personal_project-backend-db mysql -u root -p
```
```sql
CREATE DATABASE IF NOT EXISTS mail_agent_db
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

GRANT ALL PRIVILEGES ON mail_agent_db.* TO 'hyunchang88'@'%';
FLUSH PRIVILEGES;
```
> `mail_log` 테이블은 Spring Boot 가 처음 기동될 때 JPA `ddl-auto=update` 로 자동 생성한다.

### 2) Gmail 발신 계정 앱 비밀번호 발급 (최초 1회)
1. 발신용 Gmail 계정에 [2단계 인증](https://myaccount.google.com/security) 활성화
2. [앱 비밀번호 발급](https://myaccount.google.com/apppasswords) → 16자리 코드 복사

### 3) `.env` 작성
`.env.example` 복사 후 채우기:
```env
DB_HOST=125.141.20.218
MYSQL_DATABASE=mail_agent_db
MYSQL_USER=hyunchang88
MYSQL_PASSWORD=<NAS MySQL 비번>

GMAIL_USER=발신용계정@gmail.com
GMAIL_APP_PASSWORD=<16자 앱비번>
GMAIL_FROM_NAME=영업알림
```

### 4) 실행
```powershell
.\run-local.ps1
```
또는
```powershell
.\mvnw.cmd spring-boot:run
```

`http://localhost:3221/health` 가 `{"status":"ok","service":"gmail-api"}` 를 응답하면 성공.

### 빠른 발송 테스트
```powershell
curl -X POST http://localhost:3221/api/mail/send `
  -H "Content-Type: application/json" `
  -d '{\"to\":\"본인@gmail.com\",\"subject\":\"test\",\"body\":\"hello\"}'
```

## NAS 배포 (GitHub Actions)

main 브랜치 푸시 → 자동 실행되는 흐름:
1. Docker 이미지 빌드 → `ghcr.io/parkhyunchang/gmail-back:latest` 푸시
2. `docker-compose.yml` 을 NAS `/volume1/docker/gmail-back/` 로 SCP
3. NAS SSH → `docker-compose pull && up -d backend`

### 사전 준비 — GitHub Secrets
리포 Settings → Secrets and variables → Actions:
| Name | 값 |
|---|---|
| `NAS_HOST` | `125.141.20.218` (또는 DDNS) |
| `NAS_USER` | `hyunchang88` |
| `NAS_SSH_PASSWORD` | NAS SSH 비밀번호 |
| `GHCR_PAT` | `read:packages` 권한 GitHub PAT |

### 사전 준비 — NAS 디렉토리 + `.env`
SSH 접속 후:
```bash
mkdir -p /volume1/docker/gmail-back/logs
cd /volume1/docker/gmail-back
vi .env
```

NAS 의 `.env` 내용 (로컬 `.env` 와 거의 동일, `DB_HOST` 만 빼면 됨 — docker-compose 가 컨테이너 안에서 `172.17.0.1` 로 강제):
```env
MYSQL_DATABASE=mail_agent_db
MYSQL_USER=hyunchang88
MYSQL_PASSWORD=<NAS MySQL 비번>
GMAIL_USER=발신용계정@gmail.com
GMAIL_APP_PASSWORD=<16자 앱비번>
GMAIL_FROM_NAME=영업알림
```

### 사전 준비 — 방화벽
DSM → 제어판 → 외부 액세스 / 방화벽: **3221** 포트 개방 (외부에서 API 호출이 필요한 경우)

### 배포 후 확인
```bash
curl http://125.141.20.218:3221/health
# → {"status":"ok","service":"gmail-api"}

# 컨테이너 로그
docker logs -f gmail_backend
```

## 디렉토리 구조
```
gmail-back/
├── src/main/java/com/hyunchang/gmail/
│   ├── GmailApplication.java
│   ├── config/         # WebConfig(CORS), GlobalExceptionHandler
│   ├── controller/     # HealthController, MailController
│   ├── dto/            # SendMailRequest/Response
│   ├── entity/         # MailLog
│   ├── repository/     # MailLogRepository
│   └── service/        # MailService (SMTP 발송 + DB 기록)
├── src/main/resources/
│   ├── application.yml         # 공통(profile=local 기본)
│   ├── application-local.yml   # 로컬 실행 — DB_HOST 환경변수로 지정
│   ├── application-docker.yml  # 컨테이너 — DB_HOST=172.17.0.1 강제
│   └── logback-spring.xml
├── db/schema.sql               # NAS MySQL 최초 셋업용 (참고)
├── Dockerfile                  # multi-stage build (maven → JRE)
├── docker-compose.yml          # NAS 배포용
├── .env.example
└── .github/workflows/deploy.yml
```

## 관련 프로젝트
- [gmail-front](../gmail-front) — 발송/이력 화면 (Vue 3)
