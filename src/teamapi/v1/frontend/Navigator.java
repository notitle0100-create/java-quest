package teamapi.v1.frontend;

public interface Navigator {

    String HOME = "HOME";
    String GAME_SELECT = "GAME_SELECT";
    String BUG_HUNTER = "BUG_HUNTER";
    String TYPING = "TYPING";

    void goTo(String screen);
}