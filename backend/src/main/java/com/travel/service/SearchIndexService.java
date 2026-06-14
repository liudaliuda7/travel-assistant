package com.travel.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.travel.entity.*;
import com.travel.mapper.*;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import net.sourceforge.pinyin4j.PinyinHelper;
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType;
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat;
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType;
import net.sourceforge.pinyin4j.format.HanyuPinyinVCharType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

@Slf4j
@Service
public class SearchIndexService implements CommandLineRunner {

    @Autowired private ScenicSpotMapper scenicSpotMapper;
    @Autowired private HotelMapper hotelMapper;
    @Autowired private LocalFoodMapper localFoodMapper;
    @Autowired private TravelNoteMapper travelNoteMapper;
    @Autowired private TravelShareMapper travelShareMapper;
    @Autowired private ScenicCommentMapper scenicCommentMapper;
    @Autowired private QaQuestionMapper qaQuestionMapper;
    @Autowired private ChineseSegmenter segmenter;

    private final ConcurrentHashMap<String, Set<String>> invertedIndex = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, IndexDocument> docStore = new ConcurrentHashMap<>();
    private final List<SuggestItem> suggestItems = Collections.synchronizedList(new ArrayList<>());

    @Override
    public void run(String... args) {
        rebuildIndex();
    }

    public synchronized void rebuildIndex() {
        invertedIndex.clear();
        docStore.clear();
        suggestItems.clear();

        List<ScenicSpot> scenics = scenicSpotMapper.selectList(
                new QueryWrapper<ScenicSpot>().eq("status", 1));
        for (ScenicSpot s : scenics) indexScenic(s);

        List<Hotel> hotels = hotelMapper.selectList(
                new QueryWrapper<Hotel>().eq("status", 1));
        for (Hotel h : hotels) indexHotel(h);

        List<LocalFood> foods = localFoodMapper.selectList(
                new QueryWrapper<LocalFood>().eq("status", 1));
        for (LocalFood f : foods) indexFood(f);

        List<TravelNote> notes = travelNoteMapper.selectList(
                new QueryWrapper<TravelNote>().eq("status", 1).eq("audit_status", 1));
        for (TravelNote n : notes) indexNote(n);

        List<TravelShare> shares = travelShareMapper.selectList(
                new QueryWrapper<TravelShare>().eq("status", 1).eq("audit_status", 1));
        for (TravelShare s : shares) indexShare(s);

        List<ScenicComment> comments = scenicCommentMapper.selectList(
                new QueryWrapper<ScenicComment>().eq("deleted", 0));
        for (ScenicComment c : comments) indexComment(c);

        List<QaQuestion> questions = qaQuestionMapper.selectList(
                new QueryWrapper<QaQuestion>().eq("status", 1));
        for (QaQuestion q : questions) indexQuestion(q);

        log.info("Search index built: {} documents, {} tokens", docStore.size(), invertedIndex.size());
    }

    public void indexScenic(ScenicSpot s) {
        if (s == null || s.getId() == null) return;
        String docKey = "SCENIC_" + s.getId();
        IndexDocument doc = new IndexDocument();
        doc.setType("SCENIC");
        doc.setId(s.getId());
        doc.setName(s.getName());
        doc.setCity(s.getCity());
        doc.setCover(s.getCover());
        doc.setPrice(s.getTicketPrice());
        doc.setRating(s.getRating());
        doc.setDescription(truncate(s.getDescription(), 200));
        Map<String, String> extra = new HashMap<>();
        extra.put("level", s.getLevel());
        extra.put("address", s.getAddress());
        doc.setExtra(extra);
        indexDoc(docKey, doc, buildSearchText(s.getName(), s.getCity(), s.getAddress(), s.getDescription()));
        addSuggestItem(s.getName(), "SCENIC", s.getId());
    }

    public void indexHotel(Hotel h) {
        if (h == null || h.getId() == null) return;
        String docKey = "HOTEL_" + h.getId();
        IndexDocument doc = new IndexDocument();
        doc.setType("HOTEL");
        doc.setId(h.getId());
        doc.setName(h.getName());
        doc.setCity(h.getCity());
        doc.setCover(h.getCover());
        doc.setPrice(h.getPrice());
        doc.setRating(h.getRating());
        doc.setDescription(truncate(h.getDescription(), 200));
        Map<String, String> extra = new HashMap<>();
        extra.put("star", h.getStar() != null ? h.getStar().toString() : null);
        extra.put("address", h.getAddress());
        doc.setExtra(extra);
        indexDoc(docKey, doc, buildSearchText(h.getName(), h.getCity(), h.getAddress(), h.getDescription()));
        addSuggestItem(h.getName(), "HOTEL", h.getId());
    }

