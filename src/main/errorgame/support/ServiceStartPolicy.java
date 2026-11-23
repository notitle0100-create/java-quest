package errorgame.support;
import errorgame.api.StartPolicy;
import teamapi.v1.*;
import java.util.*;
/**
 * 챕터 목록/진행은 화면 진입 전 로딩해 주입한다.
 * 공통 API startGame에 checked I/O 예외가 없으므로 시작 시 파일을 읽지 않는다.
 * 다른 게임 클리어 후에는 최신 진행 목록으로 정책을 다시 구성한다.
 */
public final class ServiceStartPolicy implements StartPolicy {
 private final UserService users;
 private final List<Chapter> chapters;
 private final List<ChapterProgress> progress;
 public ServiceStartPolicy(UserService users,List<Chapter> chapters,List<ChapterProgress> progress){
  this.users=Objects.requireNonNull(users);this.chapters=List.copyOf(chapters);this.progress=List.copyOf(progress);
 }
 public void check(String userId,int chapterId){
  User user=users.getCurrentUser();
  if(user==null||!user.id().equals(userId))throw new IllegalStateException("로그인 사용자가 일치하지 않습니다.");
  if(chapters.stream().noneMatch(c->c.chapterId()==chapterId&&c.gameType()==GameType.ERROR_FIX))throw new IllegalArgumentException("오류 찾기 챕터가 아닙니다.");
  if(progress.stream().noneMatch(p->p.userId().equals(userId)&&p.chapterId()==chapterId&&p.unlocked()))throw new IllegalStateException("잠긴 챕터입니다.");
 }
}
