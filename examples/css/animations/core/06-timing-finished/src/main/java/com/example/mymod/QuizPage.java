package com.example.mymod;

import com.crystalgui.style.animation.AnimationPhase;
import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.text.UIText;

public final class QuizPage extends UIElement {

    private static final String[] NAMES = {"Priya", "Ada", "Noah", "Leo", "Zoe", "Sam", "Mia", "Ben"};
    private static final int[] SCORES = {940, 870, 810, 760, 690, 640, 580, 420};

    private UIElement board = makeBoard();
    private UIText leosPoints;
    private int leosScore;

    public QuizPage() {
        addClass("stage");

        Button again = new Button("Again");
        again.onPressed.connect(() -> {
            board.removeSelf();
            board = makeBoard();
            insertAt(1, board);
        });

        Button score = new Button("New score");
        score.onPressed.connect(() -> {
            leosScore += 10;
            leosPoints.setText("" + leosScore);
            leosPoints.addClass("scored");
        });

        UIText title = new UIText("Top 8");
        title.addClass("title");
        append(title, board, box("buttons", again, score));
    }

    private UIElement makeBoard() {
        UIElement board = box("board");
        for (int i = 0; i < NAMES.length; i++) {
            UIText points = new UIText("" + SCORES[i]);
            points.addClass("points");
            points.onAnimation.connect(event -> {
                if (event.phase() == AnimationPhase.END) {
                    points.removeClass("scored");
                }
            });
            if (NAMES[i].equals("Leo")) {
                leosPoints = points;
                leosScore = SCORES[i];
            }

            UIElement row = box("row", box("place", new UIText("" + (i + 1))), new UIText(NAMES[i]), points);
            if (i == 0) {
                row.addClass("winner");
                row.append(box("crown"));
            }
            board.append(row);
        }
        return board;
    }

    private static UIElement box(String name, UIElement... inside) {
        UIElement box = new UIElement();
        box.addClass(name);
        box.append(inside);
        return box;
    }
}
