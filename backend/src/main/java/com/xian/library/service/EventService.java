package com.xian.library.service;

import com.xian.library.common.BusinessException;
import com.xian.library.dto.EventQuery;
import com.xian.library.dto.EventSaveRequest;
import com.xian.library.entity.LibraryEvent;
import com.xian.library.mapper.AreaMapper;
import com.xian.library.mapper.EventMapper;
import com.xian.library.vo.EventVO;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
public class EventService {

    private final EventMapper eventMapper;
    private final AreaMapper areaMapper;

    public EventService(EventMapper eventMapper, AreaMapper areaMapper) {
        this.eventMapper = eventMapper;
        this.areaMapper = areaMapper;
    }

    public List<EventVO> search(EventQuery query) {
        return eventMapper.selectEventViews(query.getFrom(), query.getTo(), query.getAreaId(), query.getKeyword());
    }

    public EventVO get(Long id) {
        EventVO vo = eventMapper.selectEventView(id);
        if (vo == null) {
            throw new BusinessException(404, "活动不存在");
        }
        return vo;
    }

    public EventVO create(EventSaveRequest request) {
        validate(request);
        LibraryEvent event = new LibraryEvent();
        apply(request, event);
        eventMapper.insert(event);
        return get(event.getId());
    }

    public EventVO update(Long id, EventSaveRequest request) {
        LibraryEvent event = eventMapper.selectById(id);
        if (event == null) {
            throw new BusinessException(404, "活动不存在");
        }
        validate(request);
        apply(request, event);
        eventMapper.updateById(event);
        return get(id);
    }

    private void validate(EventSaveRequest request) {
        if (areaMapper.selectById(request.getAreaId()) == null) {
            throw new BusinessException(404, "举办区域不存在");
        }
        if (!request.getEndsAt().isAfter(request.getStartsAt())) {
            throw new BusinessException(400, "结束时间必须晚于开始时间");
        }
    }

    private void apply(EventSaveRequest request, LibraryEvent event) {
        event.setAreaId(request.getAreaId());
        event.setTitle(request.getTitle().trim());
        event.setDescription(request.getDescription());
        event.setStartsAt(request.getStartsAt());
        event.setEndsAt(request.getEndsAt());
        event.setStatus(StringUtils.hasText(request.getStatus()) ? request.getStatus() : "PUBLISHED");
    }
}
