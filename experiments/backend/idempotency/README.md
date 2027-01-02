# API Idempotency

2027-01-02 · AI 보조 실험

네트워크 재시도로 주문 요청이 중복 처리되는 문제를 가상 데이터로 재현한다. tenant와 token을 복합 키로 사용하고 ConcurrentHashMap.compute로 동일 키의 처리와 결과 저장을 원자적으로 수행한다. 동일 payload는 결과를 재사용하고 다른 payload는 충돌로 거절한다(HTTP 409 매핑 후보).

## 실행

```sh
javac IdempotencyDemo.java
java IdempotencyDemo
```

OpenJDK 21.0.12.1에서 동일 소스 컴파일 및 실행: 5개 검증 모두 통과. 32개 동시 요청의 단일 실행, payload 충돌, tenant 격리, 실패 후 재시도, 빈 키 거절을 검증했다.

## 한계

단일 프로세스 메모리 예제이며 실제 HTTP 서버 및 PostgreSQL 연동은 미실행이다. 메모리 만료 정책이 없고 재시작 시 기록이 사라진다. action이 외부 부수 효과를 수행한 뒤 실패하면 중복 실행될 수 있으므로 exactly-once 보장이 아니다. 운영에서는 인증된 tenant, 정규화된 요청 해시, PostgreSQL UNIQUE(tenant_id, idempotency_key), 업무 데이터와 결과 기록의 동일 트랜잭션, 외부 작업의 outbox 및 소비자 중복 제거, TTL 정책이 필요하다. 긴 I/O를 compute 내부에서 수행하지 않는 설계가 필요하다.
