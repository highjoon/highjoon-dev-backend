# highjoon-dev-backend

[api.highjoon-dev.com](https://api.highjoon-dev.com)

- Java 21, Spring Boot 3.5, Spring Data JPA
- MySQL 8.4, Flyway
- Google Cloud Run, Compute Engine, Cloud Storage, GitHub Actions

## 로컬 개발

DB 접속 정보는 루트의 `application-local.yml`에서 관리 (gitignore)

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/highjoon_dev
    username: root
    password: root
```

```bash
./gradlew bootRun         # http://localhost:8080
./gradlew test            # Testcontainers(mysql:8.4) 사용, DB 설정 불필요
./gradlew spotlessApply   # 포맷
```

## 스키마

- `src/main/resources/db/migration/`의 Flyway 파일이 생성. 스키마 전용
- Hibernate는 `ddl-auto: validate`
- 적용된 파일은 수정하지 않고 새 버전 추가

## 배포

```
main push → GitHub Actions(amd64 빌드) → GHCR → Cloud Run 트래픽 없이 배포 → 확인 후 트래픽 전환
```

- 서비스: Cloud Run us-west1 `highjoon-dev-backend`
- 설정: `deploy/cloudrun/deploy.sh <이미지>`, `DB_HOST` 환경 변수 필요
- 새 리비전 확인에 실패하면 트래픽을 전환하지 않음. 전환 후 확인에 실패하면 이전 리비전으로 복귀

### 인스턴스 유지

Cloud Scheduler 작업 `highjoon-dev-api-keep-warm`이 10분마다 `/api/v1/categories`를 호출해 인스턴스를 실행 상태로 유지함. 첫 응답 시간이 기준 3초를 초과하기 때문임

```bash
gcloud scheduler jobs create http highjoon-dev-api-keep-warm --project highjoon-dev --location us-west1 \
  --schedule '*/10 * * * *' --http-method GET \
  --uri "$(gcloud run services describe highjoon-dev-backend --project highjoon-dev --region us-west1 --format='value(status.url)')/api/v1/categories"
```

### 롤백

리비전 이름을 조회해 지정. `candidate`, `previous` 태그는 배포 중에만 존재함

```bash
gcloud run revisions list --service highjoon-dev-backend --project highjoon-dev --region us-west1
gcloud run services update-traffic highjoon-dev-backend --project highjoon-dev --region us-west1 --to-revisions <리비전 이름>=100
```

## 운영

DB는 Compute Engine `highjoon-dev-backend`의 `/opt/highjoon-dev-infra`에서 `deploy/gce/`로 관리

| 항목 | 내용 |
| ---- | ---- |
| DB   | MySQL 8.4, 설정 원본은 `deploy/gce/compose.yml` |
| 로그 | Cloud Logging |
| 백업 | 매일 03:17 KST mysqldump → Cloud Storage, 7일 보관. 설정 원본은 `deploy/gce/backup/` |
