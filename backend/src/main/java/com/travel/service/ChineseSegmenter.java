package com.travel.service;

import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.StrUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Dictionary-based Chinese word segmenter using Forward Maximum Matching (FMM).
 * Loads a built-in dictionary of common Chinese words plus travel-domain terms.
 */
@Slf4j
@Component
public class ChineseSegmenter {

    private final Set<String> dictionary = new HashSet<>();
    private int maxWordLength = 6;

    @PostConstruct
    public void init() {
        loadBuiltinDictionary();
        log.info("Chinese segmenter initialized with {} words, maxLen={}", dictionary.size(), maxWordLength);
    }

    public List<String> segment(String text) {
        if (StrUtil.isBlank(text)) return Collections.emptyList();
        List<String> result = new ArrayList<>();
        String input = text.toLowerCase();
        int i = 0;
        while (i < input.length()) {
            char c = input.charAt(i);
            if (isChinese(c)) {
                // Forward Maximum Matching
                int end = Math.min(i + maxWordLength, input.length());
                String matched = null;
                for (int len = end - i; len >= 2; len--) {
                    String candidate = input.substring(i, i + len);
                    if (dictionary.contains(candidate)) {
                        matched = candidate;
                        break;
                    }
                }
                if (matched != null) {
                    result.add(matched);
                    i += matched.length();
                } else {
                    // Single character as fallback
                    result.add(String.valueOf(c));
                    i++;
                }
            } else if (Character.isLetterOrDigit(c)) {
                // Collect contiguous ASCII word
                int start = i;
                while (i < input.length() && Character.isLetterOrDigit(input.charAt(i))) i++;
                String word = input.substring(start, i);
                if (word.length() >= 2) result.add(word);
            } else {
                i++;
            }
        }
        return result;
    }

    public void addWord(String word) {
        if (word != null && word.length() >= 2) {
            dictionary.add(word.toLowerCase());
            maxWordLength = Math.max(maxWordLength, word.length());
        }
    }

    private boolean isChinese(char c) {
        return c >= 0x4e00 && c <= 0x9fff;
    }

    private void loadBuiltinDictionary() {
        // Load from classpath resource if available
        try {
            InputStream is = getClass().getClassLoader().getResourceAsStream("dict/main.dict");
            if (is != null) {
                BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
                String line;
                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (!line.isEmpty() && !line.startsWith("#")) {
                        dictionary.add(line.toLowerCase());
                        maxWordLength = Math.max(maxWordLength, line.length());
                    }
                }
                IoUtil.close(br);
                return;
            }
        } catch (Exception e) {
            log.warn("Failed to load dict file, using embedded dictionary", e);
        }

