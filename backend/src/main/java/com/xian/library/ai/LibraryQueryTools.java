package com.xian.library.ai;

import com.xian.library.dto.EventQuery;
import com.xian.library.service.BookService;
import com.xian.library.service.EventService;
import com.xian.library.service.GuideService;
import com.xian.library.vo.BookVO;
import com.xian.library.vo.EventVO;
import com.xian.library.vo.PlaceVO;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * 智能咨询的只读工具集。后续接入大模型时，可把这三个方法注册为工具，
 * 库存、开放时间和活动数据仍然来自同一套业务 Service。
 */
@Component
public class LibraryQueryTools {

    private final BookService bookService;
    private final GuideService guideService;
    private final EventService eventService;

    public LibraryQueryTools(BookService bookService, GuideService guideService, EventService eventService) {
        this.bookService = bookService;
        this.guideService = guideService;
        this.eventService = eventService;
    }

    public List<BookVO> searchBooks(String keyword) {
        return bookService.searchSimple(keyword, 8);
    }

    public List<PlaceVO> findPlaces(String keyword, Long floorId) {
        return guideService.places(keyword, floorId);
    }

    public List<EventVO> listEvents(LocalDate from, LocalDate to) {
        EventQuery query = new EventQuery();
        query.setFrom(from);
        query.setTo(to);
        return eventService.search(query);
    }
}
