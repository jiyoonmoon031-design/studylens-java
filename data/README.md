# 문제 데이터
`questions.tsv`는 Java SE 17 기반 자체 제작 60개 문제(객관식 42개, 단답형 18개)이며 UTF-8 TSV 13열로 구성한다. `questions.template.tsv`는 헤더 설계 및 소규모 테스트용으로 유지한다. 문항별 참고 자료는 [문항 출처](../docs/question-sources.md)를 참조한다. 초기 시드 파일을 앱에서 수정하지 않으며 실제 사용자 변경은 `runtime/live/` 또는 `runtime/demo/`에 기록한다.
