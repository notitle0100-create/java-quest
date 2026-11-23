package errorgame.api;
import teamapi.v1.GameResult;
import java.io.IOException;
/**
 * 같은 gameId의 결과는 한 번만 반영한다.
 * 공통 저장 구현체는 기록과 사용자 누적 점수/해금을 이 경계에서 일관되게 반영한다.
 * 실패 시 IOException, 같은 결과 재호출은 안전해야 한다.
 */
@FunctionalInterface
public interface ResultRecorder { void record(GameResult result)throws IOException; }
