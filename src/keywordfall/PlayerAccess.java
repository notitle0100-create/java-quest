package keywordfall;

/** 게임이 회원/챕터 담당에게 필요한 정보를 묻는 포트. 구현은 회원/메인 담당이 제공한다. */
public interface PlayerAccess {
    /** 현재 로그인된 사용자가 userId와 일치하면 true. */
    boolean isLoggedInAs(String userId);

    /** 해당 사용자에게 챕터가 해금되어 있으면 true. */
    boolean isUnlocked(String userId, int chapterId);
}
