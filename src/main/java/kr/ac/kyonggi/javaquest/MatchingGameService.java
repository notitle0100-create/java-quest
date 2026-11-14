package kr.ac.kyonggi.javaquest;

import teamapi.v1.Game;
import teamapi.v1.GameService;

/**
 * 카드 짝 맞추기 확장 규격 (interface-v1 "별도 확장 인터페이스").
 *
 * <p>카드 게임 규칙:
 * <ul>
 *   <li>문항 1개 = 찾아야 할 짝 1개. 쉬움 2쌍(2×2), 도전 8쌍(4×4).</li>
 *   <li>Question.choices()는 판 위의 모든 카드(고정 순서). id가 "code-"로 시작하면 코드 카드, "concept-"면 뜻 카드.</li>
 *   <li>submitAnswer의 userInput은 "카드ID,카드ID" (뒤집은 두 장).</li>
 *   <li>틀린 짝은 false를 반환하고 상태는 PLAYING 그대로 (기억력 게임의 다회 재시도).
 *       맞힌 짝은 true, ANSWERED가 되며 getExplanation → nextQuestion 순서로 진행한다.</li>
 *   <li>짝 하나 만점 10점, 그 짝을 찾기 전 틀린 시도마다 2점 감점(최소 2점).</li>
 * </ul>
 */
public interface MatchingGameService extends GameService {
    /** challenge=false 쉬움, true 도전. startGame(userId, chapterId)는 쉬움과 같다. */
    Game startGame(String userId, int chapterId, boolean challenge);

    /** 기룡이의 힌트: 아직 찾지 못한 짝 하나에 대한 힌트. 종료 뒤에는 마무리 문구. */
    String getHint(String gameId);
}
