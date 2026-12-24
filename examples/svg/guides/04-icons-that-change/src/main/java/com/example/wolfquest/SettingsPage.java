package com.example.wolfquest;

import com.crystalgui.ui.dom.UIElement;
import com.crystalgui.widget.control.Button;
import com.crystalgui.widget.control.Slider;
import com.crystalgui.widget.svg.SvgElement;
import com.crystalgui.widget.text.UIText;

public final class SettingsPage extends UIElement {

    private final SvgElement menu = icon("menu");
    private final SvgElement eye = icon("eye");
    private final SvgElement volume = icon("volume");
    private final SvgElement battery = icon("battery");
    private final SvgElement theme = icon("theme");

    private final UIElement links = new UIElement();
    private final UIText percent = new UIText("");
    private final UIText money = new UIText("");
    private int charge = 60;

    public SettingsPage() {
        addClass("page");

        UIText title = new UIText("Quick settings");
        title.addClass("title");
        UIElement top = new UIElement();
        top.addClass("top");
        top.append(button(menu, this::openMenu), title, percent, battery);

        links.addClass("links");
        links.append(new UIText("Network"), new UIText("Display"), new UIText("Account"));

        Slider slider = new Slider();
        slider.setRange(0, 100);
        slider.setValue(70);
        slider.attachListener(this::setVolume);
        Button plugIn = new Button("Charge it");
        plugIn.onPressed.connect(() -> setCharge(Math.min(100, charge + 20)));
        Button use = new Button("Use it");
        use.onPressed.connect(() -> setCharge(Math.max(0, charge - 20)));

        append(top, links,
                row("Sound", slider, volume),
                row("Savings", money, button(eye, this::hideMoney)),
                row("Dark mode", new UIElement(), button(theme, this::changeTheme)),
                row("Battery", plugIn, use));

        setVolume(70);
        setCharge(60);
        showMoney(true);
        theme.addClass("night");
    }

    private void openMenu() {
        boolean open = !menu.hasClass("open");
        menu.toggleClass("open", open);
        links.toggleClass("open", open);
    }

    private void hideMoney() {
        showMoney(eye.hasClass("off"));
    }

    private void showMoney(boolean show) {
        eye.toggleClass("off", !show);
        money.setText(show ? "2,480.50" : "\u2022\u2022\u2022\u2022\u2022");
    }

    private void setVolume(float level) {
        volume.toggleClass("muted", level == 0);
        volume.toggleClass("quiet", level > 0);
        volume.toggleClass("loud", level >= 50);
    }

    private void setCharge(int level) {
        charge = level;
        percent.setText(level + "%");
        battery.setVariable("--charge", "" + level / 100f);
        battery.toggleClass("low", level <= 20);
    }

    private void changeTheme() {
        boolean night = !theme.hasClass("night");
        theme.toggleClass("night", night);
        toggleClass("day", !night);
    }

    // The drawing textures/gui/<name>.svg
    private static SvgElement icon(String name) {
        SvgElement icon = new SvgElement("wolfquest:textures/gui/" + name + ".svg");
        icon.addClass("icon");
        icon.addClass(name);
        return icon;
    }

    private static Button button(SvgElement icon, Runnable action) {
        Button button = new Button();
        button.addClass("tool");
        button.append(icon);
        button.onPressed.connect(action::run);
        return button;
    }

    private static UIElement row(String name, UIElement middle, UIElement end) {
        UIText words = new UIText(name);
        words.addClass("name");
        middle.addClass("middle");
        UIElement row = new UIElement();
        row.addClass("row");
        row.append(words, middle, end);
        return row;
    }
}
