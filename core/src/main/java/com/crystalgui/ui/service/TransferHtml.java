package com.crystalgui.ui.service;

/**
 * A fragment of HTML, copied beside its plain text so that a program that takes formatting gets it.
 *
 * <pre>{@code
 * UiClipboard.process().put(TransferData.of(new TransferHtml("<b>Five</b> fangs"), "Five fangs"));
 * }</pre>
 */
public record TransferHtml(String html) {
}
