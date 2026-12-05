# TripMoa Backend

![Java 17](https://img.shields.io/badge/Java-17-ED8B00)
![Spring Boot 4.0.1](https://img.shields.io/badge/Spring_Boot-4.0.1-6DB33F?logo=springboot&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-Database-4479A1?logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-Data_Store-DC382D?logo=redis&logoColor=white)

TripMoa 백엔드는 여행 워크스페이스의 일정과 구성원, 공동 지출과 정산, 동행 모집과 채팅, 여행기를 관리하는 Spring Boot 서버입니다. React 화면에 REST API와 실시간 채팅을 제공하고, 일정 계산과 텍스트 분류는 [TripMoa AI 서버](../Ai/README.md)에 요청합니다.

[기술 스택](#기술-스택) · [서비스 구조](#서비스-구조) · [주요 기능](#주요-기능) · [요청 처리 흐름](#요청-처리-흐름) · [실시간 통신](#실시간-통신) · [로컬 실행](#로컬-실행) · [대표 API](#대표-api)

## 기술 스택

| 영역 | 기술 | 용도 |
| --- | --- | --- |
| 애플리케이션 | Java 17, Spring Boot 4.0.1, Gradle Wrapper | 백엔드 빌드 및 실행 |
| Web API | Spring MVC, Bean Validation | REST API와 요청 데이터 검증 |
| 인증 | Spring Security, OAuth 2.0 Client, JJWT | Google·Kakao·Naver 로그인 및 JWT 기반 인증 |
| 데이터 | Spring Data JPA, Hibernate, MySQL, Spring Data Redis | 서비스 데이터 저장과 Redis 연동 |
| 실시간 통신 | Spring WebSocket, STOMP | 채팅 연결과 메시지 발행·구독 |
| 문서·상태 확인 | SpringDoc OpenAPI, Spring Boot Actuator | 개발 API 문서와 서버 상태 확인 |
| 테스트·패키징 | JUnit Platform, Spring Security Test, Docker | 테스트 실행과 컨테이너 빌드 |

## 서비스 구조

```mermaid
flowchart LR
    U["React · TripMoa"] -->|"REST / STOMP"| B["Spring Boot"]
    B -->|"OAuth 2.0"| O["Google · Kakao · Naver"]
    B -->|"JPA"| M["MySQL"]
    B --> R["Redis"]
    B -->|"영수증 문자 인식"| C["NAVER OCR"]
    B -->|"일정 계산 · 분류 요청"| A["FastAPI"]
    A -. "모집 태그 후보 조회" .-> B
    classDef core fill:#166534,color:#fff,stroke:#14532d
    class B core
```

## 주요 기능

| 기능 | 백엔드에서 처리하는 일 | 관련 패키지 |
| --- | --- | --- |
| 계정과 여행 공유 | 소셜 로그인, 사용자 정보, 여행 생성 및 초대 링크 관리 | `user`, `security`, `trip` |
| 여행 일정 | 장소 검색, 일정과 항목 관리, AI 서버를 통한 일정 계산 | `place`, `schedule`, `ai` |
| 여행 자료 | 여행 공지 그룹·항목과 바우처 관리 | `notice`, `voucher` |
| 지출과 정산 | 여행 지출, 입금 내역, 정산 설정 관리 및 영수증 자동 채움 | `expense` |
| 동행과 채팅 | 동행 모집글과 신청 관리, 자동 태그 연결, 실시간 채팅 | `mate`, `matetag`, `chat` |
| 여행기와 신고 | 여행기·댓글·이미지·임시 글 관리, 문구 검사, 신고 접수 | `story`, `report` |

### 계정과 여행 워크스페이스

- **계정**은 소셜 로그인과 토큰 갱신, 로그아웃, 이메일 중복 확인, 내 프로필 조회·수정, 연령 인증 및 회원 탈퇴를 제공합니다. 여행 스타일 목록과 본인 제재 상태, 경고 팝업 확인도 조회하거나 처리할 수 있습니다.
- **여행**은 내가 만든 여행과 초대받은 여행 목록, 여행 상세, 생성·수정·삭제 및 공개 여부 변경을 제공합니다.
- **초대와 구성원**은 초대 코드 조회·참여, 초대 설정 변경·코드 재발급, 멤버 추가·목록 조회·별명 수정, 여행 나가기와 멤버 삭제를 처리합니다.

### 장소, 일정, 여행 자료

- **장소**는 키워드 검색과 여행에 저장한 장소 목록 조회·추가·수정·삭제를 제공합니다.
- **일정 생성과 복구**는 AI 생성 전 예상, 생성 요청과 생성 정보 조회, 수동 일차 생성, 이전 일정으로 되돌리기 가능 여부 조회 및 되돌리기를 제공합니다.
- **일차와 방문 항목**은 일차별 일정 조회, 일정 설정 변경, 자동 계산과 재계산을 제공합니다. 항목의 추가·삭제·수정, 순서 변경, 다른 일정으로 이동, 방문 계획·메모·장소 변경 및 구간 교통 조회도 지원합니다.
- **공지**는 여행별 공지 그룹과 공지 항목을 관리합니다. 공지 고정·고정 해제, 최근 태그 조회와 태그 삭제도 지원합니다.
- **바우처**는 여행별 목록·상세 조회와 등록·수정·삭제를 제공합니다. 등록과 수정은 파일을 포함할 수 있는 multipart 요청을 받습니다.

### 지출, 입금, 정산

- **지출**은 여행별 지출 목록·상세, 등록·수정·삭제와 입력 중 지출 미리보기를 제공합니다. 영수증을 올리면 문자 인식 결과를 바탕으로 지출 입력값을 제안합니다.
- **입금**은 구성원별 입금 내역과 입금 등록·삭제, 확인·반려를 처리합니다.
- **정산**은 여행의 정산 설정을 조회·저장하고, 설정에 따른 미리보기와 정산 요약을 제공합니다.

### 동행 모집과 채팅

- **모집글**은 목록·상세 조회, 등록·삭제, 좋아요 상태 조회와 변경, 게시글 건너뛰기·되돌리기, 건너뛴 글과 만료된 글 목록을 제공합니다.
- **신청**은 신청 등록, 받은·보낸 신청 조회, 받은 신청 승인·거절, 신청 목록 삭제를 처리합니다. 태그 API는 스타일·분위기 후보를 제공하고 모집글 저장 후 AI가 게시글에 연결할 태그를 추출합니다.
- **채팅**은 채팅방 생성, 내 채팅방 목록과 상세, 메시지 이력 조회·전송, 읽음 처리, 방 나가기를 제공합니다. 실시간 수신은 STOMP 구독으로 처리합니다.

### 여행기, 댓글, 신고

- **여행기**는 공개 목록과 상세, 내 글·좋아요한 글·팔로우한 글 목록, 등록·수정·삭제, 조회수 반영, 좋아요, 팔로우·해제를 제공합니다.
- **여행 데이터 활용**은 후기 작성 가능 여부 확인, 연결된 일정과 지출 미리보기, 여행기 일정 복사를 지원합니다.
- **작성 도구**로 여행기 임시 저장본의 생성·조회·수정·삭제, 이미지 업로드, 댓글 조회·등록·수정·삭제를 제공합니다. 여행기와 댓글의 등록·수정에는 문구 검사가 적용됩니다.
- **신고**는 신고 등록, 내 신고 목록, 내게 숨겨진 대상 조회를 제공합니다.

## 요청 처리 흐름

### API 요청과 인증

```mermaid
flowchart LR
    U["브라우저"] --> S["Spring Security · 접근 확인"]
    S --> C["Controller · 입력 받기"]
    C --> B["Service · 기능별 규칙 적용"]
    B --> R["Repository · 데이터 조회·저장"]
    R --> D["MySQL"]
    B -. "일정 계산이나 분류가 필요한 경우" .-> A["FastAPI"]
```

브라우저는 소셜 로그인으로 인증을 시작합니다. 백엔드는 OAuth 제공자와 연동하며, JWT를 이용해 인증이 필요한 요청을 처리합니다. 액세스 토큰 갱신 API는 `POST /api/auth/refresh`입니다.

### 여행 생성부터 멤버와 일정 공유까지

1. 소유자가 `POST /api/trips`로 여행을 만듭니다. 초대 설정 변경은 `PATCH /api/trips/{tripId}/invite`, 코드 재발급은 `POST /api/trips/{tripId}/invite/regenerate`에서 처리합니다.
2. 초대받은 사용자는 `GET /api/trips/invites/{inviteCode}`에서 초대 정보를 확인하고 `POST /api/trips/invites/{inviteCode}/join`으로 참여합니다.
3. 여행 소유자와 멤버는 `/sub/trip/{tripId}`를 구독할 수 있습니다. 한 멤버가 `PATCH /api/schedule-items/{itemId}/memo`로 메모를 바꾸면, 서버는 저장 후 해당 여행을 구독한 멤버들에게 일정 변경 이벤트를 보냅니다.

### 권한과 오류 응답

| 요청 | 확인하는 권한 |
| --- | --- |
| 여행 상세 및 구성원 목록 조회 | 해당 여행 소유자 또는 멤버 |
| 초대 설정 변경 및 코드 재발급 | 여행 소유자 |
| 여행 변경 알림 구독 | 해당 여행 소유자 또는 멤버 |
| 채팅방 구독 | 해당 방의 활성 멤버 |

예를 들어 여행 멤버가 초대 코드를 재발급하면 HTTP 403과 `TRIP_403_002`가 반환됩니다. 아래는 REST 오류 응답 예시입니다.

```json
{
  "code": "TRIP_403_002",
  "message": "Trip 소유주만 변경할 수 있습니다.",
  "timestamp": "2026-12-04T10:00:00",
  "path": "/api/trips/42/invite/regenerate",
  "errors": null
}
```

요청 필드 검증 오류는 `errors`에 `field`와 `reason`을 담습니다. 다른 기능의 오류 코드는 [ErrorCode.java](src/main/java/com/tripmoa/global/exception/ErrorCode.java)에서 확인할 수 있습니다.

### 영수증에서 지출 항목 자동 채우기

```mermaid
sequenceDiagram
    participant U as 지출 입력 화면
    participant B as Spring Boot
    participant O as NAVER OCR
    participant A as FastAPI
    U->>B: 여행 ID와 영수증 이미지 전송
    B->>O: 영수증 OCR 요청
    O-->>B: 문자 인식 결과
    B->>A: 상호명·메뉴명·금액 등으로 분석 요청
    A-->>B: 지출 메모와 카테고리
    B-->>U: 자동 채움에 사용할 지출 정보
```

영수증 업로드는 `POST /api/trips/{tripId}/expenses/ocr`에서 처리합니다. AI 분석 호출이 실패하면 기본 메모와 `ETC`를 적용합니다.

### AI 서버 연동

| 기능 | FastAPI 경로 | 백엔드에서 결과를 사용하는 방식 |
| --- | --- | --- |
| 일정 생성 | `POST /schedule/generate` | 방문 후보와 여행 조건을 전달해 계산 결과를 받습니다. |
| 지출 자동 채움 | `POST /ocr/analyze` | OCR 인식 결과를 보내 입력 화면에서 사용할 지출 메모와 분류를 받습니다. |
| 동행 태그 추출 | `POST /mate/extract` | 모집글 저장이 커밋된 뒤 비동기로 호출하고, 응답의 태그를 모집글에 연결합니다. |
| 비속어 검사 | `POST /badword/check` | 여행기나 댓글의 문구를 검사하고 차단 여부를 등록·수정에 반영합니다. |

## 실시간 통신

SockJS 연결 위에서 STOMP를 사용합니다. REST API로 채팅방·이력을 조회하고 읽음을 처리하며, STOMP로 새 채팅 메시지와 일정·장소 변경을 받습니다.

| STOMP 단계 | 주소 또는 헤더 | 서버 동작 |
| --- | --- | --- |
| 연결 | `/ws` | SockJS 접속 지점 |
| `CONNECT` | `Authorization: Bearer <access-token>` | STOMP 연결 헤더의 액세스 토큰을 검증하고 사용자 정보를 세션에 연결 |
| `SUBSCRIBE` | `/sub/chat/room/{roomId}` | 현재 채팅방의 활성 멤버만 구독 허용 |
| `SUBSCRIBE` | `/sub/trip/{tripId}` | 해당 여행의 소유자 또는 멤버만 구독 허용 |
| `SEND` | `/pub/chat/message` | 발신 사용자를 확인하고 메시지를 저장한 뒤 방 구독자에게 발행 |

### 채팅 메시지 전송과 수신

```mermaid
sequenceDiagram
    participant U as 채팅 화면
    participant B as Spring Boot
    participant D as MySQL
    participant R as Redis
    U->>B: GET /api/chat/rooms/{roomId}/messages
    B-->>U: 메시지 이력
    U->>B: STOMP CONNECT · 액세스 토큰
    U->>B: SUBSCRIBE /sub/chat/room/{roomId}
    B->>B: 활성 멤버 확인
    U->>B: SEND /pub/chat/message
    B->>D: 채팅 메시지 저장
    B->>R: 수신자 읽지 않은 메시지 수 갱신
    B-->>U: 채팅방 구독자에게 메시지 발행
```

`SEND /pub/chat/message` 본문 예시입니다. 서버는 연결 시 인증된 사용자로 발신자를 결정합니다.

```json
{
  "chatRoomId": 42,
  "content": "내일 출발 시간 정할까요?"
}
```

같은 메시지 전송 기능은 `POST /api/chat/rooms/{roomId}/messages`에서도 제공됩니다. 화면에서 읽음 처리할 때는 `PUT /api/chat/rooms/{roomId}/read`를 호출합니다.

### STOMP 클라이언트 예시

프런트엔드와 같은 `@stomp/stompjs`와 `sockjs-client`를 사용하는 예시입니다. 로그인한 사용자의 액세스 토큰과 해당 사용자가 참여 중인 채팅방 ID를 전달합니다.

```javascript
import { Client } from "@stomp/stompjs";
import SockJS from "sockjs-client";

export function openChat({ accessToken, roomId, onMessage }) {
  const client = new Client({
    webSocketFactory: () => new SockJS("http://localhost:8080/ws"),
    connectHeaders: { Authorization: `Bearer ${accessToken}` },
    onConnect: () => {
      client.subscribe(`/sub/chat/room/${roomId}`, (frame) => {
        onMessage(JSON.parse(frame.body));
      });
    },
  });

  client.activate();

  return {
    send(content) {
      if (!client.connected) return;
      client.publish({
        destination: "/pub/chat/message",
        body: JSON.stringify({ chatRoomId: roomId, content }),
      });
    },
    close: () => client.deactivate(),
  };
}
```

연결이 완료된 뒤 `send`를 호출하고, 채팅 화면을 나갈 때 `close`를 호출합니다. 앱의 실제 연결 구현에는 [채팅용 STOMP 훅](../Frontend/src/features/chat/hooks/useStompClient.ts)과 [여행 변경 구독 훅](../Frontend/src/features/workspace/hooks/useTripRealtime.ts)이 있습니다.

### 여행 일정·장소 변경 알림

```mermaid
sequenceDiagram
    participant A as 편집한 멤버
    participant B as Spring Boot
    participant D as MySQL
    participant U as 구독 중인 멤버
    U->>B: SUBSCRIBE /sub/trip/{tripId}
    B->>B: 여행 소유자 또는 멤버인지 확인
    A->>B: REST API로 일정 또는 장소 편집
    B->>D: 변경 저장 및 커밋
    B-->>U: SCHEDULE 또는 PLACE 변경 이벤트
```

변경 이벤트에는 작업 유형, 영향을 받은 일정 ID, 항목명, 편집한 사용자 정보 등이 담깁니다. 열린 트랜잭션 안에서 알림이 준비되면 커밋 뒤에 발행하며, 알림 전송 실패는 로그로 남깁니다. 현재는 Spring 내장 메모리 브로커를 사용하므로 백엔드 인스턴스 간에는 구독 메시지가 공유되지 않습니다.

관련 구현은 [WebSocket 설정](src/main/java/com/tripmoa/global/websocket/WebSocketConfig.java), [STOMP 인증 인터셉터](src/main/java/com/tripmoa/global/websocket/StompAuthInterceptor.java), [채팅 STOMP 컨트롤러](src/main/java/com/tripmoa/chat/controller/StompController.java), [여행 변경 발행기](src/main/java/com/tripmoa/trip/realtime/TripRealtimePublisher.java)에 있습니다.

## 로컬 실행

### Gradle Wrapper로 실행

JDK 17, 실행 중인 MySQL과 Redis가 필요합니다. MySQL에 연결할 데이터베이스를 만들고 아래 값을 IDE 실행 설정이나 터미널 환경 변수로 전달합니다. 기본 활성 프로필은 `dev,oauth`입니다.

#### 첫 실행 순서

1. 로컬 MySQL에 `tripmoa` 데이터베이스를 만들고, 접속 계정에 해당 데이터베이스 권한을 부여합니다. 개발 프로필에서 Hibernate가 테이블을 갱신하므로 접속 계정에 스키마 변경 권한도 필요합니다.
2. Redis를 실행한 뒤 접속 주소, 포트, 비밀번호를 확인합니다. 같은 PC에서 기본 포트를 사용한다면 MySQL JDBC 주소는 `jdbc:mysql://localhost:3306/tripmoa`, Redis 주소와 포트는 `localhost`, `6379`입니다.
3. 아래 환경 변수를 **Gradle을 실행할 프로세스**에 설정합니다. `.env`에만 저장한 값은 IDE나 셸에서 환경 변수로 불러와야 합니다. 기본 `oauth` 프로필에서 사용하는 공급자 설정도 함께 준비합니다.
4. 아래 Gradle 명령으로 앱을 실행합니다. 성공 여부는 `/actuator/health`로 확인하고, DB·Redis 연결이나 설정 값 오류는 Gradle 실행 로그에서 확인합니다. AI 연동은 별도로 실행한 FastAPI에 실제 기능 요청을 보내 확인합니다.

| 영역 | 설정 값 |
| --- | --- |
| MySQL | `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` |
| Redis | `SPRING_REDIS_HOST`, `SPRING_REDIS_PORT`, `REDIS_PASSWORD` |
| JWT | `JWT_SECRET` · HMAC 서명에 사용하며 최소 32바이트의 값을 설정 |
| OAuth | `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET`, `KAKAO_CLIENT_ID` / `KAKAO_CLIENT_SECRET`, `NAVER_CLIENT_ID` / `NAVER_CLIENT_SECRET` |
| 영수증 OCR | `NAVER_OCR_INVOKE_URL`, `NAVER_OCR_SECRET_KEY`, `NAVER_OCR_GATEWAY_KEY_ID`, `NAVER_OCR_GATEWAY_KEY`, `NAVER_OCR_DOMAIN_ID`, `NAVER_OCR_SIGNATURE`, `NAVER_OCR_PATH`. 발급받은 OCR 구성에 맞는 값을 입력합니다. |
| AI 서버 | `ai.server.url` 설정. 기본값은 Compose 내부 주소인 `http://python:8000`이며, 호스트에서 실행하면 접근 가능한 AI 서버 주소로 재지정합니다. |

저장소에서 `Backend` 폴더를 열고 실행합니다. 아래 명령은 AI 서버도 호스트의 8000번 포트에 띄운 경우의 예입니다.

```powershell
.\gradlew.bat bootRun '--args=--ai.server.url=http://localhost:8000'
```

```bash
./gradlew bootRun --args='--ai.server.url=http://localhost:8000'
```

- [Actuator 상태 확인](http://localhost:8080/actuator/health)
- [Swagger UI](http://localhost:8080/swagger-ui/index.html)와 [OpenAPI JSON](http://localhost:8080/v3/api-docs) · `dev` 프로필에서 활성화

### 로컬 Compose 파일이 있는 경우

`docker-compose.local.yml`을 별도로 갖고 있다면 그 파일이 있는 폴더에서 실행합니다. 이 구성에서는 MySQL과 Redis가 상태 검사를 통과한 뒤 백엔드가 시작되고, 백엔드 상태 검사가 통과하면 FastAPI가 시작됩니다. 설정 파일과 환경 변수는 [AI README의 실행 안내](../Ai/README.md#로컬-실행)를 참고하세요.

```bash
docker compose -f docker-compose.local.yml up -d --build
docker compose -f docker-compose.local.yml logs -f backend
```

### 테스트

`Backend` 폴더에서 Windows는 `.\gradlew.bat test`, macOS·Linux는 `./gradlew test`로 실행합니다.

## 대표 API

| 기능 | 경로 | 용도 |
| --- | --- | --- |
| 인증 | `POST /api/auth/refresh` | 인증 토큰 갱신 |
| 여행 | `/api/trips`, `/api/trips/invites` | 여행 및 초대 관리 |
| 장소·일정 | `/api/places`, `/api/schedules`, `/api/schedule-items` | 장소 검색과 일정 관리 |
| 지출·입금 | `/api/trips/{tripId}/expenses`, `/api/trips/{tripId}/deposits` | 여행 지출과 공동 경비 내역 |
| 정산 설정 | `/api/trips/{tripId}/settlement-setting` | 여행별 정산 설정 |
| 동행·채팅 | `/api/mate`, `/api/chat`, `/ws` | 모집·신청과 실시간 채팅 |
| 여행기·신고 | `/api/stories`, `/api/reports` | 게시글과 신고 |

경로별 HTTP 메서드와 요청·응답 스키마는 개발 환경의 Swagger UI에서 확인할 수 있습니다.

## 코드 위치

| 경로 | 내용 |
| --- | --- |
| [src/main/java/com/tripmoa](src/main/java/com/tripmoa) | 기능별 컨트롤러, 서비스, 도메인, 저장소 |
| [src/main/resources](src/main/resources) | 공통 및 `dev`, `oauth`, `prod` 프로필 설정 |
| [build.gradle](build.gradle) | Java 버전, 의존성, 테스트 설정 |
| [Dockerfile](Dockerfile) | Spring Boot JAR 빌드 및 컨테이너 실행 |