        // Embedded core dictionary
        String[] words = getCoreWords();
        for (String w : words) {
            if (w.length() >= 2) {
                dictionary.add(w);
                maxWordLength = Math.max(maxWordLength, w.length());
            }
        }
    }

    private String[] getCoreWords() {
        return new String[]{
            // Travel domain
            "景点", "景区", "风景", "风景区", "旅游", "旅行", "游览", "观光", "自驾", "自由行",
            "跟团", "攻略", "游记", "行程", "路线", "线路", "门票", "票价", "免费", "开放",
            "开放时间", "交通", "公交", "地铁", "出租车", "高铁", "飞机", "航班",
            "酒店", "宾馆", "民宿", "客栈", "旅馆", "住宿", "预订", "入住", "退房",
            "星级", "五星", "四星", "三星", "豪华", "标准间", "大床房", "双床房",
            "美食", "小吃", "特产", "餐厅", "饭店", "菜系", "川菜", "粤菜", "湘菜",
            "鲁菜", "浙菜", "徽菜", "闽菜", "苏菜", "火锅", "烧烤", "海鲜", "面食",
            "拉面", "饺子", "包子", "馄饨", "米粉", "米线", "豆腐", "烤鸭",
            // Nature & geography
            "山水", "湖泊", "河流", "瀑布", "峡谷", "溶洞", "温泉", "海滩", "沙滩",
            "海岛", "岛屿", "森林", "草原", "沙漠", "冰川", "雪山", "火山",
            "国家公园", "自然保护区", "地质公园", "湿地", "植物园", "动物园",
            // Cultural
            "古镇", "古城", "古村", "寺庙", "道观", "教堂", "博物馆", "纪念馆",
            "故居", "遗址", "古迹", "世界遗产", "文化遗产", "非遗", "民俗",
            "表演", "演出", "夜景", "灯光秀", "音乐节",
            // Chinese cities
            "北京", "上海", "广州", "深圳", "杭州", "南京", "苏州", "成都", "重庆",
            "西安", "武汉", "长沙", "青岛", "大连", "厦门", "三亚", "丽江", "昆明",
            "桂林", "张家界", "九寨沟", "黄山", "泰山", "华山", "峨眉山", "庐山",
            "武夷山", "普陀山", "五台山", "敦煌", "拉萨", "香格里拉", "凤凰古城",
            "乌镇", "周庄", "西塘", "同里", "婺源", "阳朔", "大理", "腾冲",
            "上饶", "张家口", "黄果树", "鼓浪屿", "洱海", "千岛湖", "太湖",
            // Famous spots
            "故宫", "天安门", "长城", "八达岭", "颐和园", "天坛", "圆明园",
            "西湖", "断桥", "雷峰塔", "灵隐寺", "千岛湖", "外滩", "东方明珠",
            "城隍庙", "豫园", "陆家嘴", "南京路", "兵马俑", "华清池", "大雁塔",
            "钟楼", "鼓楼", "回民街", "宽窄巷子", "锦里", "武侯祠", "杜甫草堂",
            "春熙路", "洪崖洞", "磁器口", "解放碑", "橘子洲", "岳麓山",
            "南锣鼓巷", "什刹海", "后海", "798艺术区", "王府井",
            // Common adjectives for travel
            "好玩", "有趣", "美丽", "壮观", "震撼", "古朴", "宁静", "热闹",
            "人多", "排队", "拥挤", "推荐", "值得", "必去", "打卡", "网红",
            // Facilities & services
            "停车场", "洗手间", "休息区", "游客中心", "导游", "讲解", "电瓶车",
            "缆车", "索道", "观光车", "游船", "漂流",
            // Time
            "春天", "夏天", "秋天", "冬天", "春季", "夏季", "秋季", "冬季",
            "旺季", "淡季", "周末", "假期", "节假日", "国庆", "春节", "五一",
            // Food specific
            "西湖醋鱼", "东坡肉", "龙井虾仁", "叫花鸡", "小笼包", "生煎",
            "臭豆腐", "糖醋里脊", "宫保鸡丁", "麻婆豆腐", "回锅肉", "水煮鱼",
            "酸菜鱼", "剁椒鱼头", "佛跳墙", "沙茶面", "肠粉", "虾饺",
            "蟹黄包", "鸭血粉丝", "螺蛳粉", "过桥米线", "羊肉泡馍",
            "肉夹馍", "凉皮", "酿皮",
            // Common verbs/actions
            "游玩", "参观", "打卡", "拍照", "体验", "品尝", "购物", "休闲",
            "徒步", "骑行", "潜水", "浮潜", "冲浪", "滑雪", "登山", "露营",
            "烧烤", "野餐", "采摘", "垂钓", "温泉",
            // Accommodation descriptions
            "干净", "舒适", "方便", "安静", "性价比", "位置好", "设施", "服务",
            "早餐", "接送", "免费停车", "wifi", "空调", "热水",
            // General high-frequency words
            "中国", "城市", "地方", "地区", "景色", "风光", "环境", "生态",
            "天气", "气候", "温度", "下雨", "晴天", "多云",
            "价格", "费用", "花费", "预算", "优惠", "折扣", "免费",
            "评价", "评分", "口碑", "满意", "失望", "一般",
            "建议", "注意", "提醒", "小贴士", "经验", "心得",
            "家庭", "亲子", "情侣", "蜜月", "老人", "学生", "朋友",
            "一日游", "两日游", "三日游", "半日游", "深度游",
            "摄影", "夜游", "日出", "日落", "星空", "云海",
            // Common 2-char words
            "可以", "什么", "怎么", "哪里", "这里", "那里", "多少", "如何",
            "非常", "特别", "十分", "比较", "有点", "一些", "很多", "不少",
            "适合", "喜欢", "感觉", "觉得", "认为", "希望", "期待",
            "时间", "地点", "位置", "距离", "附近", "周边", "方向",
            "左右", "大约", "需要", "时候", "方面", "部分", "之间"
        };
    }
}
