package kr.ac.kyonggi.javaquest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.List;

/**
 * 로컬 txt 파일 기반 회원가입/로그인. 비밀번호는 평문이 아니라 솔트 + SHA-256 해시로 저장한다.
 * 저장 형식(한 줄): {@code 아이디|솔트(hex):해시(hex)|닉네임}
 */
public final class AuthService {
    private final Path usersFile = Path.of("data", "users.txt");
    private final SecureRandom random = new SecureRandom();

    /** 로그인 성공 시 돌려주는 계정 정보. */
    public record Account(String id, String nickname) {}

    /** 성공하면 Account, 실패하면 null. */
    public Account login(String id, String password) {
        for (String line : readLines()) {
            String[] parts = line.split("\\|", 3);
            if (parts.length < 3 || !parts[0].equals(id)) {
                continue;
            }
            String[] saltHash = parts[1].split(":", 2);
            if (saltHash.length == 2 && hash(saltHash[0], password).equals(saltHash[1])) {
                return new Account(parts[0], parts[2]);
            }
            return null; // 아이디는 맞지만 비밀번호 불일치
        }
        return null;
    }

    /** 성공하면 null, 실패하면 사용자에게 보여줄 오류 메시지를 돌려준다. */
    public String signup(String id, String password, String nickname) {
        id = id == null ? "" : id.trim();
        nickname = nickname == null ? "" : nickname.trim();
        if (id.length() < 4 || id.length() > 12 || !id.matches("[A-Za-z0-9]+")) {
            return "아이디는 영문·숫자 4~12자여야 합니다.";
        }
        if (password == null || password.length() < 4) {
            return "비밀번호는 4자 이상이어야 합니다.";
        }
        if (nickname.isBlank() || nickname.contains("|")) {
            return "닉네임을 올바르게 입력하세요.";
        }
        for (String line : readLines()) {
            if (line.split("\\|", 2)[0].equals(id)) {
                return "이미 사용 중인 아이디입니다.";
            }
        }
        String salt = toHex(randomBytes());
        String record = id + "|" + salt + ":" + hash(salt, password) + "|" + nickname + System.lineSeparator();
        try {
            Files.createDirectories(usersFile.getParent());
            Files.writeString(usersFile, record,
                    java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
            return null;
        } catch (IOException exception) {
            return "저장에 실패했습니다: " + exception.getMessage();
        }
    }

    private List<String> readLines() {
        try {
            return Files.isRegularFile(usersFile) ? Files.readAllLines(usersFile, StandardCharsets.UTF_8) : List.of();
        } catch (IOException exception) {
            return List.of();
        }
    }

    private byte[] randomBytes() {
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        return bytes;
    }

    private String hash(String saltHex, String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(fromHex(saltHex));
            return toHex(digest.digest(password.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256을 사용할 수 없습니다", exception);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            builder.append(Character.forDigit((value >> 4) & 0xF, 16));
            builder.append(Character.forDigit(value & 0xF, 16));
        }
        return builder.toString();
    }

    private static byte[] fromHex(String hex) {
        byte[] bytes = new byte[hex.length() / 2];
        for (int index = 0; index < bytes.length; index++) {
            bytes[index] = (byte) Integer.parseInt(hex.substring(index * 2, index * 2 + 2), 16);
        }
        return bytes;
    }
}
