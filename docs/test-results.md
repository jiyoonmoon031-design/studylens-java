# 테스트 결과 기록

## 2026-12-03 — Stage 01 초기 검증

작업용 Linux 환경 (실제 개발 PC 아님).

```text
openjdk version "21.0.12.1" 2026-08-18
OpenJDK Runtime Environment (build 21.0.12.1+1-1-deb13u1-Debian)
OpenJDK 64-Bit Server VM (build 21.0.12.1+1-1-deb13u1-Debian, mixed mode, sharing)
```

| ID | 실제 검증 | 결과 |
|---|---|---|
| S01 | 9개 Java 소스, --release 17 -encoding UTF-8 -Xlint:all -Werror | PASS, 컴파일 오류/경고 없음 |
| S02 | Main.class major version 61 | PASS, Java 17 대상 바이트코드 |
| S03 | 일반 모드 기동 | PASS, LIVE / runtime/live 출력, 종료 코드 0 |
| S04 | --demo 기동 | PASS, DEMO / runtime/demo 출력, 종료 코드 0 |
| S05 | --invalid 인자 | PASS, 사용법 출력 및 종료 코드 2 |
| S06 | 초기 골격 실행 후 런타임 디렉터리 미생성 | PASS |
| S07 | 헤더 전용 TSV 열 수 | PASS, 13열/8열 확인 |

실제 출력:

```text
Mode: LIVE
Runtime directory: runtime/live
StudyLens - Stage 01 initial scaffold
Application features are not implemented yet.
Mode: DEMO
Runtime directory: runtime/demo
StudyLens - Stage 01 initial scaffold
Application features are not implemented yet.
Usage: java -cp out Main [--demo]
```

TC01~TC30은 기능 구현 전이므로 모두 NOT RUN. Java 17 실제 런타임 실행, Windows/macOS 환경, 데이터 저장·복원, 문제 60개 및 합성 200건은 아직 검증 전이다. 위 S01~S07은 초기 기동/구조 검증으로만 분류하며 기능 테스트에 합산하지 않는다.
