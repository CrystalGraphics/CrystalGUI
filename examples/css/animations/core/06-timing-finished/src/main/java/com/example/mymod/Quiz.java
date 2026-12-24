package com.example.mymod;

import com.crystalgui.application.ApplicationKind;

public final class Quiz {

    public static final ApplicationKind APP = ApplicationKind.define("mymod:quiz")
            .title("Quiz night")
            .window(w -> w.size(440, 600))
            .sheet("mymod:quiz")        // assets/mymod/ui/styles/quiz.css
            .routes(r -> r.page("main", app -> new QuizPage()))
            .start("main")
            .build();

    /** The wave of squares at the end of the lesson, finished. */
    public static final ApplicationKind YEAR = ApplicationKind.define("mymod:year")
            .title("A year of reading")
            .window(w -> w.size(560, 390))
            .sheet("mymod:year")
            .routes(r -> r.page("main", app -> new YearPage()))
            .start("main")
            .build();

    private Quiz() {
    }
}
