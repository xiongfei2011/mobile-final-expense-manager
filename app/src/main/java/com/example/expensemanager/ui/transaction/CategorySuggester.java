package com.example.expensemanager.ui.transaction;

import androidx.annotation.Nullable;

import com.example.expensemanager.data.local.DefaultCategories;
import com.example.expensemanager.data.model.CategoryEntity;

import java.text.Normalizer;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Suggests a category from a transaction note using whole-word normalized keyword matching.
 *
 * <p>Rules:
 * <ul>
 *   <li>Only considers categories matching the selected transaction type ({@code INCOME} or {@code EXPENSE}).</li>
 *   <li>Normalizes Vietnamese accents and punctuation so accented and unaccented notes match equally.</li>
 *   <li>Matches whole words/phrases to avoid substring false positives (e.g. "xet nghiem" never matches "xe").</li>
 *   <li>Multi-word phrases score higher than single words; multiple matching keywords accumulate score;
 *       ties break by earliest match in the note.</li>
 *   <li>Custom categories whose name appears in the note receive a +1 bonus over default categories.</li>
 *   <li>Returns {@code null} when no keyword matches so the user can choose manually.</li>
 * </ul>
 */
public final class CategorySuggester {
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NON_ALNUM = Pattern.compile("[^a-z0-9]+");

    private static final Map<String, String[]> KEYWORDS_BY_DEFAULT_ID;

    static {
        Map<String, String[]> map = new HashMap<>();
        map.put("sys_food", new String[]{
                "an uong", "an sang", "an trua", "an toi", "an vat", "an dem",
                "com", "pho", "bun", "mi", "banh mi", "chao", "xoi",
                "ca phe", "cafe", "coffee", "tra sua", "tra da", "sinh to", "nuoc ngot", "nuoc ep",
                "nhau", "lau", "nuong", "bia", "do an", "quan an", "nha hang", "tiem banh",
                "highlands", "starbucks", "kfc", "lotteria", "jollibee", "pizza", "sushi",
                "breakfast", "lunch", "dinner", "food", "drink"
        });
        map.put("sys_transport", new String[]{
                "di lai", "do xang", "xang", "dau", "grab", "be", "xanh sm", "taxi", "xe om",
                "xe buyt", "bus", "metro", "ve xe", "ve tau", "ve may bay", "gui xe", "ve gui xe",
                "cao toc", "qua pha", "sua xe", "rua xe", "thay nhot", "lop xe", "uber",
                "parking", "fuel", "gas"
        });
        map.put("sys_bills", new String[]{
                "hoa don", "tien dien", "dien", "tien nuoc", "nuoc", "internet", "wifi", "mang",
                "cap quang", "4g", "5g", "nap card", "nap dien thoai", "cuoc dien thoai",
                "tien nha", "thue nha", "phong tro", "chung cu", "phi dich vu", "tien rac",
                "truyen hinh", "bill", "electric", "water", "rent"
        });
        map.put("sys_shopping", new String[]{
                "mua sam", "mua do", "shopee", "lazada", "tiki", "tiktok shop",
                "sieu thi", "bach hoa", "coopmart", "winmart", "lotte mart", "aeon", "gs25", "circle k",
                "quan ao", "ao", "quan", "giay", "dep", "tui xach", "my pham", "son", "nuoc hoa",
                "do gia dung", "shopping", "mall"
        });
        map.put("sys_education", new String[]{
                "giao duc", "hoc phi", "sach", "vo", "but", "tai lieu", "khoa hoc", "hoc them",
                "tieng anh", "ielts", "toeic", "le phi thi", "on thi", "van phong pham",
                "gia su", "hoc bong", "book", "course", "tuition"
        });
        map.put("sys_entertainment", new String[]{
                "giai tri", "xem phim", "rap phim", "cgv", "lotte cinema", "galaxy", "bhd", "ve phim",
                "netflix", "spotify", "youtube", "game", "nap game", "karaoke",
                "du lich", "khach san", "homestay", "ve cong vien", "bowling", "billiards", "concert",
                "movie", "cinema", "travel"
        });
        map.put("sys_health", new String[]{
                "suc khoe", "kham benh", "benh vien", "phong kham", "thuoc", "nha thuoc",
                "pharmacity", "long chau", "an khang", "bac si", "nha khoa", "nho rang", "tram rang",
                "gym", "yoga", "tap the duc", "bao hiem y te", "xet nghiem", "vitamin",
                "doctor", "hospital", "medicine", "pharmacy"
        });
        map.put(DefaultCategories.INTEREST_EXPENSE, new String[]{
                "lai vay", "tra lai", "tien lai vay"
        });
        map.put("sys_salary", new String[]{
                "luong", "tien luong", "nhan luong", "luong thang", "tam ung luong",
                "part time", "freelance", "salary", "payroll"
        });
        map.put("sys_bonus", new String[]{
                "thuong", "tien thuong", "thuong tet", "thuong du an", "kpi",
                "hoa hong", "li xi", "qua tang", "bonus", "commission"
        });
        map.put(DefaultCategories.INTEREST_INCOME, new String[]{
                "lai cho vay", "thu lai", "lai tiet kiem", "lai ngan hang", "tien lai"
        });
        KEYWORDS_BY_DEFAULT_ID = Collections.unmodifiableMap(map);
    }

