package errorgame.api;
/** 로그인과 해금 정책은 공통 담당이 연결한다. 허용하지 않으면 IllegalStateException. */
@FunctionalInterface
public interface StartPolicy { void check(String userId,int chapterId); }
