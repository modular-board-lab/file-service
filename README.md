# file-service

Kotlin + Spring Boot 기반 공통 파일 관리 서비스입니다. 여러 도메인 서비스가 파일 바이너리를 직접 저장하지 않고 `fileId`만 참조할 수 있도록 파일 업로드, 다운로드, 메타데이터 조회, soft delete를 제공합니다.

## 실행

```bash
docker compose up -d
./gradlew bootRun
```

기본 포트는 `8083`입니다. 로컬 프로필은 MySQL `localhost:3308/file_db`와 로컬 디스크 저장소 `./uploads`를 사용합니다. DB 접속 정보는 `FILE_SERVICE_DB_URL`, `FILE_SERVICE_DB_USERNAME`, `FILE_SERVICE_DB_PASSWORD` 환경 변수로 조정할 수 있습니다.

## API

### 파일 업로드

```bash
curl -X POST http://localhost:8083/files \
  -H "X-User-Id: 1" \
  -H "X-User-Roles: USER" \
  -F "file=@sample.png"
```

응답:

```json
{
  "fileId": 1,
  "originalName": "sample.png",
  "contentType": "image/png",
  "size": 12345,
  "downloadUrl": "/files/1/download"
}
```

### 메타데이터 조회

```bash
curl http://localhost:8083/files/1
```

`DELETED` 상태 파일은 404로 응답합니다.

### 다운로드

```bash
curl -OJ http://localhost:8083/files/1/download
```

응답은 실제 파일 바이너리이며 `Content-Disposition: attachment`를 사용합니다.

### 삭제

```bash
curl -X DELETE http://localhost:8083/files/1 \
  -H "X-User-Id: 1" \
  -H "X-User-Roles: USER"
```

업로더 본인 또는 `ADMIN` 역할만 삭제할 수 있습니다. 삭제는 물리 파일 삭제가 아니라 `FileStatus.DELETED` soft delete로 처리합니다.

## 설정

```yaml
file:
  storage:
    type: local
    local-root-path: ./uploads
    max-file-size: 10MB
    allowed-content-types:
      - image/png
      - application/pdf
    allowed-extensions:
      - png
      - pdf
```

현재 구현은 `StorageService` 인터페이스와 `LocalStorageService` 구현으로 분리되어 있습니다. 추후 S3 또는 MinIO를 도입할 때 같은 인터페이스를 구현하는 저장소 어댑터를 추가하면 됩니다.

## 보안 메모

JWT 검증은 file-service가 아니라 api-gateway의 책임입니다. file-service는 gateway가 전달한 `X-User-Id`, `X-User-Roles`, `X-Request-Id` 헤더만 읽습니다. 운영 환경에서는 외부 사용자가 file-service에 직접 접근해 `X-User-*` 헤더를 조작할 수 없도록 반드시 Gateway 뒤에서만 접근 가능하게 네트워크를 제한해야 합니다.

1차 구현에서 `GET /files/{fileId}`와 `GET /files/{fileId}/download`는 공개 조회입니다. 파일별 접근 권한이 필요해지면 `file_shares` 같은 공유/권한 테이블을 추가해 소유자, 대상 사용자, 대상 역할, 만료 시간 등을 관리할 수 있습니다.

## 확인

```bash
curl http://localhost:8083/actuator/health
curl http://localhost:8083/v3/api-docs
./gradlew test
```
