package com.xian.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xian.library.entity.LibraryEvent;
import com.xian.library.vo.EventVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

@Mapper
public interface EventMapper extends BaseMapper<LibraryEvent> {

    List<EventVO> selectEventViews(@Param("from") LocalDate from,
                                   @Param("to") LocalDate to,
                                   @Param("areaId") Long areaId,
                                   @Param("keyword") String keyword);

    EventVO selectEventView(@Param("id") Long id);
}
