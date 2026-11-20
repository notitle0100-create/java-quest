package keywordfall;

import teamapi.v1.GameResult;

import java.io.IOException;

/**
 * 결과 저장 포트. 파일 저장과 누적 반영은 공통 결과 저장 담당이 구현한다.
 * 같은 gameId를 여러 번 저장해도 보상이 중복 지급되지 않아야 한다.
 */
public interface ResultRecorder {
    void save(GameResult result) throws IOException;
}
