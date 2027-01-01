# Retry-After budget helper

2027-01-01 · AI 보조 실험

HTTP 429/503 응답의 Retry-After 헤더를 해석하여 재시도 대기 시간을 계산한다. Next.js 등의 fetch 호출부에서 사용할 수 있는 순수 TypeScript 함수다. 서버가 요구한 대기 시간이 남은 예산을 초과하면 시간을 줄여 재시도하지 않고 null을 반환한다. 헤더 누락이나 잘못된 형식에는 1초 기본값을 적용한다. 현재 시각을 인자로 받아 결정적으로 테스트할 수 있다.

## 실행 및 검증

```sh
node --experimental-strip-types --test retry-after.test.ts
tsc --noEmit --strict --target es2022 retry-after.ts
```

로컬 Node 22.16.0에서 테스트 8개 통과, 실패 0개. TypeScript 5.8.3으로 구현 파일의 strict 타입 검사도 성공했다.

## 한계

실제 네트워크 호출, Next.js 통합, 지터, 요청 취소, 재시도 횟수 제한은 구현하지 않았다. HTTP 날짜는 IMF-fixdate 형식만 지원한다. 호출부는 멱등성 및 HTTP 상태를 확인하고 전체 재시도 예산을 관리해야 한다. 테스트 파일의 정적 타입 검사는 수행하지 않았다.