    public void indexFood(LocalFood f) {
        if (f == null || f.getId() == null) return;
        String docKey = "FOOD_" + f.getId();
        IndexDocument doc = new IndexDocument();
        doc.setType("FOOD");
        doc.setId(f.getId());
        doc.setName(f.getName());
        doc.setCity(f.getCity());
        doc.setCover(f.getCover());
        doc.setPrice(f.getPrice());
        doc.setRating(null);
        doc.setDescription(truncate(f.getDescription(), 200));
        doc.setExtra(new HashMap<>());
        indexDoc(docKey, doc, buildSearchText(f.getName(), f.getCity(), null, f.getDescription()));
        addSuggestItem(f.getName(), "FOOD", f.getId());
    }

    public void indexNote(TravelNote n) {
        if (n == null || n.getId() == null) return;
        String docKey = "NOTE_" + n.getId();
        IndexDocument doc = new IndexDocument();
        doc.setType("NOTE");
        doc.setId(n.getId());
        doc.setName(n.getTitle());
        doc.setCity(n.getCity());
        doc.setCover(n.getCover());
        doc.setPrice(null);
        doc.setRating(null);
        doc.setDescription(truncate(n.getContent(), 200));
        Map<String, String> extra = new HashMap<>();
        extra.put("likeCount", n.getLikeCount() != null ? n.getLikeCount().toString() : "0");
        extra.put("viewCount", n.getViewCount() != null ? n.getViewCount().toString() : "0");
        doc.setExtra(extra);
        indexDoc(docKey, doc, buildSearchText(n.getTitle(), n.getCity(), null, n.getContent()));
        addSuggestItem(n.getTitle(), "NOTE", n.getId());
    }

    public void indexShare(TravelShare s) {
        if (s == null || s.getId() == null) return;
        String docKey = "SHARE_" + s.getId();
        IndexDocument doc = new IndexDocument();
        doc.setType("SHARE");
        doc.setId(s.getId());
        doc.setName(s.getTitle());
        doc.setCity(s.getCity());
        doc.setCover(s.getCover());
        doc.setPrice(null);
        doc.setRating(null);
        doc.setDescription(truncate(s.getContent(), 200));
        Map<String, String> extra = new HashMap<>();
        extra.put("likeCount", s.getLikeCount() != null ? s.getLikeCount().toString() : "0");
        extra.put("viewCount", s.getViewCount() != null ? s.getViewCount().toString() : "0");
        doc.setExtra(extra);
        indexDoc(docKey, doc, buildSearchText(s.getTitle(), s.getCity(), null, s.getContent()));
        addSuggestItem(s.getTitle(), "SHARE", s.getId());
    }

    public void indexComment(ScenicComment c) {
        if (c == null || c.getId() == null) return;
        String docKey = "COMMENT_" + c.getId();
        IndexDocument doc = new IndexDocument();
        doc.setType("COMMENT");
        doc.setId(c.getId());
        ScenicSpot spot = scenicSpotMapper.selectById(c.getScenicId());
        String scenicName = spot != null ? spot.getName() : "";
        doc.setName(scenicName + " - " + truncate(c.getContent(), 30));
        doc.setCity(spot != null ? spot.getCity() : null);
        doc.setCover(spot != null ? spot.getCover() : null);
        doc.setPrice(null);
        doc.setRating(c.getRating() != null ? BigDecimal.valueOf(c.getRating()) : null);
        doc.setDescription(c.getContent());
        Map<String, String> extra = new HashMap<>();
        extra.put("scenicId", c.getScenicId() != null ? c.getScenicId().toString() : null);
        extra.put("scenicName", scenicName);
        doc.setExtra(extra);
        indexDoc(docKey, doc, buildSearchText(scenicName, null, null, c.getContent()));
    }

