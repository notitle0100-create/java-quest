package demo;

import keywordfall.KeywordBank;
import keywordfall.KeywordFallManager;
import keywordfall.KeywordFallState;
import keywordfall.PlayerAccess;
import keywordfall.ResultRecorder;
import teamapi.v1.Game;
import teamapi.v1.GameResult;
import teamapi.v1.GameStatus;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.nio.file.Path;

/** 키워드 낙하 임시 데모 창. 로직 확인용이며 실제 화면이 아니다. 방향키 ← → 또는 A, D로 이동. */
public class KeywordFallDemo {

    private final KeywordFallManager mgr;
    private final JFrame frame = new JFrame("키워드 낙하 데모");
    private final GamePanel panel = new GamePanel();
    private final JComboBox<ChapterItem> chapterBox = new JComboBox<>();
    private final JButton startButton = new JButton("START");
    private final Timer ticker;

    private String gameId;
    private KeywordFallState state;
    private boolean leftDown;
    private boolean rightDown;

    public KeywordFallDemo(KeywordBank bank) {
        PlayerAccess access = new PlayerAccess() {
            public boolean isLoggedInAs(String id) { return id.equals("test01"); }
            public boolean isUnlocked(String id, int chapter) { return true; }
        };
        ResultRecorder recorder = r -> System.out.println("[저장] " + r);
        mgr = new KeywordFallManager(access, recorder, bank);
        for (int chapterId : bank.chapterIds()) {
            chapterBox.addItem(new ChapterItem(chapterId, bank.chapterTitle(chapterId)));
        }

        startButton.setFont(startButton.getFont().deriveFont(Font.BOLD, 16f));
        startButton.addActionListener(e -> startGame());

        panel.setFocusable(true);
        panel.addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { onKey(e.getKeyCode(), true); }
            @Override public void keyReleased(KeyEvent e) { onKey(e.getKeyCode(), false); }
        });

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 6));
        bottom.add(new JLabel("챕터"));
        bottom.add(chapterBox);
        bottom.add(startButton);

        frame.setLayout(new BorderLayout());
        frame.add(panel, BorderLayout.CENTER);
        frame.add(bottom, BorderLayout.SOUTH);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.pack();
        frame.setResizable(false);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        ticker = new Timer(16, e -> onTick());
    }

    private void startGame() {
        try {
            Game g = mgr.startGame("test01", ((ChapterItem) chapterBox.getSelectedItem()).id());
            gameId = g.gameId();
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(frame, ex.getMessage());
            return;
        }
        leftDown = false;
        rightDown = false;
        startButton.setEnabled(false);
        chapterBox.setEnabled(false);
        panel.requestFocusInWindow();
        ticker.start();
    }

    private void onKey(int code, boolean down) {
        if (gameId == null || !ticker.isRunning()) return;
        if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) leftDown = down;
        else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D) rightDown = down;
        else return;
        try {
            mgr.setMoveDirection(gameId, (rightDown ? 1 : 0) - (leftDown ? 1 : 0));
        } catch (IllegalStateException ignored) {
            // 이미 끝난 게임이면 다음 tick에서 결과를 처리한다.
        }
    }

    private void onTick() {
        state = mgr.getState(gameId);
        panel.repaint();
        Game g = mgr.getGame(gameId);
        if (g.status() == GameStatus.FINISHED) {
            ticker.stop();
            showResult();
        }
    }

    private void showResult() {
        try {
            GameResult r = mgr.endGame(gameId);
            String head = state.health() <= 0 ? "체력이 모두 소진되었습니다" : "게임 종료";
            JOptionPane.showMessageDialog(frame,
                    head + "\n주제: " + state.topicName()
                            + "\n받은 정답 " + r.correctCount() + " / " + r.totalQuestionCount()
                            + "\n최종 점수 " + r.finalScore() + "점, 별 " + r.stars() + "개"
                            + ", 클리어 " + r.cleared());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(frame, "결과 저장 실패: " + ex.getMessage());
        }
        startButton.setEnabled(true);
        startButton.setText("다시 시작");
        chapterBox.setEnabled(true);
    }

    /** 챕터 선택 목록에 보여줄 항목: "번호. 주제 이름". */
    private record ChapterItem(int id, String title) {
        @Override
        public String toString() {
            return id + ". " + title;
        }
    }

    /** 게임 화면 그리기. 상태를 읽어 그리기만 하고 직접 수정하지 않는다. */
    private final class GamePanel extends JPanel {
        GamePanel() {
            setPreferredSize(new Dimension(KeywordFallManager.FIELD_WIDTH, KeywordFallManager.FIELD_HEIGHT));
            setBackground(new Color(24, 28, 40));
        }

        @Override
        protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            g.setColor(new Color(70, 78, 100));
            g.drawLine(0, h - 6, w, h - 6);

            if (state == null) {
                g.setColor(Color.WHITE);
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
                g.drawString("챕터를 고르고 START  (← → 또는 A D로 이동)", 100, h / 2 - 10);
                g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
                g.drawString("주제에 맞는 키워드는 받고, 아닌 키워드는 피하세요.", 120, h / 2 + 20);
                return;
            }

            Font itemFont = new Font(Font.MONOSPACED, Font.BOLD, 16);
            g.setFont(itemFont);
            FontMetrics fm = g.getFontMetrics();
            for (KeywordFallState.ItemView it : state.items()) {
                int tw = fm.stringWidth(it.label());
                int bw = tw + 18;
                int bh = 28;
                int bx = (int) it.x() - bw / 2;
                int by = (int) it.y() - bh / 2;
                g.setColor(new Color(52, 60, 86));
                g.fillRoundRect(bx, by, bw, bh, 12, 12);
                g.setColor(new Color(130, 150, 210));
                g.drawRoundRect(bx, by, bw, bh, 12, 12);
                g.setColor(Color.WHITE);
                g.drawString(it.label(), (int) it.x() - tw / 2, by + 19);
            }

            g.setColor(new Color(80, 220, 120));
            int pr = state.playerRadius();
            g.fillOval((int) (state.playerX() - pr), (int) (state.playerY() - pr), pr * 2, pr * 2);

            // 상단 안내: 주제, 점수, 체력, 시간
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
            g.setColor(new Color(255, 214, 90));
            g.drawString("주제: " + state.topicName(), 12, 26);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
            g.drawString("점수 " + state.score() + " / " + state.totalScore()
                    + "   받은 정답 " + state.caughtCorrect() + " / " + state.totalCorrect(), 12, 48);
            g.drawString(String.format("%.1f초", state.elapsedMillis() / 1000.0), w - 70, 26);
            StringBuilder hearts = new StringBuilder("체력 ");
            for (int i = 0; i < state.maxHealth(); i++) hearts.append(i < state.health() ? "♥ " : "♡ ");
            g.drawString(hearts.toString(), w - 120, 48);

            // 최근에 닿은 아이템 효과 (0.8초 동안)
            KeywordFallState.CatchEvent ev = state.lastEvent();
            if (ev != null && state.elapsedMillis() - ev.atMillis() < 800) {
                g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 28));
                g.setColor(ev.correct() ? new Color(90, 230, 140) : new Color(255, 90, 90));
                String msg = (ev.correct() ? "+10  " : "-1  ") + ev.label();
                g.drawString(msg, w / 2 - g.getFontMetrics().stringWidth(msg) / 2, h / 2);
            }
        }
    }

    public static void main(String[] args) {
        KeywordBank bank;
        try {
            bank = KeywordBank.load(Path.of("data"));
        } catch (IOException ex) {
            System.err.println("데이터 파일을 읽지 못했습니다: " + ex.getMessage());
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                    "데이터 파일을 읽지 못했습니다.\n" + ex.getMessage(), "오류", JOptionPane.ERROR_MESSAGE));
            return;
        }
        SwingUtilities.invokeLater(() -> new KeywordFallDemo(bank));
    }
}
