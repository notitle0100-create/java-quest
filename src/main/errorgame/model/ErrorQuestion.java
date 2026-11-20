package errorgame.model;
import teamapi.v1.*;
import java.util.*;
/** 정답/해설은 내부 엔티티에만 보관하며 Question DTO로 보내지 않는다. */
public record ErrorQuestion(int chapterId,Question view,int points,List<String> answers,String explanation) implements Manageable {
 public ErrorQuestion {
  Objects.requireNonNull(view);Objects.requireNonNull(explanation);answers=List.copyOf(answers);
  if(chapterId<1||points<1||points>10000||answers.isEmpty()||answers.stream().anyMatch(String::isBlank))throw new IllegalArgumentException("문제 배점/정답 오류");
  if(!Set.of(QuestionType.OX,QuestionType.FILL_BLANK,QuestionType.FIX_CODE).contains(view.type()))throw new IllegalArgumentException("지원하지 않는 문제 유형");
 }
 public String getId(){return view.questionId();}
 /** 바깥 공백과 운영체제별 개행만 정규화. 코드 내부 공백/문자열은 유지한다. */
 public static String normalize(String s){return s.replace("\r\n","\n").replace('\r','\n').strip();}
 public boolean matches(String input){return answers.stream().anyMatch(a->normalize(a).equals(normalize(input)));}
}
