# gmail-back

Gmail 발송 테스트용 Spring Boot 백엔드. NAS에 docker-compose 로 배포되며
GitHub Actions 가 main 푸시 시 GHCR 빌드 → NAS SSH 배포까지 자동화한다.

## 스택
- Spring Boot 3.2 / Java 17
- Spring Mail (SMTP, Gmail 앱 비밀번호 사용)
- Spring Data JPA + MySQL (NAS 호스트의 MySQL)

## 엔드포인트
- `GET  /health` — 헬스 체크
- `POST /api/mail/send` — 메일 발송  
  `{ "to": "...", "subject": "...", "body": "...", "html": false }`
- `GET  /api/mail/logs?page=0&size=20` — 발송 이력 조회

## 로컬 실행
1. **NAS MySQL 에 DB/계정 생성** — [db/schema.sql](db/schema.sql) 을 NAS MySQL 에 1회 실행
   ```bash
   # NAS SSH 접속 후
   mysql -u root -p < /path/to/schema.sql
   # (또는 phpMyAdmin / Workbench 로 실행)
   ```
2. **NAS MySQL 외부 접속 허용 확인**
   - Synology DSM → 제어판 → 외부 액세스 / 방화벽 에서 3306 포트 개방
   - MariaDB/MySQL 설정에서 `bind-address` 가 `0.0.0.0` 인지 확인
3. **Gmail 앱 비밀번호 발급** — 2단계 인증 활성화 후 [발급](https://myaccount.google.com/apppasswords)
4. **`.env` 작성** — `.env.example` 복사 후
   - `DB_HOST=125.141.20.218` (NAS IP)
   - `MYSQL_DATABASE`, `MYSQL_USER`, `MYSQL_PASSWORD` — schema.sql 에서 만든 값
   - `GMAIL_USER`, `GMAIL_APP_PASSWORD` 채우기
5. **실행**
   ```powershell
   .\run-local.ps1   # 또는 mvnw.cmd spring-boot:run
   ```

## NAS 배포
GitHub Actions 가 자동 수행. 최초 1회만 NAS 의 `/volume1/docker/gmail-back/.env` 를 수동 생성.

### 필요한 GitHub Secrets
- `NAS_HOST`, `NAS_USER`, `NAS_SSH_PASSWORD`
- `GHCR_PAT` — packages:read 권한이 있는 PAT (NAS 에서 pull 용)

### NAS 최초 셋업
```bash
mkdir -p /volume1/docker/gmail-back/logs
cd /volume1/docker/gmail-back
# .env 작성 (.env.example 참고)
```
