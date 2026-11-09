# JAVA QUEST

기룡이와 함께 Java 핵심 개념을 게임으로 학습하는 데스크톱 프로그램입니다. 제출용 UI는 Java Swing으로 구현하며, 웹 시연물과 같은 가로 모험 지도, 상단 상태 표시, 하단 메뉴, 카드 짝 맞추기, 정답 수집 화면을 제공합니다. DB는 사용하지 않고 사용자 진행 상태를 PC의 로컬 파일에 저장합니다.

월드맵은 지구, 달, 토성, 태양의 네 월드로 구성됩니다. 각 월드에는 같은 네 스테이지가 이어지고, 행성을 선택하면 지도 배경과 해당 월드의 진행 상태가 바뀝니다.

## 웹 UI 참고 시연

기존 브라우저 시연물은 화면 구성을 참고하기 위한 자료입니다. [web-prototype](web-prototype/README.md)의 `index.html`을 브라우저에서 열 수 있습니다. 제출용 프로그램은 아래 Swing 앱입니다.

## 구성

- 학습 챕터: 변수와 자료형, 조건문과 반복문, 메소드, 배열, 클래스, 패키지
- 게임: 개념 카드 짝 맞추기, 코드 입력, 내려오는 정답 모으기, 코드 오류 찾기
- 도메인 모델: `User`, `Chapter`, `Mission`, `GameRecord`, `UserProgress`
- 카드 짝 맞추기와 내려오는 정답 게임은 쉬움·도전 단계를 제공합니다. 쉬움 클리어 후 도전 단계로 바로 이동할 수 있습니다.
- 첫 실행은 새 진행 상태로 시작합니다. 완료한 스테이지는 지도에 별로 표시됩니다.
- 로컬 저장 파일: 사용자 홈 폴더의 `.javaquest/progress.properties`

## 실행

JDK 17 이상이 필요합니다. 프로젝트 루트 PowerShell에서 실행합니다.

```powershell
New-Item -ItemType Directory -Force out | Out-Null
javac -encoding UTF-8 -d out (Get-ChildItem -Recurse -Filter *.java src\main\java | ForEach-Object FullName)
Copy-Item -Recurse -Force src\main\resources\* out\
java -cp out kr.ac.kyonggi.javaquest.JavaQuestApp
```

## 조작

- **월드맵**에서 ←/→ 방향키로 스테이지를 고르고 Enter로 입장하거나, 노드를 클릭합니다.
- 월드맵은 지구 → 달 → 토성 → 태양 순서의 네 월드를 제공하며, 행성 선택 버튼으로 각 월드의 네 스테이지 지도를 확인할 수 있습니다. 월드마다 배경 테마와 진행 상태가 달라집니다.
- 각 월드 지도는 가로로 스크롤할 수 있습니다. 현재 시연에서 개념 카드와 정답 수집 스테이지를 플레이할 수 있습니다.
- 코드 입력은 표시된 코드를 정확히 입력하면 완료합니다.
- 내려오는 정답 게임은 ←/→ 방향키로 기룡이를 움직여 목표 코드 줄을 순서대로 받습니다. 오답 줄을 받거나 정답 줄을 놓치면 하트가 줄어듭니다.
- 버그 헌터는 제한 시간 안에 정상 코드와 다른 줄을 고릅니다.
