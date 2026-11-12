# 행성별 게임 화면 옷 (PlanetSkin)

챕터(행성)마다 게임 화면의 **색과 배경**만 바꾸는 장치입니다. 게임 규칙·판정 코드는 건드리지 않습니다.

| 챕터 | 행성 | 파일 | 상태 |
|---|---|---|---|
| 1 | 지구 | `EarthSkin.java` | 비어 있음 = 지금 모습 그대로 |
| 2 | 달 | `MoonSkin.java` | 비어 있음 (담당자가 채움) |
| 3 | 토성 | `SaturnSkin.java` | 완성 (참고용 예시) |
| 4 | 태양 | `SunSkin.java` | 비어 있음 (담당자가 채움) |

## 행성 담당자가 할 일

자기 행성의 `XxxSkin.java` 안에서 `PlanetSkin`의 메서드를 필요한 만큼 덮어씁니다. 덮어쓰지 않은 값은 기본 모습 그대로입니다.

```java
@Override Color arenaSky() { return new Color(...); }          // 낱말 낙하·정답 수집 게임판 하늘색
@Override void paintBackground(Graphics2D g, int w, int h) {   // 화면 전체 배경 그림
    ...
}
```

다른 파일(`GamePanelBase`, `Theme`, `JavaQuestFrame`)은 고치지 않아도 됩니다.
어떤 챕터가 어떤 옷을 입는지는 `PlanetSkin.forChapter(int)` 한 곳에 이미 연결되어 있습니다.

## 게임 화면 담당자가 할 일

게임 화면 안에 `Color(...)`나 `Theme.INK` 같은 색이 직접 적혀 있으면 그 행성 옷이 적용되지 않습니다.
`GamePanelBase`를 상속한 화면에서는 `skin`을 통해 색을 받아 쓰면 됩니다.

| 이렇게 적혀 있던 것 | 이렇게 바꿉니다 |
|---|---|
| `Theme.INK` | `skin.ink()` |
| `Theme.MUTED` | `skin.muted()` |
| `Theme.PURPLE_DARK` (소제목·힌트 글자) | `skin.accentText()` |
| `Theme.GREEN` / `Theme.RED` | `skin.success()` / `skin.danger()` |
| `Theme.card()` / `panelCard()` | `panelCard()` (이미 `skin.card()`를 씁니다) |
| `Theme.ghostButton(...)` | `skin.ghostButton(...)` |
| 코드 입력창 배경 `new Color(247, 248, 252)` | `codeArea(...)`를 쓰거나 `skin.codeBackground()` |
| 개념 카드·게임판·단어 칩 색 | `skin.cardBack()`, `skin.arenaSky()`, `skin.wordFill()` 등 (`PlanetSkin.java` 참고) |

기본(지구) 옷의 값은 기존 화면 색과 같으므로, 바꿔도 지구 화면은 달라지지 않습니다.
