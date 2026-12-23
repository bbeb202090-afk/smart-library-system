package com.xian.library.service;

import com.xian.library.ai.LibraryQueryTools;
import com.xian.library.dto.AssistantQueryRequest;
import com.xian.library.vo.AssistantVO;
import com.xian.library.vo.BookVO;
import com.xian.library.vo.EventVO;
import com.xian.library.vo.LinkVO;
import com.xian.library.vo.PlaceVO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 首版智能咨询：从自然语言中提取楼层、主题和意图，再调用只读工具集。
 * 无法识别时给出补充提示，不编造库存或时间。
 */
@Service
public class AssistantService {

    private static final Pattern FLOOR_PATTERN = Pattern.compile("([一二三四五六七八九十两\\d]+)\\s*(?:楼|层)");
    private static final Pattern FLOOR_F_PATTERN = Pattern.compile("[Ff](\\d+)");

    private final LibraryQueryTools tools;

    public AssistantService(LibraryQueryTools tools) {
        this.tools = tools;
    }

    public AssistantVO query(AssistantQueryRequest request) {
        String text = request.getText().trim();
        Long floorId = parseFloor(text);
        String keyword = extractKeyword(text);
        AssistantVO result = new AssistantVO();

        if (containsAny(text, "活动", "讲座", "展览", "日历", "报名", "分享会")) {
            return answerEvents(result, text, keyword, floorId);
        }
        if (containsAny(text, "打印", "复印", "自习", "研讨", "阅览", "服务台", "饮水", "座位", "设施", "开放")) {
            return answerPlaces(result, text, floorId);
        }
        return answerBooks(result, keyword, floorId);
    }

    private AssistantVO answerEvents(AssistantVO result, String text, String keyword, Long floorId) {
        result.setType("EVENT");
        List<EventVO> events = tools.listEvents(LocalDate.now(), LocalDate.now().plusMonths(3));
        if (floorId != null) {
            events = events.stream().filter(event -> floorId.equals(event.getFloorId())).toList();
        }
        if (StringUtils.hasText(keyword)) {
            String kw = keyword;
            List<EventVO> filtered = events.stream()
                    .filter(event -> (event.getTitle() != null && event.getTitle().contains(kw))
                            || (event.getDescription() != null && event.getDescription().contains(kw)))
                    .toList();
            if (!filtered.isEmpty()) {
                events = filtered;
            }
        }
        result.setEvents(events);
        if (events.isEmpty()) {
            result.setAnswer("近三个月没有找到符合条件的活动，可以换一个日期或直接打开活动日历查看全部安排。");
        } else {
            EventVO first = events.get(0);
            result.setAnswer("近三个月找到 " + events.size() + " 场活动，最近一场是《" + first.getTitle()
                    + "》，地点在" + first.getFloorName() + first.getAreaName() + "。点击卡片可以查看楼层位置。");
        }
        result.getLinks().add(new LinkVO("打开活动日历", "/events"));
        addGuideLink(result, floorId);
        return result;
    }

    private AssistantVO answerPlaces(AssistantVO result, String text, Long floorId) {
        result.setType("PLACE");
        String keyword = detectPlaceKeyword(text);
        List<PlaceVO> places = tools.findPlaces(keyword, floorId);
        result.setPlaces(places);
        if (places.isEmpty()) {
            result.setAnswer("没有找到匹配的场所。可以试试“打印”“自习”“研讨室”或“服务台”等关键词。");
        } else {
            StringBuilder names = new StringBuilder();
            for (int i = 0; i < Math.min(places.size(), 3); i++) {
                if (i > 0) {
                    names.append("、");
                }
                names.append(places.get(i).getName());
            }
            result.setAnswer("找到 " + places.size() + " 处相关场所，例如" + names
                    + "。点击地点可以在楼层图中定位，并查看开放时间与可用状态。");
        }
        addGuideLink(result, floorId);
        return result;
    }

    private AssistantVO answerBooks(AssistantVO result, String keyword, Long floorId) {
        result.setType("BOOK");
        List<BookVO> books = tools.searchBooks(keyword);
        if (floorId != null) {
            books = books.stream()
                    .filter(book -> book.getCopies() != null && book.getCopies().stream()
                            .anyMatch(copy -> floorId.equals(copy.getFloorId())))
                    .toList();
        }
        result.setBooks(books);
        String topic = StringUtils.hasText(keyword) ? "“" + keyword + "”" : "热门图书";
        if (books.isEmpty()) {
            result.setAnswer("没有找到与" + topic + "相关的馆藏。可以补充书名、作者或 ISBN，我再帮你查一次。");
        } else {
            long available = books.stream()
                    .filter(book -> book.getCopies() != null)
                    .flatMap(book -> book.getCopies().stream())
                    .filter(copy -> "AVAILABLE".equals(copy.getStatus()))
                    .filter(copy -> floorId == null || floorId.equals(copy.getFloorId()))
                    .count();
            String floorText = floorId == null ? "" : "在指定楼层";
            result.setAnswer("为你找到 " + books.size() + " 本与" + topic + "相关的图书，" + floorText
                    + "共有 " + available + " 本可借副本。点击书目可以查看条码、书架和楼层位置。");
        }
        addGuideLink(result, floorId);
        return result;
    }

    private void addGuideLink(AssistantVO result, Long floorId) {
        if (floorId == null) {
            result.getLinks().add(new LinkVO("打开楼层导览", "/guide"));
        } else {
            result.getLinks().add(new LinkVO("查看楼层导览", "/guide?floor=" + floorId));
        }
    }

    private Long parseFloor(String text) {
        Matcher matcher = FLOOR_PATTERN.matcher(text);
        if (matcher.find()) {
            return chineseToNumber(matcher.group(1));
        }
        Matcher fMatcher = FLOOR_F_PATTERN.matcher(text);
        if (fMatcher.find()) {
            try {
                return Long.parseLong(fMatcher.group(1));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private Long chineseToNumber(String raw) {
        if (raw.matches("\\d+")) {
            try {
                return Long.parseLong(raw);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return switch (raw) {
            case "一" -> 1L;
            case "二", "两" -> 2L;
            case "三" -> 3L;
            case "四" -> 4L;
            case "五" -> 5L;
            case "六" -> 6L;
            case "七" -> 7L;
            case "八" -> 8L;
            case "九" -> 9L;
            case "十" -> 10L;
            default -> null;
        };
    }

    private String extractKeyword(String text) {
        String value = FLOOR_PATTERN.matcher(text).replaceAll(" ");
        value = FLOOR_F_PATTERN.matcher(value).replaceAll(" ");
        value = value.replaceAll("(请问|帮我|帮忙|我想|想找|想要|有没有|有哪些|有|可以|能够|能不能|能|外借|借阅|借|看看|一下|的|吗|呢|呀|啊|图书|书籍|书目|书|地方|区域|场所)", " ");
        value = value.replaceAll("[，。？！、,.?!：:；;]", " ");
        return value.trim().replaceAll("\\s+", " ");
    }

    private String detectPlaceKeyword(String text) {
        if (text.contains("打印")) {
            return "打印";
        }
        if (text.contains("复印")) {
            return "复印";
        }
        if (text.contains("自习") || text.contains("座位")) {
            return "自习";
        }
        if (text.contains("研讨")) {
            return "研讨";
        }
        if (text.contains("阅览")) {
            return "阅览";
        }
        if (text.contains("服务台")) {
            return "服务台";
        }
        if (text.contains("饮水")) {
            return "饮水";
        }
        String keyword = extractKeyword(text);
        return StringUtils.hasText(keyword) ? keyword : null;
    }

    private boolean containsAny(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
