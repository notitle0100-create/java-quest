package errorgame.demo;
import errorgame.controller.*;
import errorgame.data.*;
import teamapi.v1.*;
import java.nio.file.*;
import java.util.Scanner;
/** 독립 백엔드 체험. 데모에서만 고정 사용자/챕터를 허용하며 실제 연동에는 ServiceStartPolicy 사용. */
public final class ErrorGameDemo {
 public static void main(String[] args)throws Exception {
  Path root=Path.of(".");
  GameService game=new ErrorGameManager(new QuestionManager(root.resolve("data/errorgame/questions.txt")),
   (user,chapter)->{if(!user.equals("demo")||chapter!=2)throw new IllegalStateException("데모 사용자/챕터만 허용합니다.");},
   new FileResultRecorder(root.resolve("data/errorgame/results-local.txt")));
  String id=game.startGame("demo",2).gameId();
  try(Scanner scanner=new Scanner(System.in,java.nio.charset.StandardCharsets.UTF_8)){
   for(Question q=game.getCurrentQuestion(id);q!=null;q=game.nextQuestion(id)){
    Game state=game.getGame(id);
    System.out.println("\n["+(state.currentQuestionIndex()+1)+" / "+state.totalQuestionCount()+"] "+q.type());
    System.out.println("\n"+q.prompt()+"\n"+q.code()+"\n답안 (종료는 /quit):");
    if(!scanner.hasNextLine()){System.out.println(game.abortGame(id));return;}
    String answer=scanner.nextLine();
    if(answer.equals("/quit")){System.out.println(game.abortGame(id));return;}
    try{System.out.println(game.submitAnswer(id,q.questionId(),answer)?"정답":"오답");}
    catch(IllegalArgumentException e){System.out.println(e.getMessage());System.out.println(game.abortGame(id));return;}
    System.out.println(game.getExplanation(id));
   }
   System.out.println("\n"+game.endGame(id));
  }
 }
}
