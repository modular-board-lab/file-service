Kotlin + Spring Boot로 MSA 환경을 가정한 file-service 프로젝트를 구축해줘.

현재 상황:
- board-service가 존재한다.
    - 게시판/게시글/댓글 기능을 담당한다.
    - 현재는 공개 조회 API 중심으로 구현되어 있다.
- auth-service가 존재한다.
    - 회원가입, 로그인, Access Token, Refresh Token 발급을 담당한다.
- api-gateway가 존재한다.
    - /auth/** → auth-service
    - /boards/**, /posts/** → board-service
    - JWT 검증 후 downstream 서비스에 X-User-* 헤더를 전달할 예정이다.
- 이번 단계에서는 file-service를 새로 만든다.

목표:
- file-service는 여러 도메인 서비스에서 공통으로 사용할 수 있는 파일 관리 서비스다.
- 게시글 첨부파일뿐 아니라 추후 프로필 이미지, 공지 첨부파일, 문의 첨부파일 등에도 재사용 가능하게 만든다.
- file-service는 파일 업로드, 다운로드, 메타데이터 조회, 삭제를 담당한다.
- board-service는 파일 바이너리를 직접 저장하지 않고, file-service가 발급한 fileId만 참조한다.
- 이번 1차 구현에서는 S3/MinIO를 사용하지 않고 로컬 디스크 저장소를 사용한다.
- 추후 S3/MinIO로 교체하기 쉽도록 StorageService 인터페이스를 분리한다.

기술 스택:
- Kotlin
- Spring Boot 3.x
- Gradle Kotlin DSL
- Spring Web
- Spring Data JPA
- Validation
- MySQL
- Actuator
- DevTools

서비스 포트:
- api-gateway: 8081
- board-service: 8080
- auth-service: 8082
- file-service: 8083

구현 범위:
1. 파일 업로드
2. 파일 다운로드
3. 파일 메타데이터 조회
4. 파일 삭제 처리
5. 로컬 디스크 저장
6. 파일 메타데이터 DB 저장
7. Gateway가 전달하는 X-User-Id를 uploaderId로 저장
8. 공통 예외 처리
9. README.md 작성
10. docker-compose.yml로 MySQL 실행 구성

초기 API:
- POST /files
- GET /files/{fileId}
- GET /files/{fileId}/download
- DELETE /files/{fileId}

API 상세:

1. POST /files
   Request:
- multipart/form-data
- file: MultipartFile

Header:
- X-User-Id: 1
- X-User-Roles: USER
- X-Request-Id: optional

Response:
{
"fileId": 1,
"originalName": "sample.png",
"contentType": "image/png",
"size": 12345,
"downloadUrl": "/files/1/download"
}

요구사항:
- X-User-Id가 없으면 401 또는 400으로 처리한다.
- 파일이 비어 있으면 400으로 처리한다.
- 파일 크기 제한을 둔다.
- 기본 최대 크기는 10MB로 설정한다.
- 허용 확장자 또는 MIME 타입은 설정으로 관리한다.
- 저장 파일명은 UUID 기반으로 생성한다.
- 원본 파일명과 저장 파일명을 분리한다.
- 파일 저장 후 files 테이블에 메타데이터를 저장한다.

2. GET /files/{fileId}
   Response:
   {
   "fileId": 1,
   "originalName": "sample.png",
   "contentType": "image/png",
   "size": 12345,
   "status": "ACTIVE",
   "uploaderId": 1,
   "downloadUrl": "/files/1/download"
   }

요구사항:
- 파일 메타데이터만 반환한다.
- DELETED 상태 파일은 404로 처리한다.

3. GET /files/{fileId}/download
   Response:
- 실제 파일 바이너리 반환

요구사항:
- 파일 메타데이터 조회
- DELETED 상태면 404
- 로컬 저장소에서 파일을 읽어 Resource로 반환
- Content-Disposition 헤더를 attachment로 설정
- 원본 파일명을 다운로드 파일명으로 사용
- contentType을 가능한 경우 응답에 반영

4. DELETE /files/{fileId}
   Header:
- X-User-Id: 1
- X-User-Roles: USER

Response:
- 204 No Content

요구사항:
- uploaderId와 요청 사용자 ID가 같으면 삭제 가능
- X-User-Roles에 ADMIN이 있으면 삭제 가능
- 아니면 403
- 물리 삭제하지 말고 FileStatus.DELETED로 soft delete 처리한다.
- 실제 로컬 파일 삭제는 1차 구현에서는 하지 않아도 된다.
- 필요하면 추후 배치로 정리할 수 있게 TODO 주석을 남긴다.

도메인 모델:

FileMetadata
- id: Long
- originalName: String
- storedName: String
- contentType: String
- size: Long
- storagePath: String
- uploaderId: Long
- status: FileStatus
- createdAt: LocalDateTime
- updatedAt: LocalDateTime

FileStatus:
- ACTIVE
- DELETED

패키지 구조:
```
com.dbwp031.fileservice
├─ FileServiceApplication.kt
├─ file
│  ├─ controller
│  │  └─ FileController.kt
│  ├─ service
│  │  └─ FileService.kt
│  ├─ domain
│  │  ├─ FileMetadata.kt
│  │  └─ FileStatus.kt
│  ├─ repository
│  │  └─ FileMetadataRepository.kt
│  └─ dto
│     ├─ FileUploadResponse.kt
│     └─ FileMetadataResponse.kt
├─ storage
│  ├─ StorageService.kt
│  ├─ LocalStorageService.kt
│  ├─ StoredFile.kt
│  └─ StorageProperties.kt
├─ common
│  ├─ exception
│  │  ├─ ErrorCode.kt
│  │  ├─ BusinessException.kt
│  │  ├─ NotFoundException.kt
│  │  └─ GlobalExceptionHandler.kt
│  └─ security
│     ├─ UserContext.kt
│     ├─ CurrentUser.kt
│     ├─ CurrentUserArgumentResolver.kt
│     ├─ SecurityHeaderNames.kt
│     └─ WebConfig.kt
└─ config
└─ FileUploadConfig.kt
```

중요:
- common/security 패키지는 나중에 common-security-lib로 분리할 수 있게 작성한다.
- JWT 검증은 file-service에서 하지 않는다.
- JWT 검증은 api-gateway의 책임이다.
- file-service는 Gateway가 전달한 X-User-* 헤더만 읽는다.
- 단, 외부에서 file-service를 직접 호출하면 X-User-* 헤더를 조작할 수 있으므로, README에 “운영 환경에서는 Gateway 뒤에서만 접근 가능하게 해야 한다”고 명시한다.

UserContext:
- userId: Long
- roles: List<String>
- requestId: String?

@CurrentUser:
- Controller 파라미터에서 현재 사용자 정보를 주입받기 위한 어노테이션

CurrentUserArgumentResolver:
- X-User-Id를 Long으로 파싱
- X-User-Roles를 comma separated list로 파싱
- X-Request-Id를 읽음
- X-User-Id가 필요한 API에서 없으면 예외 처리

주의:
- GET /files/{fileId}, GET /files/{fileId}/download는 1차 구현에서는 공개 조회로 둘 수 있다.
- POST /files, DELETE /files/{fileId}는 X-User-Id가 필요하다.
- 추후 파일별 접근 권한이 필요하면 file_shares 같은 테이블을 추가할 수 있게 README에 확장 계획을 적어줘.

application.yml 예시:
server:
port: 8083

spring:
application:
name: file-service
datasource:
url: jdbc:mysql://localhost:3308/file_db
username: file
password: file
jpa:
hibernate:
ddl-auto: create
properties:
hibernate:
format_sql: true
servlet:
multipart:
max-file-size: 10MB
max-request-size: 10MB

file:
storage:
type: local
local-root-path: ./uploads
max-size-bytes: 10485760
allowed-content-types:
- image/png
- image/jpeg
- image/gif
- application/pdf
- text/plain

management:
endpoints:
web:
exposure:
include: health,info

docker-compose.yml:
- MySQL 8
- port 3308:3306
- database: file_db
- username: file
- password: file

예외 처리:
- 파일 없음: 404
- 비어 있는 파일: 400
- 파일 크기 초과: 400 또는 413
- 허용되지 않은 MIME 타입: 400
- 사용자 컨텍스트 없음: 401
- 삭제 권한 없음: 403
- 저장소 오류: 500

공통 에러 응답:
{
"code": "FILE_NOT_FOUND",
"message": "파일을 찾을 수 없습니다."
}

아직 구현하지 말 것:
- S3 연동
- MinIO 연동
- 바이러스 검사
- 이미지 리사이징
- 썸네일 생성
- Presigned URL
- Kafka 이벤트 발행
- board-service와 직접 연동
- post_attachments 테이블
- 파일 공유 권한 테이블
- 복잡한 ACL
- Kubernetes

README.md에 포함할 내용:
1. 프로젝트 목적
2. MSA에서 file-service의 책임
3. board-service와의 관계
    - board-service는 fileId만 참조한다.
    - file-service는 파일 바이너리와 메타데이터를 관리한다.
4. 실행 방법
5. docker-compose로 DB 실행하는 방법
6. API 테스트 curl 예시
7. api-gateway 라우팅 추가 예시
8. 추후 확장 계획
    - S3/MinIO StorageService 구현체 추가
    - file_shares 기반 접근 권한
    - post_attachments와 board-service 연동
    - Kafka 이벤트 발행
    - common-security-lib 분리

api-gateway에 추가할 라우팅 예시도 README에 적어줘:
spring:
cloud:
gateway:
routes:
- id: file-service
uri: ${services.file-service.url:http://localhost:8083}
predicates:
- Path=/files/**

services:
file-service:
url: http://localhost:8083

검증 방법:
1. docker compose up -d 로 file DB 실행
2. file-service 실행
3. GET http://localhost:8083/actuator/health 호출 시 UP 확인
4. POST /files로 파일 업로드
    - X-User-Id: 1
    - X-User-Roles: USER
5. GET /files/{fileId}로 메타데이터 조회
6. GET /files/{fileId}/download로 다운로드 확인
7. DELETE /files/{fileId}로 삭제 확인
8. 삭제 후 GET /files/{fileId}는 404 확인

구현 전에 먼저 간단한 구현 계획을 설명하고, 그다음 파일을 생성/수정해줘.
구현 완료 후에는 생성된 주요 파일, 실행 방법, 테스트 방법을 요약해줘.