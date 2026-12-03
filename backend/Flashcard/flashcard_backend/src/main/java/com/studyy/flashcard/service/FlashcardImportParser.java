package com.studyy.flashcard.service;

import com.studyy.flashcard.dto.FlashcardInput;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Đọc tệp nhập thành danh sách thẻ.
 *
 * <ul>
 *   <li>{@code .txt}, {@code .md}: mỗi dòng một thẻ, tách bằng dấu gạch ngang có
 *       khoảng trắng hai bên ({@code thuật ngữ - định nghĩa}). Không có thì tách
 *       ở dấu gạch ngang đầu tiên. Bỏ dòng trống, dòng tiêu đề {@code #}, và tiền
 *       tố gạch đầu dòng hoặc số thứ tự dạng {@code 3)}.</li>
 *   <li>{@code .csv}: cột 1 là thuật ngữ, cột 2 là định nghĩa; hỗ trợ dấu nháy kép,
 *       dòng tiêu đề và BOM. Dấu phân cách là {@code ,}, {@code ;} hoặc tab.</li>
 * </ul>
 *
 * {@code .xlsx} chưa được hỗ trợ.
 */
public final class FlashcardImportParser {

    public static final int MAX_CARDS = 500;
    public static final int MAX_BYTES = 5 * 1024 * 1024;

    /** Ô dài hơn mức này chắc chắn vượt giới hạn định nghĩa (2000), nên dừng đọc sớm. */
    private static final int MAX_CELL = 2001;

    private static final Pattern LINE_PREFIX =
            Pattern.compile("^(?:[-*+\\u2022]\\s+|\\d+[).]\\s+)");
    private static final Pattern SPACED_DASH = Pattern.compile("\\s[-\\u2013\\u2014]\\s");

    private static final Set<String> HEADER_TERMS =
            Set.of("term", "front", "thuật ngữ", "thuat ngu", "mặt trước", "mat truoc");
    private static final Set<String> HEADER_DEFINITIONS =
            Set.of("definition", "back", "định nghĩa", "dinh nghia", "mặt sau", "mat sau");

    private FlashcardImportParser() {
        throw new AssertionError("Khong tao instance cho FlashcardImportParser");
    }

    public static List<FlashcardInput> parse(String filename, byte[] data) {

        if (data == null || data.length == 0) {
            throw new IllegalArgumentException("Tệp nhập đang trống");
        }

        if (data.length > MAX_BYTES) {
            throw new IllegalArgumentException("Tệp nhập tối đa " + (MAX_BYTES / (1024 * 1024)) + " MB");
        }

        String extension = extensionOf(filename);

        String text = new String(data, StandardCharsets.UTF_8);
        if (!text.isEmpty() && text.charAt(0) == '\uFEFF') {
            text = text.substring(1);
        }

        List<FlashcardInput> cards;
        switch (extension) {
            case "txt":
            case "md":
                cards = parseText(text);
                break;
            case "csv":
                cards = parseCsv(text);
                break;
            default:
                throw new IllegalArgumentException(
                        "Chỉ hỗ trợ tệp .txt, .md và .csv (nhận được: ." + extension + ")");
        }

        if (cards.isEmpty()) {
            throw new IllegalArgumentException("Tệp không có thẻ nào");
        }

        return cards;
    }

    private static String extensionOf(String filename) {

        if (filename == null) {
            throw new IllegalArgumentException("Thiếu tên tệp");
        }

        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            throw new IllegalArgumentException("Tên tệp phải có đuôi .txt, .md hoặc .csv");
        }

        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    // ------------------------------------------------------------------ text

    private static List<FlashcardInput> parseText(String text) {

        List<FlashcardInput> cards = new ArrayList<>();
        int lineNumber = 0;

        for (java.util.Iterator<String> it = text.lines().iterator(); it.hasNext(); ) {

            String line = it.next().strip();
            lineNumber++;
            int i = lineNumber - 1;

            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            if (line.length() > 2 * MAX_CELL) {
                throw new IllegalArgumentException("Dòng " + lineNumber + ": dòng quá dài");
            }

            line = LINE_PREFIX.matcher(line).replaceFirst("").strip();

            String term;
            String definition;

            Matcher dash = SPACED_DASH.matcher(line);
            if (dash.find()) {
                term = line.substring(0, dash.start());
                definition = line.substring(dash.end());
            } else {
                int index = line.indexOf('-');
                if (index <= 0) {
                    throw badLine(i + 1);
                }
                term = line.substring(0, index);
                definition = line.substring(index + 1);
            }

            term = term.strip();
            definition = definition.strip();

            if (term.isEmpty() || definition.isEmpty()) {
                throw badLine(i + 1);
            }

            add(cards, term, definition);
        }

        return cards;
    }

