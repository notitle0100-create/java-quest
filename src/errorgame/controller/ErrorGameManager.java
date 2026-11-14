package errorgame.controller;
import errorgame.api.*;
import errorgame.data.QuestionManager;
import errorgame.model.ErrorQuestion;
import teamapi.v1.*;
import java.util.*;
import java.util.function.LongSupplier;
import java.io.IOException;
/** Swing 비의존 오류 찾기 백엔드. 게임 진행 상태는 이 클래스만 변경한다. */
public final class ErrorGameManager implements GameService {
 private final QuestionManager questions;
 private final StartPolicy policy;
 private final ResultRecorder recorder;
 private final LongSupplier clock;
 private final Map<String,Session> sessions=new LinkedHashMap<>();
 public ErrorGameManager(QuestionManager questions,StartPolicy policy,ResultRecorder recorder){
  this(questions,policy,recorder,System::nanoTime);
 }
 /** 단조 시계를 주입해 시스템 시각 변경과 무관하게 플레이 시간을 측정한다. */
 public ErrorGameManager(QuestionManager questions,StartPolicy policy,ResultRecorder recorder,LongSupplier clock){
  this.questions=Objects.requireNonNull(questions);this.policy=Objects.requireNonNull(policy);
  this.recorder=Objects.requireNonNull(recorder);this.clock=Objects.requireNonNull(clock);
 }
 public synchronized Game startGame(String userId,int chapterId){
  if(userId==null||userId.isBlank()||chapterId<1)throw new IllegalArgumentException("사용자/챕터 ID 오류");
  if(sessions.values().stream().anyMatch(s->s.result==null||!s.saved))throw new IllegalStateException("기존 게임 종료/저장을 먼저 완료하세요.");
  policy.check(userId,chapterId);
  List<ErrorQuestion> deck=questions.forChapter(chapterId);
  if(deck.isEmpty())throw new IllegalArgumentException("챕터에 문제가 없습니다.");
  Session s=new Session(userId,chapterId,deck,clock.getAsLong());sessions.put(s.id,s);return snapshot(s);
 }
 private Session session(String id){
  Session s=sessions.get(id);if(s==null)throw new IllegalArgumentException("알 수 없는 gameId");return s;
 }
 public synchronized Game getGame(String id){return snapshot(session(id));}
 private Game snapshot(Session s){
  return new Game(s.id,s.user,s.chapter,GameType.ERROR_FIX,s.status,s.index,
    s.result==null?s.deck.get(s.index).view():null,s.score,s.totalScore,s.correct,s.answered,s.deck.size());
 }
 public synchronized Question getCurrentQuestion(String id){return getGame(id).currentQuestion();}
 public synchronized boolean submitAnswer(String id,String questionId,String input){
  Session s=session(id);
  if(s.status!=GameStatus.PLAYING)throw new IllegalStateException("답안을 제출할 수 없는 상태입니다.");
  ErrorQuestion q=s.deck.get(s.index);
  if(!q.getId().equals(questionId))throw new IllegalArgumentException("현재 문제 ID가 아닙니다.");
  if(input==null||input.length()>10000)throw new IllegalArgumentException("답안 길이를 확인하세요.");
  String value=ErrorQuestion.normalize(input);
  if(q.view().type()==QuestionType.OX&&!Set.of("O","X").contains(value))throw new IllegalArgumentException("O 또는 X를 제출하세요.");
  boolean correct=q.matches(value);
  s.answered++;if(correct){s.correct++;s.score+=q.points();}
  s.status=GameStatus.ANSWERED;return correct;
 }
 public synchronized String getExplanation(String id){
  Session s=session(id);if(s.status!=GameStatus.ANSWERED)throw new IllegalStateException("제출 후 다음 문제로 이동하기 전에 확인하세요.");
  return s.deck.get(s.index).explanation();
 }
 public synchronized Question nextQuestion(String id){
  Session s=session(id);if(s.status!=GameStatus.ANSWERED)throw new IllegalStateException("현재 문제를 먼저 제출하세요.");
  if(s.index+1==s.deck.size()){finish(s,false);return null;}
  s.index++;s.status=GameStatus.PLAYING;return s.deck.get(s.index).view();
 }
 public synchronized GameResult endGame(String id)throws IOException{
  Session s=session(id);if(s.status!=GameStatus.FINISHED)throw new IllegalStateException("정상 완료된 게임이 아닙니다.");
  return persist(s);
 }
 public synchronized GameResult abortGame(String id)throws IOException{
  Session s=session(id);
  if(s.status==GameStatus.FINISHED)throw new IllegalStateException("이미 정상 완료된 게임입니다.");
  if(s.status!=GameStatus.ABORTED)finish(s,true);
  return persist(s);
 }
 private void finish(Session s,boolean aborted){
  int score=(int)(s.score*100L/s.totalScore);
  int stars=aborted?0:score>=80?3:score>=50?2:score>=30?1:0;
  long elapsed=Math.max(0,(clock.getAsLong()-s.started)/1_000_000);
  s.result=new GameResult(s.id,s.user,s.chapter,GameType.ERROR_FIX,!aborted&&stars>0,aborted,score,s.correct,s.answered,s.deck.size(),stars,elapsed);
  s.status=aborted?GameStatus.ABORTED:GameStatus.FINISHED;
 }
 private GameResult persist(Session s)throws IOException{
  if(!s.saved){recorder.record(s.result);s.saved=true;}return s.result;
 }
 private static final class Session {
  final String id=UUID.randomUUID().toString(),user;
  final int chapter,totalScore;
  final List<ErrorQuestion> deck;
  final long started;
  int index,score,correct,answered;boolean saved;
  GameStatus status=GameStatus.PLAYING;GameResult result;
  Session(String user,int chapter,List<ErrorQuestion> deck,long started){
   this.user=user;this.chapter=chapter;this.deck=List.copyOf(deck);this.started=started;
   this.totalScore=Math.toIntExact(deck.stream().mapToLong(ErrorQuestion::points).sum());
  }
 }
}
