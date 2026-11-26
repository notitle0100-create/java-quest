package errorgame.data;
import errorgame.api.ResultRecorder;
import teamapi.v1.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.io.*;
import java.util.*;
/**
 * 독립 개발용 txt 결과 저장. 누적 점수/해금은 이 클래스에서 변경하지 않는다.
 * 통합 시 공통 저장 담당 ResultRecorder로 교체한다. 같은 파일을 여러 프로세스가 공유하지 않는다.
 */
public final class FileResultRecorder implements ResultRecorder {
 private final Path file;
 public FileResultRecorder(Path file){this.file=file.toAbsolutePath().normalize();}
 public synchronized void record(GameResult result)throws IOException{
  Files.createDirectories(file.getParent());
  Map<String,String> rows=new LinkedHashMap<>();
  if(Files.exists(file)){
   int row=0;
   for(String line:Files.readAllLines(file,StandardCharsets.UTF_8)){
    row++;if(line.isBlank()||line.startsWith("#"))continue;
    try{
     String[] f=TextFields.split(line);
     if(f.length!=12)throw new IllegalArgumentException();
     UUID.fromString(f[0]);GameType.valueOf(f[3]);
     if(f[1].isBlank()||Integer.parseInt(f[2])<1||!Set.of("true","false").contains(f[4])||!Set.of("true","false").contains(f[5]))throw new IllegalArgumentException();
     int score=Integer.parseInt(f[6]),correct=Integer.parseInt(f[7]),answered=Integer.parseInt(f[8]),total=Integer.parseInt(f[9]),stars=Integer.parseInt(f[10]);
     if(score<0||score>100||correct<0||answered<correct||total<answered||total<1||stars<0||stars>3||Long.parseLong(f[11])<0)throw new IllegalArgumentException();
     if(rows.putIfAbsent(f[0],line)!=null)throw new IllegalArgumentException();
    }catch(RuntimeException e){throw new IOException("결과 txt "+row+"행의 형식을 확인하세요.",e);}
   }
  }
  String encoded=TextFields.join(result.gameId(),result.userId(),""+result.chapterId(),result.gameType().name(),""+result.cleared(),""+result.aborted(),""+result.finalScore(),""+result.correctCount(),""+result.answeredCount(),""+result.totalQuestionCount(),""+result.stars(),""+result.elapsedMillis());
  String previous=rows.putIfAbsent(result.gameId(),encoded);
  if(previous!=null){
   if(!previous.equals(encoded))throw new IOException("동일 gameId에 다른 결과가 이미 저장되어 있습니다.");
   return;
  }
  Path temp=Files.createTempFile(file.getParent(),"error-results-",".txt");
  try{
   Files.write(temp,rows.values(),StandardCharsets.UTF_8);
   try{Files.move(temp,file,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
   catch(AtomicMoveNotSupportedException e){Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING);}
  }finally{Files.deleteIfExists(temp);}
 }
}