    public void indexQuestion(QaQuestion q) {
        if (q == null || q.getId() == null) return;
        String docKey = "QA_" + q.getId();
        IndexDocument doc = new IndexDocument();
        doc.setType("QA");
        doc.setId(q.getId());
        doc.setName(q.getTitle());
        doc.setCity(q.getCity());
        doc.setCover(null);
        doc.setPrice(null);
        doc.setRating(null);
        doc.setDescription(truncate(q.getContent(), 200));
        Map<String, String> extra = new HashMap<>();
        extra.put("answerCount", q.getAnswerCount() != null ? q.getAnswerCount().toString() : "0");
        extra.put("viewCount", q.getViewCount() != null ? q.getViewCount().toString() : "0");
        extra.put("tags", q.getTags());
        doc.setExtra(extra);
        indexDoc(docKey, doc, buildSearchText(q.getTitle(), q.getCity(), q.getTags(), q.getContent()));
        addSuggestItem(q.getTitle(), "QA", q.getId());
    }

    private void indexDoc(String docKey, IndexDocument doc, String searchText) {
        docStore.put(docKey, doc);
        Set<String> tokens = tokenize(searchText);
        for (String token : tokens) {
            invertedIndex.computeIfAbsent(token, k -> ConcurrentHashMap.newKeySet()).add(docKey);
        }
    }

    public void removeDocument(String type, Long id) {
        String docKey = type + "_" + id;
        docStore.remove(docKey);
        invertedIndex.values().forEach(set -> set.remove(docKey));
        suggestItems.removeIf(item -> item.getType().equals(type) && item.getId().equals(id));
    }

    public SearchResult search(String keyword, List<String> types, String city,
                               BigDecimal minPrice, BigDecimal maxPrice, String sortBy,
                               int page, int size) {
        if (StrUtil.isBlank(keyword)) return new SearchResult(0, Collections.emptyList(), Collections.emptyList());

        String normalizedKw = keyword.toLowerCase().trim();
        Set<String> queryTokens = tokenize(normalizedKw);

        Map<String, Double> scoreMap = new HashMap<>();
        for (String token : queryTokens) {
            Set<String> docKeys = invertedIndex.get(token);
            if (docKeys == null) continue;
            double weight = token.length() * 3.0;
            for (String dk : docKeys) {
                scoreMap.merge(dk, weight, Double::sum);
            }
        }

        // Exact name match bonus
        for (Map.Entry<String, Double> entry : scoreMap.entrySet()) {
            IndexDocument doc = docStore.get(entry.getKey());
            if (doc != null && doc.getName() != null) {
                String docName = doc.getName().toLowerCase();
                if (docName.contains(normalizedKw)) {
                    entry.setValue(entry.getValue() + 100.0);
                }
                if (docName.equals(normalizedKw)) {
                    entry.setValue(entry.getValue() + 200.0);
                }
            }
        }

        List<Map.Entry<String, Double>> ranked = new ArrayList<>(scoreMap.entrySet());
        ranked.sort((a, b) -> Double.compare(b.getValue(), a.getValue()));

        // Filter
        List<IndexDocument> filtered = new ArrayList<>();
        Set<String> cities = new HashSet<>();
        for (Map.Entry<String, Double> entry : ranked) {
            IndexDocument doc = docStore.get(entry.getKey());
            if (doc == null) continue;
            if (types != null && !types.isEmpty() && !types.contains(doc.getType())) continue;
            if (StrUtil.isNotBlank(city) && !city.equals(doc.getCity())) continue;
            if (minPrice != null && doc.getPrice() != null && doc.getPrice().compareTo(minPrice) < 0) continue;
            if (maxPrice != null && doc.getPrice() != null && doc.getPrice().compareTo(maxPrice) > 0) continue;
            filtered.add(doc);
            if (doc.getCity() != null) cities.add(doc.getCity());
        }

        // Sort
        if ("rating".equals(sortBy)) {
            filtered.sort((a, b) -> {
                BigDecimal ra = a.getRating() != null ? a.getRating() : BigDecimal.ZERO;
                BigDecimal rb = b.getRating() != null ? b.getRating() : BigDecimal.ZERO;
                return rb.compareTo(ra);
            });
        } else if ("price_asc".equals(sortBy)) {
            filtered.sort((a, b) -> {
                BigDecimal pa = a.getPrice() != null ? a.getPrice() : BigDecimal.ZERO;
                BigDecimal pb = b.getPrice() != null ? b.getPrice() : BigDecimal.ZERO;
                return pa.compareTo(pb);
            });
        } else if ("price_desc".equals(sortBy)) {
            filtered.sort((a, b) -> {
                BigDecimal pa = a.getPrice() != null ? a.getPrice() : BigDecimal.ZERO;
                BigDecimal pb = b.getPrice() != null ? b.getPrice() : BigDecimal.ZERO;
                return pb.compareTo(pa);
            });
        }

        int total = filtered.size();
        int from = (page - 1) * size;
        int to = Math.min(from + size, total);
        List<IndexDocument> pageList = from >= total ? Collections.emptyList() : filtered.subList(from, to);

        // Add highlighting
        List<Map<String, Object>> results = new ArrayList<>();
        for (IndexDocument doc : pageList) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", doc.getType());
            item.put("id", doc.getId());
            item.put("name", highlight(doc.getName(), keyword));
            item.put("city", doc.getCity());
            item.put("cover", doc.getCover());
            item.put("price", doc.getPrice());
            item.put("rating", doc.getRating());
            item.put("description", highlight(truncate(doc.getDescription(), 100), keyword));
            item.put("extra", doc.getExtra());
            results.add(item);
        }