    private static IllegalArgumentException badLine(int line) {
        return new IllegalArgumentException(
                "Dòng " + line + ": cần dạng \"thuật ngữ - định nghĩa\"");
    }

    // ------------------------------------------------------------------- csv

    private record Row(int line, List<String> cells) {
    }

    private static List<FlashcardInput> parseCsv(String text) {

        List<FlashcardInput> cards = new ArrayList<>();
        boolean first = true;

        for (Row row : readRows(text, detectDelimiter(text))) {

            List<String> cells = row.cells();

            if (cells.stream().allMatch(cell -> cell.isBlank())) {
                continue;
            }

            if (first) {
                first = false;
                if (isHeader(cells)) {
                    continue;
                }
            }

            if (cells.size() < 2
                    || cells.get(0).strip().isEmpty()
                    || cells.get(1).strip().isEmpty()) {
                throw new IllegalArgumentException(
                        "Dòng " + row.line() + ": cần hai cột thuật ngữ và định nghĩa");
            }

            add(cards, cells.get(0).strip(), cells.get(1).strip());
        }

        return cards;
    }

    private static boolean isHeader(List<String> cells) {
        return cells.size() >= 2
                && HEADER_TERMS.contains(cells.get(0).strip().toLowerCase(Locale.ROOT))
                && HEADER_DEFINITIONS.contains(cells.get(1).strip().toLowerCase(Locale.ROOT));
    }

    private static char detectDelimiter(String text) {

        int end = text.indexOf('\n');
        String head = end < 0 ? text : text.substring(0, end);

        int commas = count(head, ',');
        int semicolons = count(head, ';');
        int tabs = count(head, '\t');

        if (semicolons > commas && semicolons >= tabs) {
            return ';';
        }
        if (tabs > commas) {
            return '\t';
        }
        return ',';
    }

    private static int count(String text, char ch) {
        int total = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == ch) {
                total++;
            }
        }
        return total;
    }

    private static List<Row> readRows(String text, char delimiter) {

        List<Row> rows = new ArrayList<>();
        List<String> cells = new ArrayList<>();
        StringBuilder cell = new StringBuilder();

        boolean quoted = false;
        int line = 1;
        int rowLine = 1;

        for (int i = 0; i < text.length(); i++) {

            char ch = text.charAt(i);

            if (quoted) {
                if (ch == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        cell.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    if (ch == '\n') {
                        line++;
                    }
                    appendChecked(cell, ch, line);
                }
            } else if (ch == '"' && cell.length() == 0) {
                quoted = true;
            } else if (ch == delimiter) {
                cells.add(cell.toString());
                cell.setLength(0);
            } else if (ch == '\r') {
                continue;
            } else if (ch == '\n') {
                cells.add(cell.toString());
                cell.setLength(0);
                // Dong trong khong tao Row: tep toan "\n" khong duoc phinh bo nho.
                if (!isBlankRow(cells)) {
                    addRow(rows, new Row(rowLine, cells));
                }
                cells = new ArrayList<>();
                line++;
                rowLine = line;
            } else {
                appendChecked(cell, ch, line);
            }
        }

        if (cell.length() > 0 || !cells.isEmpty()) {
            cells.add(cell.toString());
            if (!isBlankRow(cells)) {
                addRow(rows, new Row(rowLine, cells));
            }
        }

        return rows;
    }

    private static boolean isBlankRow(List<String> cells) {
        for (String cell : cells) {
            if (!cell.isBlank()) {
                return false;
            }
        }
        return true;
    }

    /** Cho phep them 1 dong tieu de so voi so the toi da. */
    private static void addRow(List<Row> rows, Row row) {
        if (rows.size() >= MAX_CARDS + 1) {
            throw new IllegalArgumentException("Mỗi bộ tối đa " + MAX_CARDS + " thẻ");
        }
        rows.add(row);
    }

    private static void appendChecked(StringBuilder cell, char ch, int line) {
        if (cell.length() >= MAX_CELL) {
            throw new IllegalArgumentException("Dòng " + line + ": ô quá dài");
        }
        cell.append(ch);
    }

    // ---------------------------------------------------------------- chung

    private static void add(List<FlashcardInput> cards, String term, String definition) {

        if (cards.size() >= MAX_CARDS) {
            throw new IllegalArgumentException("Mỗi bộ tối đa " + MAX_CARDS + " thẻ");
        }

        cards.add(new FlashcardInput(term, definition));
    }
}