    private CategorySuggester() {
    }

    @Nullable
    public static CategoryEntity suggest(@Nullable String note, String transactionType,
                                         @Nullable List<CategoryEntity> categories) {
        if (note == null || categories == null || categories.isEmpty()) {
            return null;
        }
        String normalized = normalize(note);
        if (normalized.isEmpty()) {
            return null;
        }
        String paddedNote = " " + normalized + " ";

        CategoryEntity bestCategory = null;
        int bestScore = 0;
        int bestFirstIndex = Integer.MAX_VALUE;

        for (CategoryEntity category : categories) {
            if (!transactionType.equals(category.type)) {
                continue;
            }
            if (DefaultCategories.OTHER_EXPENSE.equals(category.id)
                    || DefaultCategories.OTHER_INCOME.equals(category.id)) {
                continue;
            }

            int score = 0;
            int firstIndex = Integer.MAX_VALUE;

            // Match user-created category names directly against the note.
            if (!category.isDefault()) {
                String customName = normalize(category.name);
                if (!customName.isEmpty()) {
                    int idx = paddedNote.indexOf(" " + customName + " ");
                    if (idx >= 0) {
                        score += wordCount(customName) + 1;
                        firstIndex = idx;
                    }
                }
            }

            String[] keywords = KEYWORDS_BY_DEFAULT_ID.get(category.id);
            if (keywords != null) {
                for (String kw : keywords) {
                    int idx = paddedNote.indexOf(" " + kw + " ");
                    if (idx >= 0) {
                        score += wordCount(kw);
                        if (idx < firstIndex) {
                            firstIndex = idx;
                        }
                    }
                }
            }

            if (score > bestScore || (score > 0 && score == bestScore && firstIndex < bestFirstIndex)) {
                bestScore = score;
                bestFirstIndex = firstIndex;
                bestCategory = category;
            }
        }
        return bestCategory;
    }

    /** Accent-free lower-case words; the chatbot matches questions the same way. */
    public static String normalize(String text) {
        String replaced = text.replace('đ', 'd').replace('Đ', 'd');
        String decomposed = Normalizer.normalize(replaced, Normalizer.Form.NFD);
        String noMarks = COMBINING_MARKS.matcher(decomposed).replaceAll("").toLowerCase(Locale.ROOT);
        return NON_ALNUM.matcher(noMarks).replaceAll(" ").trim();
    }

    private static int wordCount(String normalizedPhrase) {
        int count = 1;
        for (int i = 0; i < normalizedPhrase.length(); i++) {
            if (normalizedPhrase.charAt(i) == ' ') {
                count++;
            }
        }
        return count;
    }
}