        return new SearchResult(total, results, new ArrayList<>(cities));
    }

    public List<Map<String, Object>> suggest(String keyword, int limit) {
        if (StrUtil.isBlank(keyword)) return Collections.emptyList();
        String normalized = keyword.toLowerCase().trim();
        String pinyin = toPinyin(normalized);
        String initials = toInitials(normalized);

        List<Map<String, Object>> suggestions = new ArrayList<>();
        for (SuggestItem item : suggestItems) {
            if (suggestions.size() >= limit) break;
            boolean match = item.getNameLower().contains(normalized)
                    || item.getPinyin().contains(pinyin)
                    || item.getInitials().contains(initials)
                    || (normalized.length() >= 2 && item.getPinyin().contains(normalized));
            if (match) {
                Map<String, Object> m = new HashMap<>();
                m.put("text", item.getName());
                m.put("type", item.getType());
                m.put("id", item.getId());
                suggestions.add(m);
            }
        }
        return suggestions;
    }

    public Map<String, Object> getIndexStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalDocs", docStore.size());
        stats.put("totalTokens", invertedIndex.size());
        long scenicCount = docStore.values().stream().filter(d -> "SCENIC".equals(d.getType())).count();
        long hotelCount = docStore.values().stream().filter(d -> "HOTEL".equals(d.getType())).count();
        long foodCount = docStore.values().stream().filter(d -> "FOOD".equals(d.getType())).count();
        long noteCount = docStore.values().stream().filter(d -> "NOTE".equals(d.getType())).count();
        long shareCount = docStore.values().stream().filter(d -> "SHARE".equals(d.getType())).count();
        long commentCount = docStore.values().stream().filter(d -> "COMMENT".equals(d.getType())).count();
        stats.put("scenicCount", scenicCount);
        stats.put("hotelCount", hotelCount);
        stats.put("foodCount", foodCount);
        stats.put("noteCount", noteCount);
        stats.put("shareCount", shareCount);
        stats.put("commentCount", commentCount);
        return stats;
    }

    // --- Tokenization using dictionary-based Chinese segmentation ---

    Set<String> tokenize(String text) {
        if (StrUtil.isBlank(text)) return Collections.emptySet();
        Set<String> tokens = new HashSet<>();
        String normalized = text.toLowerCase().trim();
        if (normalized.length() > 500) normalized = normalized.substring(0, 500);

        // Dictionary-based word segmentation
        List<String> words = segmenter.segment(normalized);
        tokens.addAll(words);

        // Also add bigrams of segmented words for better recall on partial matches
        for (int i = 0; i < words.size() - 1; i++) {
            String combined = words.get(i) + words.get(i + 1);
            if (combined.length() <= 8) {
                tokens.add(combined);
            }
        }

        // Pinyin for each segmented word (enables pinyin search)
        for (String word : words) {
            if (word.length() >= 2) {
                String wordPinyin = toPinyin(word);
                if (wordPinyin.length() >= 2) {
                    tokens.add(wordPinyin);
                }
            }
        }

        // Full text pinyin + substrings (for pinyin prefix search)
        String fullPinyin = toPinyin(normalized);
        if (fullPinyin.length() >= 2) {
            tokens.add(fullPinyin);
            for (int len = 2; len <= Math.min(fullPinyin.length(), 10); len++) {
                for (int i = 0; i <= fullPinyin.length() - len; i++) {
                    tokens.add(fullPinyin.substring(i, i + len));
                }
            }
        }

        // Pinyin initials (first letter of each char)
        String initials = toInitials(normalized);
        if (initials.length() >= 2) {
            tokens.add(initials);
        }

        // Full text as exact match token
        if (normalized.length() >= 2 && normalized.length() <= 20) {
            tokens.add(normalized);
        }

        return tokens;
    }

    private static final HanyuPinyinOutputFormat PINYIN_FORMAT = new HanyuPinyinOutputFormat();
    static {
        PINYIN_FORMAT.setCaseType(HanyuPinyinCaseType.LOWERCASE);
        PINYIN_FORMAT.setToneType(HanyuPinyinToneType.WITHOUT_TONE);
        PINYIN_FORMAT.setVCharType(HanyuPinyinVCharType.WITH_V);
    }

    private String toPinyin(String text) {
        if (text == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (isChinese(c)) {
                try {
                    String[] arr = PinyinHelper.toHanyuPinyinStringArray(c, PINYIN_FORMAT);
                    if (arr != null && arr.length > 0) sb.append(arr[0]);
                } catch (Exception ignored) {}
            } else if (Character.isLetterOrDigit(c)) {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString();
    }

    private String toInitials(String text) {
        if (text == null) return "";
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (isChinese(c)) {
                try {
                    String[] arr = PinyinHelper.toHanyuPinyinStringArray(c, PINYIN_FORMAT);
                    if (arr != null && arr.length > 0) sb.append(arr[0].charAt(0));
                } catch (Exception ignored) {}
            } else if (Character.isLetterOrDigit(c)) {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString();
    }

    private boolean isChinese(char c) {
        return c >= 0x4e00 && c <= 0x9fff;
    }

    // --- Highlighting ---

    public String highlight(String text, String keyword) {
        if (StrUtil.isBlank(text) || StrUtil.isBlank(keyword)) return text;
        // First try highlighting the full keyword
        String escaped = Pattern.quote(keyword);
        String result = text.replaceAll("(?i)(" + escaped + ")", "<em class=\"hl\">$1</em>");
        if (result.contains("<em")) return result;

        // Segment the keyword and highlight each word
        List<String> kwWords = segmenter.segment(keyword.toLowerCase());
        for (String word : kwWords) {
            if (word.length() >= 2) {
                String wordEscaped = Pattern.quote(word);
                result = result.replaceAll("(?i)(" + wordEscaped + ")", "<em class=\"hl\">$1</em>");
            }
        }
        if (result.contains("<em")) return result;

        // Fallback: highlight individual Chinese characters
        for (int i = 0; i < keyword.length(); i++) {
            char c = keyword.charAt(i);
            if (isChinese(c)) {
                String charEscaped = Pattern.quote(String.valueOf(c));
                result = result.replaceAll("(?i)(" + charEscaped + ")", "<em class=\"hl\">$1</em>");
            }
        }
        return result;
    }

    // --- Helpers ---

    private String buildSearchText(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (String f : fields) {
            if (StrUtil.isNotBlank(f)) {
                sb.append(f).append(" ");
            }
        }
        return sb.toString().trim();
    }

    private String truncate(String text, int maxLen) {
        if (text == null) return null;
        String clean = text.replaceAll("<[^>]+>", "");
        return clean.length() > maxLen ? clean.substring(0, maxLen) : clean;
    }

    private void addSuggestItem(String name, String type, Long id) {
        if (StrUtil.isBlank(name)) return;
        suggestItems.removeIf(item -> item.getType().equals(type) && item.getId().equals(id));
        SuggestItem item = new SuggestItem();
        item.setName(name);
        item.setNameLower(name.toLowerCase());
        item.setType(type);
        item.setId(id);
        item.setPinyin(toPinyin(name));
        item.setInitials(toInitials(name));
        suggestItems.add(item);
    }

    // --- Inner classes ---

    @Data
    public static class IndexDocument {
        private String type;
        private Long id;
        private String name;
        private String city;
        private String cover;
        private BigDecimal price;
        private BigDecimal rating;
        private String description;
        private Map<String, String> extra;
    }

    @Data
    public static class SuggestItem {
        private String name;
        private String nameLower;
        private String type;
        private Long id;
        private String pinyin;
        private String initials;
    }

    @Data
    public static class SearchResult {
        private int total;
        private List<Map<String, Object>> records;
        private List<String> cities;

        public SearchResult(int total, List<Map<String, Object>> records, List<String> cities) {
            this.total = total;
            this.records = records;
            this.cities = cities;
        }
    }
}
