package kr.ac.kyonggi.javaquest;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/** Memory-card game that pairs Java code with the concept it represents. */
final class MatchingGamePanel extends GamePanelBase {
    private final boolean challenge;
    private final List<Card> deck = new ArrayList<>();
    private final List<JButton> buttons = new ArrayList<>();
    private final JLabel feedback = Theme.label("카드를 두 장씩 뒤집어 Java 개념의 짝을 찾아보세요.", 14, Theme.MUTED);
    private final JLabel progress = Theme.label("찾은 짝 0 / 2", 14, Theme.PURPLE_DARK);
    private Card firstCard;
    private JButton firstButton;
    private boolean locked;
    private int matched;
    private Timer mismatchTimer;

    MatchingGamePanel(JavaQuestFrame frame, LearningService service, Mission mission, boolean challenge) {
        super(frame, service, mission);
        this.challenge = challenge;
        List<Map.Entry<String, String>> concepts = new ArrayList<>(mission.matchingPairs().entrySet());
        int pairLimit = challenge ? concepts.size() : Math.min(2, concepts.size());
        for (int index = 0; index < pairLimit; index++) {
            Map.Entry<String, String> pair = concepts.get(index);
            deck.add(new Card(pair.getKey(), pair.getKey(), true));
            deck.add(new Card(pair.getKey(), pair.getValue(), false));
        }
        Collections.shuffle(deck);

        addGameHeader("Java 코드와 개념 카드를 기억해 짝을 맞추세요.");
        JPanel title = panelCard();
        title.setLayout(new BoxLayout(title, BoxLayout.Y_AXIS));
        title.add(Theme.heading("개념 카드 짝 맞추기"));
        title.add(Box.createVerticalStrut(4));
        title.add(Theme.label(challenge ? "도전 단계 · 4×4 카드" : "쉬움 단계 · 2×2 카드", 14, Theme.PURPLE));
        title.add(Box.createVerticalStrut(8));
        title.add(progress);
        add(title);
        add(Box.createVerticalStrut(12));

        int columns = deck.size() == 16 ? 4 : 2;
        int rows = (deck.size() + columns - 1) / columns;
        JPanel grid = new JPanel(new GridLayout(rows, columns, 12, 12));
        grid.setOpaque(false);
        grid.setMaximumSize(new Dimension(900, challenge ? 430 : 260));
        for (Card card : deck) {
            JButton button = new JButton("?");
            button.setFont(new Font("Malgun Gothic", Font.BOLD, 29));
            button.setForeground(Color.WHITE);
            button.setBackground(Theme.PURPLE);
            button.setOpaque(true);
            button.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.PURPLE_DARK, 2),
                    BorderFactory.createEmptyBorder(12, 10, 12, 10)));
            button.setFocusPainted(false);
            button.setToolTipText("뒤집어서 카드 내용을 확인하세요.");
            button.addActionListener(event -> reveal(card, button));
            buttons.add(button);
            grid.add(button);
        }
        JPanel center = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 0, 0));
        center.setOpaque(false);
        center.add(grid);
        add(center);
        add(Box.createVerticalStrut(12));
        feedback.setAlignmentX(LEFT_ALIGNMENT);
        add(feedback);
        add(Box.createVerticalStrut(10));
        JPanel hint = panelCard();
        hint.add(Theme.label("🐉 기룡이의 힌트  " + mission.hint(), 14, Theme.PURPLE_DARK));
        add(hint);
    }

    private void reveal(Card card, JButton button) {
        if (locked || !button.isEnabled() || card == firstCard) {
            return;
        }
        showFace(card, button);
        if (firstCard == null) {
            firstCard = card;
            firstButton = button;
            return;
        }
        Card second = card;
        JButton secondButton = button;
        if (firstCard.key.equals(second.key) && firstCard.isCode != second.isCode) {
            firstButton.setBackground(new Color(44, 166, 107));
            secondButton.setBackground(new Color(44, 166, 107));
            firstButton.setEnabled(false);
            secondButton.setEnabled(false);
            matched++;
            progress.setText("찾은 짝 " + matched + " / " + (deck.size() / 2));
            feedback.setText("짝을 찾았어요! 다음 카드를 뒤집어 보세요.");
            feedback.setForeground(Theme.GREEN);
            clearFirst();
            if (matched == deck.size() / 2) {
                completeWithChallenge(matched * 500, challenge ? 2 : 1, challenge);
            }
        } else {
            locked = true;
            feedback.setText("아직 짝이 아니에요. 카드를 기억해 두세요!");
            feedback.setForeground(Theme.RED);
            mismatchTimer = new Timer(850, event -> {
                hideFace(firstCard, firstButton);
                hideFace(second, secondButton);
                clearFirst();
                locked = false;
                mismatchTimer.stop();
            });
            mismatchTimer.setRepeats(false);
            mismatchTimer.start();
        }
    }

    private void showFace(Card card, JButton button) {
        String prefix = card.isCode ? "<b>코드</b><br>" : "<b>뜻</b><br>";
        button.setText("<html><center>" + prefix + escape(card.text) + "</center></html>");
        button.setFont(new Font(card.isCode ? Font.MONOSPACED : "Malgun Gothic", Font.PLAIN, 14));
        button.setForeground(Theme.INK);
        button.setBackground(Color.WHITE);
        button.setToolTipText(card.text);
    }

    private void hideFace(Card card, JButton button) {
        if (card == null || button == null || !button.isEnabled()) {
            return;
        }
        button.setText("?");
        button.setFont(new Font("Malgun Gothic", Font.BOLD, 29));
        button.setForeground(Color.WHITE);
        button.setBackground(Theme.PURPLE);
        button.setToolTipText("뒤집어서 카드 내용을 확인하세요.");
    }

    private void clearFirst() {
        firstCard = null;
        firstButton = null;
    }

    @Override
    void stopGame() {
        if (mismatchTimer != null) {
            mismatchTimer.stop();
        }
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private record Card(String key, String text, boolean isCode) { }
}
