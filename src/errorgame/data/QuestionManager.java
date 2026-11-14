package errorgame.data;
import errorgame.model.ErrorQuestion;
import teamapi.v1.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.IOException;
import java.util.*;
/** UTF-8 txt에서 문제를 읽고 챕터별로 조회하는 Manager. */
public final class QuestionManager {
 private final Map<String,ErrorQuestion> items=new LinkedHashMap<>();
 public QuestionManager(Path file)throws IOException{
  int row=0;
  for(String line:Files.readAllLines(file,StandardCharsets.UTF_8)){
   row++;if(line.isBlank()||line.startsWith("#"))continue;
   try{
    String[] f=TextFields.split(line);
    if(f.length!=8)throw new IllegalArgumentException("8개 필드 필요");
    int chapter=Integer.parseInt(f[0]),points=Integer.parseInt(f[3]);
    if(!f[1].matches("[A-Za-z0-9_-]{1,64}")||f[4].isBlank()||f[7].isBlank())throw new IllegalArgumentException("문제 ID/질문/해설 오류");
    QuestionType type=QuestionType.valueOf(f[2]);
    List<Choice> choices=type==QuestionType.OX?List.of(new Choice("O","맞다"),new Choice("X","아니다")):List.of();
    Question view=new Question(f[1],type,f[4],f[5],choices);
    List<String> answers=List.of(f[6].split("\u001e",-1));
    if(type==QuestionType.OX&&answers.stream().anyMatch(a->!Set.of("O","X").contains(a)))throw new IllegalArgumentException("OX 정답은 O/X");
    ErrorQuestion q=new ErrorQuestion(chapter,view,points,answers,f[7]);
    if(items.putIfAbsent(q.getId(),q)!=null)throw new IllegalArgumentException("중복 문제 ID");
   }catch(RuntimeException e){throw new IOException(file.getFileName()+" "+row+"행: "+e.getMessage(),e);}
  }
  if(items.isEmpty())throw new IOException("문제 파일이 비어 있습니다.");
 }
 public List<ErrorQuestion> forChapter(int chapterId){
  return items.values().stream().filter(q->q.chapterId()==chapterId).toList();
 }
}
