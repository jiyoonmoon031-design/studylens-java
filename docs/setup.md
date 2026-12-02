# 개발 환경 및 초기 게시 절차

## 1. 실제 개발 PC (사용자가 수행)

JDK 21 또는 17 설치 여부를 `java -version`, `javac -version`으로 확인한다. 실제 개발 Mac에는 JDK 21이 설치되어 있으므로 이를 사용하며 `--release 17`을 유지한다. 필요시 [Java SE 17 공식 문서](https://docs.oracle.com/en/java/javase/17/) 및 [Eclipse Temurin 배포 페이지](https://adoptium.net/temurin/releases/)를 참고하여 해당 OS와 CPU 아키텍처에 맞는 JDK 17을 설치한다. IDE는 IntelliJ IDEA 또는 VS Code 중 선택 가능하다. 수업 지정 JDK가 있으면 확인 후 동일하게 맞춘다.

macOS에서 여러 JDK가 설치된 경우:

```sh
/usr/libexec/java_home -V
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
java -version
javac -version
```

README의 컴파일 및 실행 명령을 수행한다. 터미널에서 실행되는 JDK와 IDE의 Project SDK를 일치시킨다.

## 2. GitHub 공개 저장소 게시 (사용자가 수행)

압축을 풀고 `studylens-java` 디렉터리로 이동한다. 기존 저장소로 덮어쓰지 않는다. Git 및 [GitHub CLI](https://cli.github.com/) 설치 상태와 본인의 계정을 확인한다. GitHub 계정은 수강 학생이 관리할 계정이어야 한다.

```sh
git --version
gh --version
gh auth status
# 미인증 시 gh auth login 실행
gh api user --jq .login
# 이름이 이미 존재하는지 확인: 출력이 있다면 기존 저장소 검토 후 진행 중단
gh repo view studylens-java
```

`gh repo view`의 실패는 저장소 부재 또는 권한 문제일 수 있다. 인증과 계정을 먼저 확인한다. 새 저장소이며 이름 사용 가능할 때만 아래 실행:

```sh
git init -b main
git add .
git diff --cached --stat
git status --short
git commit -m "chore: initialize StudyLens project baseline"
gh repo create studylens-java --public --source=. --remote=origin --push
gh repo view studylens-java --json nameWithOwner,url,visibility,defaultBranchRef
git status -sb
```

위 명령의 옵션은 [GitHub CLI 공식 gh repo create 문서](https://cli.github.com/manual/gh_repo_create) 참조. `git commit` 전에 Git 사용자명/이메일을 확인하고 필요시 해당 저장소 범위에서만 설정한다. 공개 저장소이므로 개인정보나 수업자료 원문이 없는지 `git diff --cached`로 점검한다.

GUI 방식은 https://github.com/new 에서 학생 계정으로 새 빈 public 저장소 `studylens-java`를 만든 뒤, 표시되는 HTTPS/SSH 원격 주소를 사용해 최초 commit을 push한다. README는 이미 있으므로 원격 초기 README를 만들지 않는다.

## 3. 완료 기준

실제 PC `java`/`javac` 버전 기록, 컴파일 및 Main 실행 확인, 원하는 계정 소유 public 저장소 생성, 첫 commit push, 로그아웃 상태 링크 확인. 초기 단계에서 기능 테스트 30개 완료를 주장하지 않는다.

## 4. Stage 01 실제 완료 확인 (2026-12-03)

- 개발 Mac: OpenJDK/javac 21.0.13.0.3, Java 17 호환 컴파일, Main LIVE 기동 성공(제공된 터미널 로그).
- GitHub: [공개 저장소](https://github.com/jiyoonmoon031-design/studylens-java), main, [초기 커밋 218b29e](https://github.com/jiyoonmoon031-design/studylens-java/commit/218b29e35dfa5916cdcf35bc6c7f4fdb53e47ada), 원격 파일 26개 확인.
- 비로그인 브라우저 접근과 실제 JDK 17 런타임은 제출 전 별도 확인.
