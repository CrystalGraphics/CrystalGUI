package com.crystalgui.ui.service;

import com.crystalgraphics.platform.input.CgClipboard;

import javax.annotation.Nullable;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** The formats every {@link UiClipboard} starts with: text, HTML, files and pictures. */
final class TransferFormats {

    private TransferFormats() {
    }

    static List<TransferFormat<?>> builtIn() {
        return List.of(new Text(), new Html(), new Files(), new Picture());
    }

    @Nullable
    private static String utf8(@Nullable byte[] bytes) {
        return bytes == null ? null : new String(bytes, StandardCharsets.UTF_8);
    }

    private static final class Text implements TransferFormat<String> {
        @Override
        public Class<String> type() {
            return String.class;
        }

        @Override
        public List<String> formats() {
            return List.of(CgClipboard.TEXT);
        }

        @Override
        public void write(String text, Map<String, byte[]> forms) {
            forms.put(CgClipboard.TEXT, text.getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public String read(Function<String, byte[]> clipboard) {
            String text = utf8(clipboard.apply(CgClipboard.TEXT));
            // Systems rewrite line ends on the way through
            return text == null ? null : text.replace("\r\n", "\n");
        }
    }

    private static final class Html implements TransferFormat<TransferHtml> {
        @Override
        public Class<TransferHtml> type() {
            return TransferHtml.class;
        }

        @Override
        public List<String> formats() {
            return List.of(CgClipboard.HTML);
        }

        @Override
        public void write(TransferHtml html, Map<String, byte[]> forms) {
            forms.put(CgClipboard.HTML, html.html().getBytes(StandardCharsets.UTF_8));
        }

        @Override
        public TransferHtml read(Function<String, byte[]> clipboard) {
            String html = utf8(clipboard.apply(CgClipboard.HTML));
            return html == null ? null : new TransferHtml(html);
        }
    }

    private static final class Picture implements TransferFormat<TransferPicture> {
        @Override
        public Class<TransferPicture> type() {
            return TransferPicture.class;
        }

        @Override
        public List<String> formats() {
            return List.of(CgClipboard.PNG, CgClipboard.BITMAP);
        }

        @Override
        public void write(TransferPicture picture, Map<String, byte[]> forms) {
            forms.put(CgClipboard.PNG, picture.png());
            forms.put(CgClipboard.BITMAP, picture.bitmap());
        }

        @Override
        public TransferPicture read(Function<String, byte[]> clipboard) {
            byte[] png = clipboard.apply(CgClipboard.PNG);
            if (png != null) return TransferPicture.ofFile(png);
            byte[] bitmap = clipboard.apply(CgClipboard.BITMAP);
            return bitmap == null ? null : TransferPicture.ofBitmap(bitmap);
        }
    }

    private static final class Files implements TransferFormat<TransferFiles> {
        @Override
        public Class<TransferFiles> type() {
            return TransferFiles.class;
        }

        @Override
        public List<String> formats() {
            return List.of(CgClipboard.FILES);
        }

        @Override
        public void write(TransferFiles files, Map<String, byte[]> forms) {
            StringBuilder list = new StringBuilder();
            for (Path file : files.files()) {
                String uri = file.toUri().toString();
                // A folder's URI ends in a slash, which no file manager writes
                if (uri.endsWith("/")) uri = uri.substring(0, uri.length() - 1);
                list.append(uri).append("\r\n");
            }
            forms.put(CgClipboard.FILES, list.toString().getBytes(StandardCharsets.UTF_8));
            if (files.cut()) forms.put(CgClipboard.CUT, new byte[0]);
        }

        @Override
        public TransferFiles read(Function<String, byte[]> clipboard) {
            String list = utf8(clipboard.apply(CgClipboard.FILES));
            if (list == null) return null;
            List<Path> files = new ArrayList<>();
            for (String line : list.split("[\r\n]+")) {
                Path file = path(line);
                if (file != null) files.add(file);
            }
            return files.isEmpty() ? null : new TransferFiles(files, clipboard.apply(CgClipboard.CUT) != null);
        }

        @Nullable
        private static Path path(String line) {
            if (!line.startsWith("file:")) return null;
            try {
                URI uri = URI.create(line);
                // A share's server is the URI's authority, which Paths refuses
                if (uri.getAuthority() == null) return Paths.get(uri);
                return Paths.get("//" + uri.getAuthority() + uri.getPath());
            } catch (IllegalArgumentException | FileSystemNotFoundException e) {
                return null;
            }
        }
    }
}
