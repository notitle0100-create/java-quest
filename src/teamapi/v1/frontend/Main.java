package teamapi.v1.frontend;

import javax.swing.*;
import java.awt.*;

public class Main {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            JFrame frame = new JFrame("JAVA QUEST");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1440, 900);
            frame.setMinimumSize(new Dimension(1280, 800));
            frame.setLocationRelativeTo(null);

            CardLayout cards = new CardLayout();
            JPanel root = new JPanel(cards);

            Navigator navigator = screen -> cards.show(root, screen);

            root.add(new HomeScreen(navigator), Navigator.HOME);
            root.add(new GameSelectScreen(navigator), Navigator.GAME_SELECT);
            root.add(new BugHunterScreen(navigator), Navigator.BUG_HUNTER);
            root.add(new TypingScreen(navigator), Navigator.TYPING);

            frame.setContentPane(root);
            navigator.goTo(Navigator.HOME);

            frame.setVisible(true);
        });
    }
}