package com.xian.library.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.xian.library.entity.BookCopy;
import com.xian.library.vo.CopyVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface BookCopyMapper extends BaseMapper<BookCopy> {

    List<CopyVO> selectCopiesByBookId(@Param("bookId") Long bookId);

    CopyVO selectCopyView(@Param("id") Long id);

    /** 仅当副本可借时才更新成功，用于并发借书的一致性控制 */
    int borrowCopy(@Param("copyId") Long copyId);
}
